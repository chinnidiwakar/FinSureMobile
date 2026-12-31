package com.finsure.mobile.feature.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsure.mobile.core.demo.DemoDataStore
import com.finsure.mobile.core.demo.DemoSessionState
import com.finsure.mobile.core.haptics.HapticIntensity
import com.finsure.mobile.core.network.SessionPreferences
import com.finsure.mobile.core.session.SessionEvent
import com.finsure.mobile.core.session.SessionEventBus
import com.finsure.mobile.data.model.PersonInfo
import com.finsure.mobile.data.repository.AppearanceRepository
import com.finsure.mobile.data.repository.AuthRepository
import com.finsure.mobile.data.repository.PreferencesRepository
import com.finsure.mobile.data.repository.SessionState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface AuthGate {
    data object Checking : AuthGate
    data class Login(val reason: String? = null) : AuthGate
    data object Unreachable : AuthGate
    data class Authenticated(val person: PersonInfo) : AuthGate
}

@HiltViewModel
class AppViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val preferences: SessionPreferences,
    private val preferencesRepository: PreferencesRepository,
    private val appearanceRepository: AppearanceRepository,
    private val sessionEventBus: SessionEventBus,
    private val demoDataStore: DemoDataStore,
) : ViewModel() {

    private val _gate = MutableStateFlow<AuthGate>(AuthGate.Checking)
    val gate: StateFlow<AuthGate> = _gate.asStateFlow()

    val serverUrl: StateFlow<String> = authRepository.serverUrlState

    val themeSwitchingEnabled: StateFlow<Boolean> = appearanceRepository.themeSwitchingEnabled

    val isDarkTheme: StateFlow<Boolean> = combine(
        preferences.isDarkThemeFlow,
        appearanceRepository.themeSwitchingEnabled,
    ) { darkPref, switchingEnabled ->
        if (!switchingEnabled) true else darkPref ?: true
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = true,
    )

    val isAmoledTheme: StateFlow<Boolean> = preferences.isAmoledThemeFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = false,
    )

    val isScreenPrivacyEnabled: StateFlow<Boolean> = preferences.isScreenPrivacyFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = false,
    )

    val isBiometricLockEnabled: StateFlow<Boolean> = preferences.isBiometricLockEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = false,
    )

    val isHapticsEnabled: StateFlow<Boolean> = preferencesRepository.isHapticsEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = true,
    )

    val hapticIntensity: StateFlow<HapticIntensity> = preferencesRepository.hapticIntensityFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HapticIntensity.BALANCED,
    )

    val isSoundEnabled: StateFlow<Boolean> = preferences.isSoundEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = false,
    )

    /** Starts true so the one-time notification prompt never flashes before prefs load. */
    val notificationsAsked: StateFlow<Boolean> = preferencesRepository.notificationsAskedFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = true,
    )

    private var isChecking = false
    private var handlingUnauthorized = false

    init {
        viewModelScope.launch {
            sessionEventBus.events.collect { event ->
                if (event is SessionEvent.Unauthorized) {
                    handleUnauthorized()
                }
            }
        }
        checkSession()
        refreshAppearance()
    }

    fun refreshAppearance() {
        viewModelScope.launch { appearanceRepository.refresh() }
    }

    fun checkSession() {
        if (isChecking) return
        isChecking = true
        _gate.value = AuthGate.Checking
        viewModelScope.launch {
            when (val state = authRepository.checkExistingSession()) {
                is SessionState.Authenticated -> _gate.value = AuthGate.Authenticated(state.person)
                SessionState.Unauthenticated -> _gate.value = AuthGate.Login()
                SessionState.Unreachable -> _gate.value = AuthGate.Unreachable
            }
            appearanceRepository.refresh()
            isChecking = false
        }
    }

    fun onLoginSuccess(person: PersonInfo) {
        DemoSessionState.disable()
        _gate.value = AuthGate.Authenticated(person)
        refreshAppearance()
    }

    fun enterDemoMode() {
        demoDataStore.reset()
        DemoSessionState.enable()
        _gate.value = AuthGate.Authenticated(DemoSessionState.demoPerson)
        refreshAppearance()
    }

    fun signOut() {
        viewModelScope.launch {
            if (DemoSessionState.isDemoActive) {
                DemoSessionState.disable()
                demoDataStore.reset()
            } else {
                authRepository.logout()
            }
            _gate.value = AuthGate.Login()
        }
    }

    fun changeServer(serverUrl: String) {
        viewModelScope.launch {
            DemoSessionState.disable()
            if (authRepository.switchServer(serverUrl)) {
                _gate.value = AuthGate.Login(reason = "Server changed. Sign in to continue.")
            }
        }
    }

    fun setDarkTheme(isDark: Boolean) {
        if (!appearanceRepository.themeSwitchingEnabled.value) return
        viewModelScope.launch { preferences.setDarkTheme(isDark) }
    }

    fun setAmoledTheme(enabled: Boolean) {
        viewModelScope.launch { preferences.setAmoledTheme(enabled) }
    }

    fun markNotificationsAsked() {
        viewModelScope.launch { preferencesRepository.setNotificationsAsked(true) }
    }

    fun setAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAlertsEnabled(enabled) }
    }

    fun goToLogin() {
        _gate.value = AuthGate.Login()
    }

    private fun handleUnauthorized() {
        if (handlingUnauthorized) return
        if (_gate.value is AuthGate.Login) return
        handlingUnauthorized = true
        viewModelScope.launch {
            when (val renewed = authRepository.trySilentReLogin()) {
                is SessionState.Authenticated -> {
                    _gate.value = AuthGate.Authenticated(renewed.person)
                }
                SessionState.Unreachable -> {
                    _gate.value = AuthGate.Unreachable
                }
                SessionState.Unauthenticated -> {
                    authRepository.clearExpiredSession()
                    _gate.value = AuthGate.Login(reason = "Your session expired. Please sign in again.")
                }
            }
            handlingUnauthorized = false
        }
    }
}
