package com.finsure.mobile.core.network

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Cookie store scoped by host, so switching servers can never replay one instance's
 * `finos_session` cookie against another. Persisted as JSON in DataStore.
 */
@Singleton
class PersistentCookieJar @Inject constructor(
    private val prefs: SessionPreferences,
) : CookieJar {

    @Serializable
    private data class StoredCookie(
        val host: String,
        val name: String,
        val value: String,
        val path: String = "/",
        val secure: Boolean = false,
        val expiresAt: Long = 0L,
    )

    private val store = ConcurrentHashMap<String, StoredCookie>()
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var loaded = false

    private fun key(host: String, name: String, path: String) = "$host|$name|$path"

    private fun ensureLoaded() {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val saved = prefs.getCookieHeaderBlocking()
            if (!saved.isNullOrBlank()) {
                runCatching { json.decodeFromString<List<StoredCookie>>(saved) }
                    .getOrDefault(emptyList())
                    .forEach { store[key(it.host, it.name, it.path)] = it }
            }
            loaded = true
        }
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        ensureLoaded()
        var changed = false
        for (cookie in cookies) {
            val stored = StoredCookie(
                host = url.host,
                name = cookie.name,
                value = cookie.value,
                path = cookie.path.ifBlank { "/" },
                secure = cookie.secure,
                expiresAt = cookie.expiresAt,
            )
            val k = key(stored.host, stored.name, stored.path)
            val expired = cookie.expiresAt < System.currentTimeMillis() || cookie.value == "deleted"
            if (expired) {
                if (store.remove(k) != null) changed = true
            } else {
                store[k] = stored
                changed = true
            }
        }
        if (changed) persist()
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        ensureLoaded()
        val now = System.currentTimeMillis()
        return store.values
            .asSequence()
            .filter { it.host == url.host }
            .filter { !it.secure || url.isHttps }
            .filter { now < it.expiresAt || it.expiresAt == 0L }
            .filter { url.encodedPath.startsWith(it.path) }
            .map { stored ->
                Cookie.Builder()
                    .name(stored.name)
                    .value(stored.value)
                    .domain(stored.host)
                    .path(stored.path)
                    .apply {
                        if (stored.secure) secure()
                        if (stored.expiresAt > 0L) expiresAt(stored.expiresAt)
                    }
                    .build()
            }
            .toList()
    }

    fun clearHost(host: String) {
        ensureLoaded()
        val removed = store.keys.filter { it.startsWith("$host|") }
        removed.forEach(store::remove)
        if (removed.isNotEmpty()) persist()
    }

    fun clear() {
        ensureLoaded()
        store.clear()
        persist()
    }

    private fun persist() {
        val snapshot = store.values.toList()
        val serialized = runCatching { json.encodeToString(snapshot) }.getOrNull()
        runBlocking { prefs.saveCookieHeader(serialized) }
    }
}
