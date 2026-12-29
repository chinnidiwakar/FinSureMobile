package com.finsure.mobile.data.repository

import com.finsure.mobile.core.haptics.HapticIntensity
import com.finsure.mobile.core.network.SessionPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

/** User-level display & tactile preferences shared across features. */
@Singleton
class PreferencesRepository @Inject constructor(
    private val prefs: SessionPreferences,
) {
    val isPrivacyMaskedFlow: Flow<Boolean> = prefs.isPrivacyMaskedFlow
    val isPrivacyMaskedState: StateFlow<Boolean> = prefs.isPrivacyMaskedState
    val isDarkThemeFlow: Flow<Boolean?> = prefs.isDarkThemeFlow
    val isAmoledThemeFlow: Flow<Boolean> = prefs.isAmoledThemeFlow
    val isScreenPrivacyFlow: Flow<Boolean> = prefs.isScreenPrivacyFlow
    val isBiometricLockEnabledFlow: Flow<Boolean> = prefs.isBiometricLockEnabledFlow
    val isHapticsEnabledFlow: Flow<Boolean> = prefs.isHapticsEnabledFlow
    val isSoundEnabledFlow: Flow<Boolean> = prefs.isSoundEnabledFlow
    val isAutoForwardSmsFlow: Flow<Boolean> = prefs.isAutoForwardSmsFlow
    val alertsEnabledFlow: Flow<Boolean> = prefs.alertsEnabledFlow
    val notificationsAskedFlow: Flow<Boolean> = prefs.notificationsAskedFlow
    val hapticIntensityFlow: Flow<HapticIntensity> = prefs.hapticIntensityFlow.map { raw ->
        HapticIntensity.entries.firstOrNull { it.name == raw } ?: HapticIntensity.BALANCED
    }

    val themeModeFlow: Flow<ThemeMode> = prefs.isDarkThemeFlow.map { dark ->
        when (dark) {
            null -> ThemeMode.SYSTEM
            false -> ThemeMode.LIGHT
            true -> ThemeMode.DARK
        }
    }

    suspend fun setPrivacyMasked(masked: Boolean) = prefs.setPrivacyMasked(masked)

    suspend fun setDarkTheme(isDark: Boolean) = prefs.setDarkTheme(isDark)

    suspend fun setAmoledTheme(enabled: Boolean) = prefs.setAmoledTheme(enabled)

    suspend fun setThemeMode(mode: ThemeMode) {
        val value = when (mode) {
            ThemeMode.SYSTEM -> null
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
        prefs.setDarkTheme(value)
    }

    suspend fun setScreenPrivacy(enabled: Boolean) = prefs.setScreenPrivacy(enabled)

    suspend fun setBiometricLockEnabled(enabled: Boolean) = prefs.setBiometricLockEnabled(enabled)

    suspend fun setHapticsEnabled(enabled: Boolean) = prefs.setHapticsEnabled(enabled)

    suspend fun setHapticIntensity(intensity: HapticIntensity) =
        prefs.setHapticIntensity(intensity.name)

    suspend fun setSoundEnabled(enabled: Boolean) = prefs.setSoundEnabled(enabled)

    suspend fun setAutoForwardSms(enabled: Boolean) = prefs.setAutoForwardSms(enabled)

    suspend fun setAlertsEnabled(enabled: Boolean) = prefs.setAlertsEnabled(enabled)

    suspend fun setNotificationsAsked(asked: Boolean) = prefs.setNotificationsAsked(asked)
}
