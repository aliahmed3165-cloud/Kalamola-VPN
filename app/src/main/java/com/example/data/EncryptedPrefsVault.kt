package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.kalamolaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kalamola_secure_vault"
)

data class VaultSessionState(
    val wantedConnected: Boolean = false,
    val connectedSinceEpochMs: Long = 0L,
    val userManuallyDisconnected: Boolean = false,
    val languageCode: String = "ur",
)

/**
 * Hardware-backed Android Keystore (AES-256-GCM) + Jetpack DataStore vault.
 * Encrypts the embedded AmneziaWG config & private keys at rest and persists tunnel state.
 */
class EncryptedPrefsVault(private val context: Context) {

    private object Keys {
        val ENCRYPTED_CONFIG_BLOB = stringPreferencesKey("enc_cfg_blob")
        val WANTED_CONNECTED = booleanPreferencesKey("wanted_connected")
        val CONNECTED_SINCE_MS = longPreferencesKey("connected_since_ms")
        val MANUAL_DISCONNECT = booleanPreferencesKey("manual_disconnect")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
    }

    val sessionStateFlow: Flow<VaultSessionState> = context.kalamolaDataStore.data.map { prefs ->
        VaultSessionState(
            wantedConnected = prefs[Keys.WANTED_CONNECTED] ?: false,
            connectedSinceEpochMs = prefs[Keys.CONNECTED_SINCE_MS] ?: 0L,
            userManuallyDisconnected = prefs[Keys.MANUAL_DISCONNECT] ?: false,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "ur",
        )
    }

    suspend fun getSessionState(): VaultSessionState = sessionStateFlow.first()

    suspend fun setLanguage(languageCode: String) {
        context.kalamolaDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = languageCode
        }
    }

    suspend fun setConnectionDesired(
        wantedConnected: Boolean,
        userManuallyDisconnected: Boolean,
        connectedSinceEpochMs: Long? = null,
    ) {
        context.kalamolaDataStore.edit { prefs ->
            prefs[Keys.WANTED_CONNECTED] = wantedConnected
            prefs[Keys.MANUAL_DISCONNECT] = userManuallyDisconnected
            if (connectedSinceEpochMs != null) {
                prefs[Keys.CONNECTED_SINCE_MS] = connectedSinceEpochMs
            } else if (!wantedConnected) {
                prefs[Keys.CONNECTED_SINCE_MS] = 0L
            }
        }
    }

    suspend fun updateConnectedTimestamp(epochMs: Long) {
        context.kalamolaDataStore.edit { prefs ->
            prefs[Keys.CONNECTED_SINCE_MS] = epochMs
        }
    }

    /**
     * Ensures the embedded AmneziaWG config is encrypted and stored in DataStore,
     * then returns the decrypted configuration string strictly in memory.
     */
    suspend fun getOrProvisionConfigText(): String {
        val existingBlob = context.kalamolaDataStore.data.first()[Keys.ENCRYPTED_CONFIG_BLOB]
        if (!existingBlob.isNullOrEmpty()) {
            try {
                val decrypted = decryptText(existingBlob)
                if (decrypted.contains("Jc = ${KalamolaTunnelConfig.AWG_JC}") &&
                    decrypted.contains(KalamolaTunnelConfig.ENDPOINT)
                ) {
                    return decrypted
                }
            } catch (_: Exception) {
                // Keystore invalidated or rotated; re-provision from embedded config
            }
        }
        val plainConfig = KalamolaTunnelConfig.buildConfigText()
        val encryptedBlob = encryptText(plainConfig)
        context.kalamolaDataStore.edit { prefs ->
            prefs[Keys.ENCRYPTED_CONFIG_BLOB] = encryptedBlob
        }
        return plainConfig
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE,
        )
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encryptText(plainText: String): String {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        val combined = ByteArray(1 + iv.size + cipherBytes.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(cipherBytes, 0, combined, 1 + iv.size, cipherBytes.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decryptText(encodedBlob: String): String {
        val combined = Base64.decode(encodedBlob, Base64.NO_WRAP)
        val ivLen = combined[0].toInt() and 0xFF
        val iv = combined.copyOfRange(1, 1 + ivLen)
        val cipherBytes = combined.copyOfRange(1 + ivLen, combined.size)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(128, iv))
        val plainBytes = cipher.doFinal(cipherBytes)
        return String(plainBytes, StandardCharsets.UTF_8)
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEYSTORE_ALIAS = "kalamola_vpn_master_key_v1"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
