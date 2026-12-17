package com.finsure.mobile.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsure.mobile.core.network.SessionPreferences
import com.finsure.mobile.data.model.PersonInfo
import com.finsure.mobile.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject

data class LoginUiState(
    val serverUrl: String = SessionPreferences.DEFAULT_SERVER_URL,
    val isServerExpanded: Boolean = true,
    val email: String = "",
    val password: String = "",
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val savedUrl = authRepository.serverUrlFlow.first()
            val signedInBefore = authRepository.hasSignedInFlow.first()
            _uiState.update {
                it.copy(
                    serverUrl = savedUrl,
                    isServerExpanded = !signedInBefore,
                )
            }
        }
    }

    fun onServerUrlChange(value: String) {
        _uiState.update { it.copy(serverUrl = value, errorMessage = null) }
    }

    fun toggleServerExpanded() {
        _uiState.update { it.copy(isServerExpanded = !it.isServerExpanded) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun signIn(onSuccess: (PersonInfo) -> Unit) {
        val state = _uiState.value
        val url = state.serverUrl.trim()
        val email = state.email.trim()
        val password = state.password

        if (SessionPreferences.sanitizeServerUrl(url) == null) {
            _uiState.update { it.copy(errorMessage = "Enter a valid server URL (https://… or http://…)") }
            return
        }
        if (email.isBlank() || !email.contains("@")) {
            _uiState.update { it.copy(errorMessage = "Enter a valid email address") }
            return
        }
        if (password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter your password") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.login(url, email, password)
            result.fold(
                onSuccess = { person ->
                    _uiState.update { it.copy(isLoading = false) }
                    onSuccess(person)
                },
                onFailure = { err ->
                    val message = when (err) {
                        is HttpException -> when (err.code()) {
                            401 -> "Invalid email or password"
                            403 -> "Account is disabled"
                            429 -> "Too many attempts. Wait a moment and retry."
                            else -> "Server error (${err.code()})"
                        }
                        is IOException -> "Unable to reach server. Check the URL and your connection."
                        else -> err.localizedMessage ?: "Unable to reach server"
                    }
                    _uiState.update { it.copy(isLoading = false, errorMessage = message) }
                },
            )
        }
    }
}
