package com.finsure.mobile.core.demo

import com.finsure.mobile.data.model.PersonInfo

/**
 * Tracks whether the app is currently running inside the offline, in-memory Demo Mode.
 *
 * When active, [DemoModeInterceptor] serves realistic sample data for every `/v1/` endpoint
 * without requiring any server URL, network connection, or real credentials.
 */
object DemoSessionState {
    @Volatile
    var isDemoActive: Boolean = false
        private set

    val demoPerson = PersonInfo(
        id = "demo-user-0000-0000-000000000001",
        name = "Aarav Sharma",
        email = "demo@finsure.app",
        role = "user",
        isActive = true,
    )

    fun enable() {
        isDemoActive = true
    }

    fun disable() {
        isDemoActive = false
    }
}
