package com.finsure.mobile.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsure.mobile.core.network.SessionPreferences
import com.finsure.mobile.data.model.PersonInfo
import com.finsure.mobile.data.repository.AuthRepository
import com.finsure.mobile.data.repository.LoginOutcome
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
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
    /** Account has TOTP MFA enabled — waiting for an authenticator/recovery code. */
    val isMfaStep: Boolean = false,
    val challengeToken: String? = null,
    val mfaCode: String = "",
)

private val errorJson = Json { ignoreUnknownKeys = true }

/** Pull the FastAPI `detail` message out of an error response body. */
private fun httpErrorDetail(err: HttpException): String? {
    val body = runCatching { err.response()?.errorBody()?.string() }.getOrNull() ?: return null
    return runCatching {
        val root = errorJson.parseToJsonElement(body)
        (root as? JsonObject)?.get("detail")?.jsonPrimitive?.contentOrNull
    }.getOrNull()?.takeIf { it.isNotBlank() }
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    init {
        // Keep the form's server in sync with the saved preference: this ViewModel
        // is activity-scoped, so a server switch while signed out must not leave a
        // stale URL that the next sign-in silently writes back.
        viewModelScope.launch {
            authRepository.serverUrlFlow.collect { savedUrl ->
                _uiState.update { it.copy(serverUrl = savedUrl) }
            }
        }
        viewModelScope.launch {
            val signedInBefore = authRepository.hasSignedInFlow.first()
            _uiState.update { it.copy(isServerExpanded = !signedInBefore) }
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

    fun onMfaCodeChange(value: String) {
        _uiState.update { it.copy(mfaCode = value.take(32), errorMessage = null) }
    }

    /** Leave the two-factor step and go back to the email/password form. */
    fun backToPasswordStep() {
        _uiState.update {
            it.copy(isMfaStep = false, challengeToken = null, mfaCode = "", errorMessage = null)
        }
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
                onSuccess = { outcome ->
                    when (outcome) {
                        is LoginOutcome.Authenticated -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    isMfaStep = false,
                                    challengeToken = null,
                                    mfaCode = "",
                                    email = "",
                                    password = "",
                                    isPasswordVisible = false,
                                    errorMessage = null,
                                )
                            }
                            onSuccess(outcome.person)
                        }
                        is LoginOutcome.MfaRequired -> {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    isMfaStep = true,
                                    challengeToken = outcome.challengeToken,
                                    mfaCode = "",
                                    errorMessage = null,
                                )
                            }
                        }
                    }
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

    /** Finish login with a 6-digit TOTP code (or a recovery code). */
    fun submitMfaCode(onSuccess: (PersonInfo) -> Unit) {
        val state = _uiState.value
        val token = state.challengeToken
        if (token.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    isMfaStep = false,
                    errorMessage = "Sign in again to get a new two-factor challenge.",
                )
            }
            return
        }
        val code = state.mfaCode.trim()
        if (code.length < 6) {
            _uiState.update { it.copy(errorMessage = "Enter the 6-digit code from your authenticator app") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.verifyMfaLogin(
                serverUrl = state.serverUrl.trim(),
                email = state.email.trim(),
                password = state.password,
                challengeToken = token,
                code = code,
            )
            result.fold(
                onSuccess = { person ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isMfaStep = false,
                            challengeToken = null,
                            mfaCode = "",
                            email = "",
                            password = "",
                            isPasswordVisible = false,
                            errorMessage = null,
                        )
                    }
                    onSuccess(person)
                },
                onFailure = { err ->
                    val detail = (err as? HttpException)?.let(::httpErrorDetail)
                    val expired = detail?.let {
                        it.contains("expired", ignoreCase = true) ||
                            it.contains("Invalid MFA session", ignoreCase = true)
                    } == true
                    val message = when {
                        err is HttpException && err.code() == 429 ->
                            "Too many attempts. Wait a moment and retry."
                        err is HttpException && err.code() == 401 && expired ->
                            "Two-factor challenge expired. Sign in again."
                        err is HttpException && err.code() == 401 ->
                            detail ?: "Invalid code. Check your authenticator app and try again."
                        err is HttpException -> "Server error (${err.code()})"
                        err is IOException -> "Unable to reach server. Check the URL and your connection."
                        else -> err.localizedMessage ?: "Unable to verify code"
                    }
                    _uiState.update {
                        if (expired) {
                            it.copy(
                                isLoading = false,
                                isMfaStep = false,
                                challengeToken = null,
                                mfaCode = "",
                                errorMessage = message,
                            )
                        } else {
                            it.copy(isLoading = false, errorMessage = message)
                        }
                    }
                },
            )
        }
    }
}
