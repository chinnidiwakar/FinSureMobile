package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.SessionPreferences
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/** User-level display preferences shared across features (privacy mask, theme). */
@Singleton
class PreferencesRepository @Inject constructor(
    private val prefs: SessionPreferences,
) {
    val isPrivacyMaskedFlow: Flow<Boolean> = prefs.isPrivacyMaskedFlow
    val isDarkThemeFlow: Flow<Boolean?> = prefs.isDarkThemeFlow

    suspend fun setPrivacyMasked(masked: Boolean) = prefs.setPrivacyMasked(masked)

    suspend fun setDarkTheme(isDark: Boolean) = prefs.setDarkTheme(isDark)
}
