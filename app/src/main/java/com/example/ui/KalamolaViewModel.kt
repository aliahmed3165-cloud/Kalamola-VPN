package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.KalamolaApp
import com.example.vpn.VpnConnectionStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

data class KalamolaUiState(
    val status: VpnConnectionStatus = VpnConnectionStatus.DISCONNECTED,
    val formattedDuration: String = "00:00:00",
    val downloadSpeedText: String = "0 B/s",
    val uploadSpeedText: String = "0 B/s",
    val killSwitchEngaged: Boolean = false,
    val language: AppLanguage = AppLanguage.URDU,
    val needsVpnPermission: Boolean = false,
) {
    val strings: LocalizedStrings
        get() = AppStrings.forLanguage(language)

    val isUrdu: Boolean
        get() = language == AppLanguage.URDU
}

class KalamolaViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = (application as KalamolaApp).vpnRepository

    val uiState: StateFlow<KalamolaUiState> = repo.runtimeState
        .map { runtime ->
            KalamolaUiState(
                status = runtime.status,
                formattedDuration = formatDuration(runtime.connectedElapsedSeconds),
                downloadSpeedText = formatRate(runtime.downloadBytesPerSec),
                uploadSpeedText = formatRate(runtime.uploadBytesPerSec),
                killSwitchEngaged = runtime.killSwitchEngaged,
                language = AppLanguage.fromCode(runtime.languageCode),
                needsVpnPermission = runtime.needsVpnPermission,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = KalamolaUiState(),
        )

    fun hasVpnPermission(): Boolean = repo.hasVpnPermission()

    fun onToggleVpn() {
        repo.onToggleRequested()
    }

    fun onVpnPermissionGranted() {
        viewModelScope.launch {
            repo.connect(userInitiated = true)
        }
    }

    fun onToggleLanguage() {
        viewModelScope.launch {
            val next = if (uiState.value.language == AppLanguage.URDU) "en" else "ur"
            repo.setLanguage(next)
        }
    }

    fun refreshOnResume() {
        viewModelScope.launch {
            repo.restorePersistentState()
        }
    }

    private fun formatDuration(totalSeconds: Long): String {
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    private fun formatRate(bytesPerSec: Long): String {
        val bitsPerSec = bytesPerSec * 8.0
        return when {
            bitsPerSec >= 1_000_000.0 -> String.format(Locale.US, "%.1f Mbps", bitsPerSec / 1_000_000.0)
            bytesPerSec >= 1024L -> String.format(Locale.US, "%.0f KB/s", bytesPerSec / 1024.0)
            else -> "$bytesPerSec B/s"
        }
    }
}
