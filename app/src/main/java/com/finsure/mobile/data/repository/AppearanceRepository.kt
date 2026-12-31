package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.safeApiCall
import com.finsure.mobile.data.model.AppearanceSettingsDto
import com.finsure.mobile.data.model.AppearanceSettingsUpdateRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppearanceRepository @Inject constructor(
    private val api: FinosApiService,
) {
    // Fail closed until the server policy loads: hide the toggle and stay dark.
    private val _themeSwitchingEnabled = MutableStateFlow(false)
    val themeSwitchingEnabled: StateFlow<Boolean> = _themeSwitchingEnabled.asStateFlow()

    suspend fun refresh() {
        safeApiCall { api.getAppearanceSettings() }
            .onSuccess { _themeSwitchingEnabled.value = it.themeSwitchingEnabled }
            .onFailure { _themeSwitchingEnabled.value = false }
    }

    suspend fun setThemeSwitchingEnabled(enabled: Boolean): Result<AppearanceSettingsDto> =
        safeApiCall {
            api.updateAppearanceSettings(AppearanceSettingsUpdateRequest(enabled))
        }.onSuccess { _themeSwitchingEnabled.value = it.themeSwitchingEnabled }
}
