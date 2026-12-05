package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.KalamolaApp
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class KalamolaGuardianService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private val repo: KalamolaVpnRepository
        get() = (application as KalamolaApp).vpnRepository

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel(this)
        startInForeground(buildNotification(repo.runtimeState.value))
        registerNetworkMonitor()
        observeStateUpdates()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISCONNECT -> {
                scope.launch {
                    repo.disconnect(userInitiated = true)
                    stopSelf()
                }
                return START_NOT_STICKY
            }
            ACTION_BOOT_RESUME -> {
                scope.launch {
                    repo.restorePersistentState()
                }
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        unregisterNetworkMonitor()
        scope.cancel()
        super.onDestroy()
    }

    private fun observeStateUpdates() {
        scope.launch {
            repo.runtimeState.collectLatest { state ->
                val manager = getSystemService(NotificationManager::class.java)
                manager?.notify(NOTIFICATION_ID, buildNotification(state))
            }
        }
    }

    private fun registerNetworkMonitor() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        connectivityManager = cm
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                repo.onNetworkChanged()
            }

            override fun onLost(network: Network) {
                repo.onNetworkChanged()
            }
        }
        networkCallback = callback
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        try {
            cm.registerNetworkCallback(request, callback)
        } catch (_: Exception) {
        }
    }

    private fun unregisterNetworkMonitor() {
        val cm = connectivityManager
        val cb = networkCallback
        if (cm != null && cb != null) {
            try {
                cm.unregisterNetworkCallback(cb)
            } catch (_: Exception) {
            }
        }
        networkCallback = null
    }

    private fun startInForeground(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun buildNotification(state: VpnRuntimeState): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val disconnectIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, KalamolaGuardianService::class.java).apply {
                action = ACTION_DISCONNECT
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val isUrdu = state.languageCode == "ur"
        val title = when (state.status) {
            VpnConnectionStatus.CONNECTED ->
                if (isUrdu) "کالامولا وی پی این — جڑا ہوا ہے" else getString(R.string.vpn_notification_title_connected)
            VpnConnectionStatus.RECONNECTING,
            VpnConnectionStatus.KILL_SWITCH_LOCKED ->
                if (isUrdu) "کالامولا وی پی این — دوبارہ جڑ رہا ہے" else getString(R.string.vpn_notification_title_reconnecting)
            VpnConnectionStatus.CONNECTING ->
                if (isUrdu) "کالامولا وی پی این — جڑ رہا ہے..." else "Kalamola VPN — Connecting..."
            VpnConnectionStatus.DISCONNECTED ->
                if (isUrdu) "کالامولا وی پی این — منقطع ہے" else "Kalamola VPN — Disconnected"
        }

        val speedText = if (state.status == VpnConnectionStatus.CONNECTED) {
            "↓ ${formatRate(state.downloadBytesPerSec)}  •  ↑ ${formatRate(state.uploadBytesPerSec)}"
        } else if (state.killSwitchEngaged) {
            if (isUrdu) "کل سوئچ فعال • ٹریفک محفوظ" else "Kill Switch Active • Traffic Protected"
        } else {
            if (isUrdu) "SCO DPI تحفظ: آن" else "SCO DPI Protection: ON"
        }

        val disconnectLabel = if (isUrdu) "منقطع کریں" else getString(R.string.vpn_notification_action_disconnect)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(speedText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .addAction(0, disconnectLabel, disconnectIntent)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    private fun formatRate(bytesPerSec: Long): String {
        val bitsPerSec = bytesPerSec * 8.0
        return when {
            bitsPerSec >= 1_000_000.0 -> String.format("%.1f Mbps", bitsPerSec / 1_000_000.0)
            bytesPerSec >= 1024L -> String.format("%.0f KB/s", bytesPerSec / 1024.0)
            else -> "$bytesPerSec B/s"
        }
    }

    companion object {
        const val CHANNEL_ID = "kalamola_vpn_guardian_channel"
        const val NOTIFICATION_ID = 44301
        const val ACTION_DISCONNECT = "com.example.kalamola.ACTION_DISCONNECT"
        const val ACTION_BOOT_RESUME = "com.example.kalamola.ACTION_BOOT_RESUME"

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.vpn_notification_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = context.getString(R.string.vpn_notification_channel_desc)
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }

        fun startService(context: Context, action: String? = null) {
            val intent = Intent(context, KalamolaGuardianService::class.java).apply {
                if (action != null) this.action = action
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            context.stopService(Intent(context, KalamolaGuardianService::class.java))
        }
    }
}
