package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.PersistentCookieJar
import com.finsure.mobile.core.network.SessionPreferences
import com.finsure.mobile.data.model.LoginRequest
import com.finsure.mobile.data.model.PersonInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.decodeFromJsonElement
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

sealed interface SessionState {
    data class Authenticated(val person: PersonInfo) : SessionState
    data object Unauthenticated : SessionState
    data object Unreachable : SessionState
}

@Singleton
class AuthRepository @Inject constructor(
    private val api: FinosApiService,
    private val cookieJar: PersistentCookieJar,
    private val prefs: SessionPreferences,
    private val json: Json,
) {
    val serverUrlFlow: Flow<String> = prefs.serverUrlFlow
    val serverUrlState: StateFlow<String> = prefs.serverUrlState
    val hasSignedInFlow: Flow<Boolean> = prefs.hasSignedInFlow

    /**
     * `/v1/auth/me` answers 200 with a `null` body when there is no session, and throws
     * on real transport failure — those two cases must not be conflated.
     */
    suspend fun checkExistingSession(): SessionState = try {
        val element = api.me()
        if (element is JsonNull) {
            SessionState.Unauthenticated
        } else {
            SessionState.Authenticated(json.decodeFromJsonElement(PersonInfo.serializer(), element))
        }
    } catch (e: HttpException) {
        if (e.code() == 401) SessionState.Unauthenticated else SessionState.Unreachable
    } catch (e: IOException) {
        SessionState.Unreachable
    } catch (e: Exception) {
        SessionState.Unauthenticated
    }

    suspend fun login(
        serverUrl: String,
        email: String,
        password: String,
    ): Result<PersonInfo> {
        if (SessionPreferences.sanitizeServerUrl(serverUrl) == null) {
            return Result.failure(IllegalArgumentException("Enter a valid server URL (https://… or http://…)"))
        }
        return runCatching {
            prefs.saveServerUrl(serverUrl)
            val person = api.login(LoginRequest(email = email.trim(), password = password))
            prefs.setHasSignedIn(true)
            person
        }
    }

    suspend fun logout() {
        runCatching { api.logout() }
        cookieJar.clear()
        prefs.clearSession()
        prefs.setHasSignedIn(false)
    }

    /**
     * Points the client at a different FinOS instance. Host-scoped cookies make the old
     * session unusable, so the user is signed out and sent back to login.
     */
    suspend fun switchServer(serverUrl: String): Boolean {
        if (!prefs.saveServerUrl(serverUrl)) return false
        cookieJar.clear()
        prefs.clearForServerSwitch()
        return true
    }

    /** Drops local auth state after a 401 without calling the API. */
    suspend fun clearExpiredSession() {
        cookieJar.clear()
        prefs.clearSession()
    }
}
