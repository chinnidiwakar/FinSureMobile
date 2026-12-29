package com.finsure.mobile.core.network

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "finsure_prefs")

@Singleton
class SessionPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    companion object {
        const val DEFAULT_SERVER_URL = ""
        private val KEY_SERVER_URL = stringPreferencesKey("server_url")
        private val KEY_COOKIE_HEADER = stringPreferencesKey("cookie_header")
        private val KEY_PRIVACY_MASKED = booleanPreferencesKey("privacy_masked")
        private val KEY_HAS_SIGNED_IN = booleanPreferencesKey("has_signed_in")
        private val KEY_DARK_THEME = booleanPreferencesKey("dark_theme")
        private val KEY_AMOLED_THEME = booleanPreferencesKey("amoled_theme")
        private val KEY_SCREEN_PRIVACY = booleanPreferencesKey("screen_privacy")
        private val KEY_BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        private val KEY_HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        private val KEY_HAPTIC_INTENSITY = stringPreferencesKey("haptic_intensity")
        private val KEY_SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        private val KEY_AUTO_FORWARD_SMS = booleanPreferencesKey("auto_forward_sms")
        private val KEY_ALERTS_ENABLED = booleanPreferencesKey("alerts_enabled")
        private val KEY_ALERTS_INITIALIZED = booleanPreferencesKey("alerts_initialized")
        private val KEY_NOTIFICATIONS_ASKED = booleanPreferencesKey("notifications_asked")
        private val KEY_SEEN_BILL_IDS = stringPreferencesKey("seen_bill_ids")
        private val KEY_SEEN_TXN_IDS = stringPreferencesKey("seen_txn_ids")
        private val KEY_DUE_NOTIFIED_DATE = stringPreferencesKey("due_notified_date")
        private val KEY_DUE_NOTIFIED_IDS = stringPreferencesKey("due_notified_ids")

