package com.example.vpn

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import com.example.KalamolaApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val app = context.applicationContext as? KalamolaApp ?: return
            if (VpnService.prepare(context) != null) return

            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val session = app.vpnRepository.vault.getSessionState()
                    if (session.wantedConnected || !session.userManuallyDisconnected) {
                        KalamolaGuardianService.startService(
                            context,
                            KalamolaGuardianService.ACTION_BOOT_RESUME,
                        )
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
