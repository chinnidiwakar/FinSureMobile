package com.finsure.mobile.core.network

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
 *
 * Persistence is fully asynchronous: mutations update an in-memory snapshot immediately
 * (so OkHttp request threads never block) and a serialized writer flushes snapshots on
 * an IO scope after the initial preload completes.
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
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()
    private val preloadDone = CompletableDeferred<Unit>()

    @Volatile
    private var loaded = false

    init {
        scope.launch {
            try {
                val saved = runCatching { prefs.readCookieHeader() }.getOrNull()
                if (!saved.isNullOrBlank()) {
                    runCatching { json.decodeFromString<List<StoredCookie>>(saved) }
                        .getOrDefault(emptyList())
                        .forEach { cookie ->
                            // Never clobber a cookie written while preload was in flight.
                            store.putIfAbsent(key(cookie.host, cookie.name, cookie.path), cookie)
                        }
                }
            } finally {
                loaded = true
                preloadDone.complete(Unit)
            }
        }
    }

    private fun key(host: String, name: String, path: String) = "$host|$name|$path"

    /** Suspends until the persisted cookie snapshot has been merged in-memory. */
    suspend fun awaitLoaded() = preloadDone.await()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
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
        if (changed) persistAsync()
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        // Reads only the in-memory snapshot; never blocks the request thread on disk.
        if (!loaded) return emptyList()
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

    suspend fun clearHost(host: String) {
        awaitLoaded()
        val removed = store.keys.filter { it.startsWith("$host|") }
        removed.forEach(store::remove)
        if (removed.isNotEmpty()) persistAndAwait()
    }

    suspend fun clear() {
        awaitLoaded()
        store.clear()
        persistAndAwait()
    }

    /** Fire-and-forget write that always serializes *after* the preload merge. */
    private fun persistAsync() {
        scope.launch {
            preloadDone.await()
            writeMutex.withLock { writeSnapshotLocked() }
        }
    }

    /** Awaits the write so logout/server-switch cannot race a stale cookie back in. */
    private suspend fun persistAndAwait() {
        preloadDone.await()
        writeMutex.withLock { writeSnapshotLocked() }
    }

    private suspend fun writeSnapshotLocked() {
        val snapshot = store.values.toList()
        val serialized = runCatching { json.encodeToString(snapshot) }.getOrNull()
        prefs.saveCookieHeader(serialized)
    }
}
