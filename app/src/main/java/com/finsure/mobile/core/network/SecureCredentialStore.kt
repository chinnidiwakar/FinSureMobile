package com.finsure.mobile.core.network

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
        const val KEY_SMS_TOKEN = "sms_ingest_token"
        const val KEY_SMS_SENDERS = "sms_sender_patterns"
    }

    private fun createEncryptedPrefs(): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    private val prefs: SharedPreferences? by lazy {
        try {
            createEncryptedPrefs()
        } catch (e: Exception) {
            Log.e("SecureCredentialStore", "Keystore init failed (${e.javaClass.simpleName}); preserving stored credentials")
            null
        }
    }

    suspend fun save(serverUrl: String, email: String, password: String) =
        withContext(Dispatchers.IO) {
            prefs?.edit()
                ?.putString(KEY_SERVER_URL, serverUrl.trim().trimEnd('/'))
                ?.putString(KEY_EMAIL, email.trim())
                ?.putString(KEY_PASSWORD, password)
                ?.apply()
        }

    suspend fun load(): StoredCredentials? = withContext(Dispatchers.IO) {
        val p = prefs ?: return@withContext null
        val url = p.getString(KEY_SERVER_URL, null) ?: return@withContext null
        val email = p.getString(KEY_EMAIL, null) ?: return@withContext null
        val password = p.getString(KEY_PASSWORD, null) ?: return@withContext null
        if (url.isBlank() || email.isBlank() || password.isBlank()) return@withContext null
        StoredCredentials(url, email, password)
    }

    suspend fun saveSmsToken(token: String) = withContext(Dispatchers.IO) {
        prefs?.edit()?.putString(KEY_SMS_TOKEN, token.trim())?.apply()
    }

    suspend fun loadSmsToken(): String? = withContext(Dispatchers.IO) {
        prefs?.getString(KEY_SMS_TOKEN, null)?.takeIf { it.isNotBlank() }
    }

    suspend fun clearSmsToken() = withContext(Dispatchers.IO) {
        prefs?.edit()?.remove(KEY_SMS_TOKEN)?.apply()
    }

    suspend fun saveSmsSenderPatterns(patterns: List<String>) = withContext(Dispatchers.IO) {
        val cleaned = patterns.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct()
        prefs?.edit()?.putString(KEY_SMS_SENDERS, cleaned.joinToString("\n"))?.apply()
    }

    suspend fun loadSmsSenderPatterns(): List<String>? = withContext(Dispatchers.IO) {
        val raw = prefs?.getString(KEY_SMS_SENDERS, null) ?: return@withContext null
        raw.lineSequence().map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toList()
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        prefs?.edit()?.clear()?.apply()
    }
}
