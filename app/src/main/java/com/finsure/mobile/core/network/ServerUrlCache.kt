package com.finsure.mobile.core.network

/**
 * Non-blocking, thread-safe cache of the configured FinOS server URL. The OkHttp
 * interceptor reads [snapshot] from request threads without ever touching DataStore;
 * an eager collector and write-through saves keep the cache warm.
 */
class ServerUrlCache(initial: String = "") {
    @Volatile
    private var value: String = initial

    fun snapshot(): String = value

    fun update(url: String) {
        value = url
    }
}
