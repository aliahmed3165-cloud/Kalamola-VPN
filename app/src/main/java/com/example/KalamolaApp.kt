package com.example

import android.app.Application
import com.example.data.EncryptedPrefsVault
import com.example.vpn.KalamolaGuardianService
import com.example.vpn.KalamolaVpnRepository

class KalamolaApp : Application() {

    lateinit var vault: EncryptedPrefsVault
        private set

    lateinit var vpnRepository: KalamolaVpnRepository
        private set

    override fun onCreate() {
        super.onCreate()
        KalamolaGuardianService.ensureNotificationChannel(this)
        vault = EncryptedPrefsVault(this)
        vpnRepository = KalamolaVpnRepository(this, vault)
    }
}
