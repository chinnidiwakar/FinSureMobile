package com.finsure.mobile.core.network

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "finsure_prefs")

@Singleton
class SessionPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    companion object {
        const val DEFAULT_SERVER_URL = "https://finos.chinni.uk"
        private val KEY_SERVER_URL = stringPreferencesKey("server_url")
        private val KEY_COOKIE_HEADER = stringPreferencesKey("cookie_header")
        private val KEY_PRIVACY_MASKED = booleanPreferencesKey("privacy_masked")
        private val KEY_HAS_SIGNED_IN = booleanPreferencesKey("has_signed_in")
        private val KEY_DARK_THEME = booleanPreferencesKey("dark_theme")
    }

    val serverUrlFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_SERVER_URL]?.takeIf { it.isNotBlank() } ?: DEFAULT_SERVER_URL
    }

    val isPrivacyMaskedFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_PRIVACY_MASKED] ?: false
    }

    val hasSignedInFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_HAS_SIGNED_IN] ?: false
    }

    val isDarkThemeFlow: Flow<Boolean?> = context.dataStore.data.map { prefs ->
        prefs[KEY_DARK_THEME]
    }

    fun getServerUrlBlocking(): String = runBlocking {
        serverUrlFlow.first()
    }

    fun getCookieHeaderBlocking(): String? = runBlocking {
        context.dataStore.data.first()[KEY_COOKIE_HEADER]
    }

    suspend fun saveServerUrl(url: String) {
        val normalized = url.trim().trimEnd('/')
        context.dataStore.edit { prefs ->
            prefs[KEY_SERVER_URL] = normalized.ifBlank { DEFAULT_SERVER_URL }
        }
    }

    suspend fun saveCookieHeader(cookieHeader: String?) {
        context.dataStore.edit { prefs ->
            if (cookieHeader.isNullOrBlank()) {
                prefs.remove(KEY_COOKIE_HEADER)
            } else {
                prefs[KEY_COOKIE_HEADER] = cookieHeader
            }
        }
    }

    suspend fun setPrivacyMasked(masked: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PRIVACY_MASKED] = masked
        }
    }

    suspend fun setHasSignedIn(signedIn: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_HAS_SIGNED_IN] = signedIn
        }
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DARK_THEME] = isDark
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_COOKIE_HEADER)
        }
    }
}
