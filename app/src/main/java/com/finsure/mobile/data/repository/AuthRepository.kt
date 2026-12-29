package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.PersistentCookieJar
import com.finsure.mobile.core.network.SecureCredentialStore
import com.finsure.mobile.core.network.SessionPreferences
import com.finsure.mobile.data.model.LoginRequest
import com.finsure.mobile.data.model.MfaVerifyLoginRequest
import com.finsure.mobile.data.model.PersonInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

sealed interface SessionState {
    data class Authenticated(val person: PersonInfo) : SessionState
    data object Unauthenticated : SessionState
    data object Unreachable : SessionState
}

/** Result of the password step: either fully signed in, or a TOTP challenge to finish. */
sealed interface LoginOutcome {
    data class Authenticated(val person: PersonInfo) : LoginOutcome
    data class MfaRequired(val challengeToken: String) : LoginOutcome
}

@Singleton
class AuthRepository @Inject constructor(
    private val api: FinosApiService,
    private val cookieJar: PersistentCookieJar,
    private val prefs: SessionPreferences,
    private val credentialStore: SecureCredentialStore,
    private val json: Json,
) {
    val serverUrlFlow: Flow<String> = prefs.serverUrlFlow
    val serverUrlState: StateFlow<String> = prefs.serverUrlState
    val hasSignedInFlow: Flow<Boolean> = prefs.hasSignedInFlow

    /**
     * Checks `/v1/auth/me`. When the backend's 24h idle Redis session has expired
     * (`null` body or `401`), silently re-authenticates using Keystore-encrypted
     * credentials so the user stays logged in across days/restarts.
     */
    suspend fun checkExistingSession(): SessionState {
        // Fresh install with no server URL configured → go straight to Login / Demo Mode,
        // never to the "Can't reach FinOS" error screen.
        if (prefs.readServerUrl().isBlank()) {
            return SessionState.Unauthenticated
        }
        return try {
            // Wait for the cookie snapshot off-main so /me replays the persisted session.
            withContext(Dispatchers.IO) { cookieJar.awaitLoaded() }
            val element = api.me()
            if (element is JsonNull) {
                trySilentReLogin()
            } else {
                SessionState.Authenticated(json.decodeFromJsonElement(PersonInfo.serializer(), element))
            }
        } catch (e: HttpException) {
            if (e.code() == 401) trySilentReLogin() else SessionState.Unreachable
        } catch (_: IOException) {
            SessionState.Unreachable
        } catch (_: Exception) {
            trySilentReLogin()
        }
    }

    suspend fun trySilentReLogin(): SessionState {
        val creds = withContext(Dispatchers.IO) { credentialStore.load() }
            ?: return SessionState.Unauthenticated
        val currentServer = prefs.readServerUrl()
        if (creds.serverUrl != currentServer) return SessionState.Unauthenticated

        return try {
            val raw = api.login(LoginRequest(email = creds.email, password = creds.password))
            if (raw is JsonObject && raw["mfa_required"]?.jsonPrimitive?.booleanOrNull == true) {
                return SessionState.Unauthenticated
            }
            val person = json.decodeFromJsonElement(PersonInfo.serializer(), raw)
            prefs.setHasSignedIn(true)
            SessionState.Authenticated(person)
        } catch (e: HttpException) {
            if (e.code() == 401 || e.code() == 403) {
                withContext(Dispatchers.IO) { credentialStore.clear() }
                SessionState.Unauthenticated
            } else {
                SessionState.Unreachable
            }
        } catch (_: IOException) {
            SessionState.Unreachable
        } catch (_: Exception) {
            SessionState.Unauthenticated
        }
    }

    suspend fun login(
        serverUrl: String,
        email: String,
        password: String,
    ): Result<LoginOutcome> {
        val normalized = SessionPreferences.sanitizeServerUrl(serverUrl)
            ?: return Result.failure(IllegalArgumentException("Enter a valid server URL (https://… or http://…)"))
        return try {
            prefs.saveServerUrl(normalized)
            val raw = api.login(LoginRequest(email = email.trim(), password = password))
            if (raw is JsonObject && raw["mfa_required"]?.jsonPrimitive?.booleanOrNull == true) {
                val challenge = raw["challenge_token"]?.jsonPrimitive?.contentOrNull
                if (challenge.isNullOrBlank()) {
                    return Result.failure(
                        IllegalStateException("Server asked for a two-factor code but didn't return a challenge token.")
                    )
                }
                return Result.success(LoginOutcome.MfaRequired(challenge))
            }
            val person = json.decodeFromJsonElement(PersonInfo.serializer(), raw)
            prefs.setHasSignedIn(true)
            withContext(Dispatchers.IO) { credentialStore.save(normalized, email.trim(), password) }
            Result.success(LoginOutcome.Authenticated(person))
        } catch (ce: kotlin.coroutines.cancellation.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /**
     * Second step of login when the account has TOTP MFA enabled: verify the
     * challenge from [login] with a 6-digit authenticator code (or a recovery
     * code). On success stores the session cookie + encrypted credentials.
     */
    suspend fun verifyMfaLogin(
        serverUrl: String,
        email: String,
        password: String,
        challengeToken: String,
        code: String,
    ): Result<PersonInfo> {
        val normalized = SessionPreferences.sanitizeServerUrl(serverUrl)
            ?: return Result.failure(IllegalArgumentException("Enter a valid server URL (https://… or http://…)"))
        return try {
            prefs.saveServerUrl(normalized)
            val person = api.verifyMfaLogin(
                MfaVerifyLoginRequest(challengeToken = challengeToken, code = code.trim())
            )
            prefs.setHasSignedIn(true)
            withContext(Dispatchers.IO) { credentialStore.save(normalized, email.trim(), password) }
            Result.success(person)
        } catch (ce: kotlin.coroutines.cancellation.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun logout() {
        runCatching { api.logout() }
        withContext(Dispatchers.IO) {
            credentialStore.clear()
            cookieJar.clear()
        }
        prefs.clearSession()
        prefs.setHasSignedIn(false)
    }

    /**
     * Points the client at a different FinOS instance. Host-scoped cookies make the old
     * session unusable, so the user is signed out and sent back to login.
     */
    suspend fun switchServer(serverUrl: String): Boolean {
        if (!prefs.saveServerUrl(serverUrl)) return false
        withContext(Dispatchers.IO) {
            credentialStore.clear()
            cookieJar.clear()
        }
        prefs.clearForServerSwitch()
        return true
    }

    /** Drops local auth state after an unrecoverable 401 without calling the API. */
    suspend fun clearExpiredSession() {
        withContext(Dispatchers.IO) {
            credentialStore.clear()
            cookieJar.clear()
        }
        prefs.clearSession()
    }
}
