package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.SessionPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

/** User-level display preferences shared across features (privacy mask, theme, screen privacy). */
@Singleton
class PreferencesRepository @Inject constructor(
    private val prefs: SessionPreferences,
) {
    val isPrivacyMaskedFlow: Flow<Boolean> = prefs.isPrivacyMaskedFlow
    val isDarkThemeFlow: Flow<Boolean?> = prefs.isDarkThemeFlow
    val isScreenPrivacyFlow: Flow<Boolean> = prefs.isScreenPrivacyFlow

    val themeModeFlow: Flow<ThemeMode> = prefs.isDarkThemeFlow.map { dark ->
        when (dark) {
            null -> ThemeMode.SYSTEM
            false -> ThemeMode.LIGHT
            true -> ThemeMode.DARK
        }
    }

    suspend fun setPrivacyMasked(masked: Boolean) = prefs.setPrivacyMasked(masked)

    suspend fun setDarkTheme(isDark: Boolean) = prefs.setDarkTheme(isDark)

    suspend fun setThemeMode(mode: ThemeMode) {
        val value = when (mode) {
            ThemeMode.SYSTEM -> null
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
        prefs.setDarkTheme(value)
    }

    suspend fun setScreenPrivacy(enabled: Boolean) = prefs.setScreenPrivacy(enabled)
}
