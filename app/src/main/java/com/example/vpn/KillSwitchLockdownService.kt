package com.example.vpn

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor

/**
 * Fallback Kill-Switch blackhole VpnService.
 * Engaged exclusively during the 3-second reconnect window when an active AmneziaWG
 * session drops unexpectedly, preventing unencrypted IPv4/IPv6 traffic leaks on SCO.
 */
class KillSwitchLockdownService : VpnService() {

    private var lockdownInterface: ParcelFileDescriptor? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_LOCKDOWN) {
            releaseLockdown()
            stopSelf()
            return START_NOT_STICKY
        }
        engageLockdown()
        return START_STICKY
    }

    override fun onRevoke() {
        releaseLockdown()
        stopSelf()
        super.onRevoke()
    }

    override fun onDestroy() {
        releaseLockdown()
        super.onDestroy()
    }

    private fun engageLockdown() {
        if (lockdownInterface != null) return
        try {
            val builder = Builder()
                .setSession("Kalamola Kill Switch")
                .setMtu(1380)
                .addAddress("10.8.0.254", 32)
                .addRoute("0.0.0.0", 0)
                .addRoute("::", 0)
                .setBlocking(true)
            lockdownInterface = builder.establish()
        } catch (_: Exception) {
            // Permission may have been revoked externally
        }
    }

    private fun releaseLockdown() {
        try {
            lockdownInterface?.close()
        } catch (_: Exception) {
        } finally {
            lockdownInterface = null
        }
    }

    companion object {
        const val ACTION_START_LOCKDOWN = "com.example.kalamola.ACTION_START_LOCKDOWN"
        const val ACTION_STOP_LOCKDOWN = "com.example.kalamola.ACTION_STOP_LOCKDOWN"
    }
}
