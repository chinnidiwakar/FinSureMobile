package com.finsure.mobile.core.network

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PersistentCookieJar @Inject constructor(
    private val prefs: SessionPreferences,
) : CookieJar {

    private val cookieMap = ConcurrentHashMap<String, String>()
    private val ioScope = CoroutineScope(Dispatchers.IO)

    init {
        val saved = prefs.getCookieHeaderBlocking()
        if (!saved.isNullOrBlank()) {
            saved.split(";").forEach { pair ->
                val parts = pair.trim().split("=", limit = 2)
                if (parts.size == 2 && parts[0].isNotBlank()) {
                    cookieMap[parts[0]] = parts[1]
                }
            }
        }
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        var changed = false
        for (cookie in cookies) {
            if (cookie.expiresAt < System.currentTimeMillis() || cookie.value == "deleted") {
                if (cookieMap.remove(cookie.name) != null) changed = true
            } else {
                cookieMap[cookie.name] = cookie.value
                changed = true
            }
        }
        if (changed) {
            val serialized = cookieMap.entries.joinToString("; ") { "${it.key}=${it.value}" }
            ioScope.launch { prefs.saveCookieHeader(serialized) }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        return cookieMap.entries.map { (name, value) ->
            Cookie.Builder()
                .name(name)
                .value(value)
                .domain(url.host)
                .path("/")
                .build()
        }
    }

    fun clear() {
        cookieMap.clear()
        ioScope.launch { prefs.saveCookieHeader(null) }
    }
}
