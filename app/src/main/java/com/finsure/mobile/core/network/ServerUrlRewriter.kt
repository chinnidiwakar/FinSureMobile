package com.finsure.mobile.core.network

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Rebuilds an absolute request URL against a user-configured server base, preserving
 * any base path (e.g. `https://host/api` + `/v1/dashboard/summary` →
 * `https://host/api/v1/dashboard/summary`) and the original query string.
 */
object ServerUrlRewriter {

    fun rewrite(requestUrl: HttpUrl, serverBaseUrl: String): HttpUrl {
        val base = requireNotNull(serverBaseUrl.toHttpUrlOrNull()) {
            "Invalid server URL: $serverBaseUrl"
        }
        val builder = base.newBuilder()
        val path = requestUrl.encodedPath.trimStart('/')
        if (path.isNotEmpty()) {
            builder.addEncodedPathSegments(path)
        }
        for (name in requestUrl.queryParameterNames) {
            for (value in requestUrl.queryParameterValues(name)) {
                builder.addQueryParameter(name, value)
            }
        }
        return builder.build()
    }
}