        /**
         * Returns a normalized `https://host[:port][/base-path]` (no trailing slash),
         * or null when the value is not a usable http(s) URL.
         */
        fun sanitizeServerUrl(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) return null
            val url = trimmed.toHttpUrlOrNull() ?: return null
            if (url.scheme != "http" && url.scheme != "https") return null
            if (url.host.isBlank()) return null
            return url.newBuilder().build().toString().trimEnd('/')
        }
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * Non-blocking cache for the network interceptor. An eager collector warms it as
     * soon as the app process starts; [saveServerUrl] writes through immediately so a
     * login right after changing the server always targets the new host. The interceptor
     * never blocks a request thread waiting on DataStore.
     */
    private val serverUrlCache = ServerUrlCache(DEFAULT_SERVER_URL)

    val serverUrlFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_SERVER_URL]?.takeIf { it.isNotBlank() } ?: DEFAULT_SERVER_URL
    }

    /** Cached for the network interceptor — never blocks a request thread. */
    val serverUrlState: StateFlow<String> = serverUrlFlow.stateIn(
        scope = appScope,
        started = SharingStarted.Eagerly,
        initialValue = DEFAULT_SERVER_URL,
    )

    init {
        appScope.launch {
            serverUrlFlow.collect { url -> serverUrlCache.update(url) }
        }
    }

    /** Last known server URL without suspending or touching disk. */
    fun serverUrlSnapshot(): String = serverUrlCache.snapshot()

    /** Suspending read that also refreshes the warm cache. */
    suspend fun readServerUrl(): String {
        val url = serverUrlFlow.first()
        serverUrlCache.update(url)
        return url
    }

    val isPrivacyMaskedFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_PRIVACY_MASKED] ?: false
    }

    /**
     * Eager, app-wide privacy mask. Starts masked (true) until the stored
     * preference is read, so balances can never flash unblurred on the first
     * frame of a screen while DataStore is still loading.
     */
    val isPrivacyMaskedState: StateFlow<Boolean> = isPrivacyMaskedFlow.stateIn(
        scope = appScope,
        started = SharingStarted.Eagerly,
        initialValue = true,
    )

    val hasSignedInFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_HAS_SIGNED_IN] ?: false
    }

    val isDarkThemeFlow: Flow<Boolean?> = context.dataStore.data.map { prefs ->
        prefs[KEY_DARK_THEME]
    }

    val isAmoledThemeFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_AMOLED_THEME] ?: false
    }

    val isScreenPrivacyFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_SCREEN_PRIVACY] ?: false
    }

    val isBiometricLockEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_BIOMETRIC_LOCK] ?: false
    }

    val isHapticsEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_HAPTICS_ENABLED] ?: true
    }

    val hapticIntensityFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_HAPTIC_INTENSITY] ?: "BALANCED"
    }

    val isSoundEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_SOUND_ENABLED] ?: false
    }

    val isAutoForwardSmsFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_AUTO_FORWARD_SMS] ?: false
    }

    val alertsEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_ALERTS_ENABLED] ?: true
    }

    /** Device-level: true once the first-launch notification prompt (or Settings) needed an ask. */
    val notificationsAskedFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_NOTIFICATIONS_ASKED] ?: false
    }

    suspend fun isAlertsInitialized(): Boolean =
        context.dataStore.data.first()[KEY_ALERTS_INITIALIZED] ?: false

    suspend fun getSeenBillIds(): Set<String> =
        context.dataStore.data.first()[KEY_SEEN_BILL_IDS]
            ?.split(',')?.filter { it.isNotBlank() }?.toSet() ?: emptySet()

    suspend fun getSeenTxnIds(): Set<String> =
        context.dataStore.data.first()[KEY_SEEN_TXN_IDS]
            ?.split(',')?.filter { it.isNotBlank() }?.toSet() ?: emptySet()

    suspend fun getNotifiedDueBillIds(todayIso: String): Set<String> {
        val p = context.dataStore.data.first()
        if (p[KEY_DUE_NOTIFIED_DATE] != todayIso) return emptySet()
        return p[KEY_DUE_NOTIFIED_IDS]?.split(',')?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
    }

    suspend fun saveNotifiedDueBillIds(todayIso: String, ids: Set<String>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DUE_NOTIFIED_DATE] = todayIso
            prefs[KEY_DUE_NOTIFIED_IDS] = ids.take(200).joinToString(",")
        }
    }

    suspend fun saveAlertBaseline(billIds: Set<String>, txnIds: Set<String>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ALERTS_INITIALIZED] = true
            prefs[KEY_SEEN_BILL_IDS] = billIds.take(200).joinToString(",")
            prefs[KEY_SEEN_TXN_IDS] = txnIds.take(200).joinToString(",")
        }
    }

    suspend fun setAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ALERTS_ENABLED] = enabled
        }
    }

    suspend fun setNotificationsAsked(asked: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_NOTIFICATIONS_ASKED] = asked
        }
    }

    suspend fun readCookieHeader(): String? =
        context.dataStore.data.first()[KEY_COOKIE_HEADER]

    /** Returns false when [url] is not a valid http(s) server URL. */
    suspend fun saveServerUrl(url: String): Boolean {
        val normalized = sanitizeServerUrl(url) ?: return false
        context.dataStore.edit { prefs ->
            prefs[KEY_SERVER_URL] = normalized
        }
        serverUrlCache.update(normalized)
        return true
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

    suspend fun setDarkTheme(isDark: Boolean?) {
        context.dataStore.edit { prefs ->
            if (isDark == null) prefs.remove(KEY_DARK_THEME) else prefs[KEY_DARK_THEME] = isDark
        }
    }

    suspend fun setAmoledTheme(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AMOLED_THEME] = enabled
        }
    }

    suspend fun setScreenPrivacy(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SCREEN_PRIVACY] = enabled
        }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_BIOMETRIC_LOCK] = enabled
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun setHapticIntensity(intensity: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_HAPTIC_INTENSITY] = intensity
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SOUND_ENABLED] = enabled
        }
    }

    suspend fun setAutoForwardSms(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AUTO_FORWARD_SMS] = enabled
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_COOKIE_HEADER)
            // SMS ingest token is cleared with the session; don't leave the
            // auto-forward switch claiming to be ON with no working token.
            prefs[KEY_AUTO_FORWARD_SMS] = false
        }
    }

    /** Used when switching servers: no stale cookies or signed-in flag should survive. */
    suspend fun clearForServerSwitch() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_COOKIE_HEADER)
            prefs[KEY_HAS_SIGNED_IN] = false
            prefs[KEY_ALERTS_INITIALIZED] = false
            prefs[KEY_AUTO_FORWARD_SMS] = false
            prefs.remove(KEY_SEEN_BILL_IDS)
            prefs.remove(KEY_SEEN_TXN_IDS)
        }
    }
}
