package com.example.vpn

import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.SystemClock
import com.example.data.EncryptedPrefsVault
import com.example.data.KalamolaTunnelConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.amnezia.awg.backend.GoBackend
import org.amnezia.awg.backend.Tunnel
import org.amnezia.awg.config.Config
import java.io.BufferedReader
import java.io.StringReader
import java.net.InetSocketAddress
import java.net.Socket

enum class VpnConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    RECONNECTING,
    KILL_SWITCH_LOCKED,
}

data class VpnRuntimeState(
    val status: VpnConnectionStatus = VpnConnectionStatus.DISCONNECTED,
    val connectedElapsedSeconds: Long = 0L,
    val downloadBytesPerSec: Long = 0L,
    val uploadBytesPerSec: Long = 0L,
    val killSwitchEngaged: Boolean = false,
    val languageCode: String = "ur",
    val needsVpnPermission: Boolean = false,
)

class KalamolaVpnRepository(
    private val appContext: Context,
    val vault: EncryptedPrefsVault,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val tunnelMutex = Mutex()
    private val backend: GoBackend by lazy { GoBackend(appContext, null) }

    private val _runtimeState = MutableStateFlow(VpnRuntimeState())
    val runtimeState: StateFlow<VpnRuntimeState> = _runtimeState.asStateFlow()

    private var statsJob: Job? = null
    private var reconnectJob: Job? = null

    private var lastRxBytes: Long = 0L
    private var lastTxBytes: Long = 0L
    private var lastSampleElapsedMs: Long = 0L
    private var connectedSinceEpochMs: Long = 0L
    private var lastRxActivityMs: Long = 0L

    private val tunnel = object : Tunnel {
        override fun getName(): String = KalamolaTunnelConfig.TUNNEL_NAME

        override fun onStateChange(newState: Tunnel.State) {
            scope.launch {
                handleBackendStateChange(newState)
            }
        }

        override fun isIpv4ResolutionPreferred(): Boolean = true

        override fun isMetered(): Boolean = false
    }

    init {
        scope.launch {
            vault.sessionStateFlow.collect { session ->
                _runtimeState.update { it.copy(languageCode = session.languageCode) }
            }
        }
        scope.launch {
            restorePersistentState()
        }
    }

    fun hasVpnPermission(): Boolean = VpnService.prepare(appContext) == null

    suspend fun setLanguage(languageCode: String) {
        vault.setLanguage(languageCode)
        _runtimeState.update { it.copy(languageCode = languageCode) }
    }

    suspend fun restorePersistentState() {
        val session = vault.getSessionState()
        val running = try {
            withContext(Dispatchers.IO) {
                backend.runningTunnelNames.contains(KalamolaTunnelConfig.TUNNEL_NAME)
            }
        } catch (_: Exception) {
            false
        }

        if (running) {
            connectedSinceEpochMs = if (session.connectedSinceEpochMs > 0L) {
                session.connectedSinceEpochMs
            } else {
                System.currentTimeMillis().also {
                    vault.updateConnectedTimestamp(it)
                }
            }
            _runtimeState.update {
                it.copy(
                    status = VpnConnectionStatus.CONNECTED,
                    killSwitchEngaged = false,
                    needsVpnPermission = false,
                )
            }
            startStatsPolling()
            KalamolaGuardianService.startService(appContext)
        } else if (session.wantedConnected && hasVpnPermission()) {
            connect(userInitiated = false)
        }
    }

    fun onToggleRequested() {
        scope.launch {
            val current = _runtimeState.value.status
            if (current == VpnConnectionStatus.CONNECTED ||
                current == VpnConnectionStatus.CONNECTING ||
                current == VpnConnectionStatus.RECONNECTING ||
                current == VpnConnectionStatus.KILL_SWITCH_LOCKED
            ) {
                disconnect(userInitiated = true)
            } else {
                connect(userInitiated = true)
            }
        }
    }

    suspend fun connect(userInitiated: Boolean = true) {
        if (!hasVpnPermission()) {
            _runtimeState.update {
                it.copy(
                    status = VpnConnectionStatus.DISCONNECTED,
                    needsVpnPermission = true,
                )
            }
            return
        }

        reconnectJob?.cancel()
        val now = System.currentTimeMillis()
        if (connectedSinceEpochMs == 0L || userInitiated) {
            connectedSinceEpochMs = now
        }
        vault.setConnectionDesired(
            wantedConnected = true,
            userManuallyDisconnected = false,
            connectedSinceEpochMs = connectedSinceEpochMs,
        )

        _runtimeState.update {
            it.copy(
                status = if (userInitiated) VpnConnectionStatus.CONNECTING else VpnConnectionStatus.RECONNECTING,
                needsVpnPermission = false,
            )
        }
        KalamolaGuardianService.startService(appContext)

        tunnelMutex.withLock {
            try {
                stopKillSwitchLockdown()
                val configText = vault.getOrProvisionConfigText()
                val config = Config.parse(BufferedReader(StringReader(configText)))
                withContext(Dispatchers.IO) {
                    backend.setState(tunnel, Tunnel.State.UP, config)
                }
                lastRxBytes = 0L
                lastTxBytes = 0L
                lastSampleElapsedMs = SystemClock.elapsedRealtime()
                lastRxActivityMs = SystemClock.elapsedRealtime()
                _runtimeState.update {
                    it.copy(
                        status = VpnConnectionStatus.CONNECTED,
                        killSwitchEngaged = false,
                        needsVpnPermission = false,
                    )
                }
                startStatsPolling()
            } catch (_: Exception) {
                scheduleAutoReconnect(engageKillSwitch = true)
            }
        }
    }

    suspend fun disconnect(userInitiated: Boolean = true) {
        reconnectJob?.cancel()
        statsJob?.cancel()
        connectedSinceEpochMs = 0L

        if (userInitiated) {
            vault.setConnectionDesired(
                wantedConnected = false,
                userManuallyDisconnected = true,
                connectedSinceEpochMs = 0L,
            )
        }

        tunnelMutex.withLock {
            stopKillSwitchLockdown()
            try {
                withContext(Dispatchers.IO) {
                    backend.setState(tunnel, Tunnel.State.DOWN, null)
                }
            } catch (_: Exception) {
            }
        }

        _runtimeState.update {
            it.copy(
                status = VpnConnectionStatus.DISCONNECTED,
                connectedElapsedSeconds = 0L,
                downloadBytesPerSec = 0L,
                uploadBytesPerSec = 0L,
                killSwitchEngaged = false,
            )
        }
        KalamolaGuardianService.stopService(appContext)
    }

    fun onNetworkChanged() {
        scope.launch {
            val session = vault.getSessionState()
            if (session.wantedConnected && hasVpnPermission()) {
                scheduleAutoReconnect(engageKillSwitch = true)
            } else if (!session.wantedConnected && !session.userManuallyDisconnected && hasVpnPermission()) {
                checkSlowNetworkAndAutoConnect()
            }
        }
    }

    suspend fun checkSlowNetworkAndAutoConnect() {
        val session = vault.getSessionState()
        if (session.wantedConnected || session.userManuallyDisconnected || !hasVpnPermission()) {
            return
        }
        val throttled = isScoThrottlingSuspected()
        if (throttled) {
            connect(userInitiated = false)
        }
    }

    private fun isScoThrottlingSuspected(): Boolean {
        return try {
            val start = SystemClock.elapsedRealtime()
            Socket().use { socket ->
                socket.connect(InetSocketAddress("1.1.1.1", 443), 2500)
            }
            val rttMs = SystemClock.elapsedRealtime() - start
            rttMs >= SLOW_NETWORK_THRESHOLD_MS
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun handleBackendStateChange(newState: Tunnel.State) {
        val session = vault.getSessionState()
        if (newState == Tunnel.State.UP) {
            if (connectedSinceEpochMs == 0L) {
                connectedSinceEpochMs = System.currentTimeMillis()
                vault.updateConnectedTimestamp(connectedSinceEpochMs)
            }
            _runtimeState.update {
                it.copy(
                    status = VpnConnectionStatus.CONNECTED,
                    killSwitchEngaged = false,
                )
            }
            startStatsPolling()
        } else if (newState == Tunnel.State.DOWN) {
            statsJob?.cancel()
            if (session.wantedConnected && !session.userManuallyDisconnected) {
                scheduleAutoReconnect(engageKillSwitch = true)
            } else {
                _runtimeState.update {
                    it.copy(
                        status = VpnConnectionStatus.DISCONNECTED,
                        connectedElapsedSeconds = 0L,
                        downloadBytesPerSec = 0L,
                        uploadBytesPerSec = 0L,
                        killSwitchEngaged = false,
                    )
                }
            }
        }
    }

    private fun scheduleAutoReconnect(engageKillSwitch: Boolean) {
        if (reconnectJob?.isActive == true) return
        reconnectJob = scope.launch {
            if (engageKillSwitch && hasVpnPermission()) {
                startKillSwitchLockdown()
            }
            _runtimeState.update {
                it.copy(
                    status = if (engageKillSwitch) {
                        VpnConnectionStatus.KILL_SWITCH_LOCKED
                    } else {
                        VpnConnectionStatus.RECONNECTING
                    },
                    killSwitchEngaged = engageKillSwitch,
                    downloadBytesPerSec = 0L,
                    uploadBytesPerSec = 0L,
                )
            }
            delay(AUTO_RECONNECT_DELAY_MS)
            val session = vault.getSessionState()
            if (session.wantedConnected && !session.userManuallyDisconnected) {
                _runtimeState.update { it.copy(status = VpnConnectionStatus.RECONNECTING) }
                connect(userInitiated = false)
            }
        }
    }

    private fun startStatsPolling() {
        statsJob?.cancel()
        statsJob = scope.launch {
            while (isActive) {
                try {
                    val stats = withContext(Dispatchers.IO) {
                        backend.getStatistics(tunnel)
                    }
                    val nowMs = SystemClock.elapsedRealtime()
                    val rx = stats.totalRx()
                    val tx = stats.totalTx()
                    val dtMs = (nowMs - lastSampleElapsedMs).coerceAtLeast(1L)

                    val dlRate = if (lastSampleElapsedMs > 0L && rx >= lastRxBytes) {
                        ((rx - lastRxBytes) * 1000L) / dtMs
                    } else {
                        0L
                    }
                    val ulRate = if (lastSampleElapsedMs > 0L && tx >= lastTxBytes) {
                        ((tx - lastTxBytes) * 1000L) / dtMs
                    } else {
                        0L
                    }

                    if (rx > lastRxBytes) {
                        lastRxActivityMs = nowMs
                    }
                    lastRxBytes = rx
                    lastTxBytes = tx
                    lastSampleElapsedMs = nowMs

                    val elapsedSec = if (connectedSinceEpochMs > 0L) {
                        ((System.currentTimeMillis() - connectedSinceEpochMs) / 1000L).coerceAtLeast(0L)
                    } else {
                        0L
                    }

                    _runtimeState.update {
                        it.copy(
                            status = VpnConnectionStatus.CONNECTED,
                            connectedElapsedSeconds = elapsedSec,
                            downloadBytesPerSec = dlRate,
                            uploadBytesPerSec = ulRate,
                            killSwitchEngaged = false,
                        )
                    }
                } catch (_: Exception) {
                    val session = vault.getSessionState()
                    if (session.wantedConnected && !session.userManuallyDisconnected) {
                        scheduleAutoReconnect(engageKillSwitch = true)
                        break
                    }
                }
                delay(1000L)
            }
        }
    }

    private fun startKillSwitchLockdown() {
        try {
            val intent = Intent(appContext, KillSwitchLockdownService::class.java).apply {
                action = KillSwitchLockdownService.ACTION_START_LOCKDOWN
            }
            appContext.startService(intent)
        } catch (_: Exception) {
        }
    }

    private fun stopKillSwitchLockdown() {
        try {
            val intent = Intent(appContext, KillSwitchLockdownService::class.java).apply {
                action = KillSwitchLockdownService.ACTION_STOP_LOCKDOWN
            }
            appContext.startService(intent)
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val AUTO_RECONNECT_DELAY_MS = 3000L
        private const val SLOW_NETWORK_THRESHOLD_MS = 1500L
    }
}
