package com.personalsystem.app.sync

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * The app's private preferences. The token is encrypted (AES-GCM) with a key that lives in
 * the Android Keystore and never leaves it, so a copy of the preferences file is useless.
 */
class AndroidSyncSettingsStore(context: Context) : SyncSettingsStore {
    private val prefs = context.getSharedPreferences("sync", Context.MODE_PRIVATE)

    override fun load(): SyncSettings? {
        val url = prefs.getString(URL, null) ?: return null
        val sealed = prefs.getString(TOKEN, null) ?: return null
        // If the key is gone (e.g. the app's data was restored to another phone), ask again.
        val token = runCatching { decrypt(sealed) }.getOrNull() ?: return null
        return SyncSettings(url, token)
    }

    override fun save(settings: SyncSettings) {
        prefs.edit().putString(URL, settings.serverUrl).putString(TOKEN, encrypt(settings.token)).apply()
    }

    override fun clear() {
        prefs.edit().clear().apply()
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build(),
        )
        return generator.generateKey()
    }

    private fun encrypt(text: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
        val sealed = cipher.iv + cipher.doFinal(text.encodeToByteArray())
        return Base64.encodeToString(sealed, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val sealed = Base64.decode(encoded, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, sealed, 0, IV_BYTES))
        }
        return cipher.doFinal(sealed, IV_BYTES, sealed.size - IV_BYTES).decodeToString()
    }

    private companion object {
        const val URL = "serverUrl"
        const val TOKEN = "token"
        const val KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "system-sync-token"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
    }
}