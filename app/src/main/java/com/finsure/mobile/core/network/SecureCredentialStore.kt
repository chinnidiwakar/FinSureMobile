package com.finsure.mobile.core.network

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

data class StoredCredentials(
    val serverUrl: String,
    val email: String,
    val password: String,
)

/**
 * Hardware-backed encrypted credential store (Android Keystore AES-256-GCM)
 * so FinSureMobile can silently renew expired 24h FinOS Redis sessions without
 * logging the user out. Cleared only on explicit Sign Out or Server Switch.
 */
@Singleton
class SecureCredentialStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private companion object {
        const val PREFS_NAME = "finsure_secure_creds"
        const val KEY_SERVER_URL = "server_url"
        const val KEY_EMAIL = "email"
        const val KEY_PASSWORD = "password"
    }

    private val prefs: SharedPreferences? by lazy {
        runCatching {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        }.getOrNull()
    }

    fun save(serverUrl: String, email: String, password: String) {
        prefs?.edit()
            ?.putString(KEY_SERVER_URL, serverUrl.trim().trimEnd('/'))
            ?.putString(KEY_EMAIL, email.trim())
            ?.putString(KEY_PASSWORD, password)
            ?.apply()
    }

    fun load(): StoredCredentials? {
        val p = prefs ?: return null
        val url = p.getString(KEY_SERVER_URL, null) ?: return null
        val email = p.getString(KEY_EMAIL, null) ?: return null
        val password = p.getString(KEY_PASSWORD, null) ?: return null
        if (url.isBlank() || email.isBlank() || password.isBlank()) return null
        return StoredCredentials(url, email, password)
    }

    fun clear() {
        prefs?.edit()?.clear()?.apply()
    }
}
