package com.finsure.mobile.core.session

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * App-wide signal for authentication state changes discovered outside a ViewModel's
 * control (an OkHttp 401). The activity-scoped [com.finsure.mobile.feature.app.AppViewModel]
 * listens and drops the user back to the login screen.
 */
@Singleton
class SessionEventBus @Inject constructor() {

    private val _events = MutableSharedFlow<SessionEvent>(
        replay = 0,
        extraBufferCapacity = 4,
    )
    val events: SharedFlow<SessionEvent> = _events.asSharedFlow()

    fun notifyUnauthorized() {
        _events.tryEmit(SessionEvent.Unauthorized)
    }
}

sealed interface SessionEvent {
    data object Unauthorized : SessionEvent
}
