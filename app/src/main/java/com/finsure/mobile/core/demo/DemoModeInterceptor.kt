package com.finsure.mobile.core.demo

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer

/**
 * Intercepts `/v1/` API requests when [DemoSessionState.isDemoActive] is true and returns
 * realistic offline JSON from [DemoDataStore]. Completely transparent in normal mode.
 */
class DemoModeInterceptor(
    private val store: DemoDataStore,
) : Interceptor {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override fun intercept(chain: Interceptor.Chain): Response {
        if (!DemoSessionState.isDemoActive) {
            return chain.proceed(chain.request())
        }

        val req = chain.request()
        val url = req.url
        val queryMap = buildMap {
            for (i in 0 until url.querySize) {
                val value = url.queryParameterValue(i) ?: continue
                put(url.queryParameterName(i), value)
            }
        }
        val bodyString = req.body?.let { body ->
            val buffer = Buffer()
            body.writeTo(buffer)
            buffer.readUtf8()
        }

        val (statusCode, jsonBody) = store.handle(req.method, url.encodedPath, queryMap, bodyString)
        return Response.Builder()
            .request(req)
            .protocol(Protocol.HTTP_1_1)
            .code(statusCode)
            .message(if (statusCode in 200..299) "OK" else "Error")
            .body(jsonBody.toResponseBody(jsonMediaType))
            .build()
    }
}
