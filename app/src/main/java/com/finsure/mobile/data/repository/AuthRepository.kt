package com.finsure.mobile.data.repository

import com.finsure.mobile.core.network.FinosApiService
import com.finsure.mobile.core.network.PersistentCookieJar
import com.finsure.mobile.core.network.SessionPreferences
import com.finsure.mobile.data.model.LoginRequest
import com.finsure.mobile.data.model.PersonInfo
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val api: FinosApiService,
    private val cookieJar: PersistentCookieJar,
    private val prefs: SessionPreferences,
) {
    val serverUrlFlow: Flow<String> = prefs.serverUrlFlow
    val hasSignedInFlow: Flow<Boolean> = prefs.hasSignedInFlow

    suspend fun checkExistingSession(): PersonInfo? {
        return try {
            api.me()
        } catch (_: Exception) {
            null
        }
    }

    suspend fun login(
        serverUrl: String,
        email: String,
        password: String,
    ): Result<PersonInfo> = runCatching {
        prefs.saveServerUrl(serverUrl)
        val person = api.login(LoginRequest(email = email.trim(), password = password))
        prefs.setHasSignedIn(true)
        person
    }

    suspend fun logout() {
        runCatching { api.logout() }
        cookieJar.clear()
        prefs.clearSession()
    }
}
