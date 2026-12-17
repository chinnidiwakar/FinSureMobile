package com.finsure.mobile

import com.finsure.mobile.core.network.ServerUrlRewriter
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ServerUrlRewriterTest {

    @Test
    fun appendsPathToBareHost() {
        val request = "https://placeholder.invalid/v1/transactions?page=2".toHttpUrl()
        val result = ServerUrlRewriter.rewrite(request, "https://finos.example.com")
        assertEquals("https://finos.example.com/v1/transactions?page=2", result.toString())
    }

    @Test
    fun preservesBasePathPrefix() {
        val request = "https://placeholder.invalid/v1/dashboard/summary".toHttpUrl()
        val result = ServerUrlRewriter.rewrite(request, "https://finos.example.com/api")
        assertEquals("https://finos.example.com/api/v1/dashboard/summary", result.toString())
    }

    @Test
    fun preservesQueryParameters() {
        val request = "https://placeholder.invalid/v1/transactions?page=3&search=netflix&needs_review=true".toHttpUrl()
        val result = ServerUrlRewriter.rewrite(request, "https://finos.example.com")
        assertEquals("3", result.queryParameter("page"))
        assertEquals("netflix", result.queryParameter("search"))
        assertEquals("true", result.queryParameter("needs_review"))
    }

    @Test
    fun rejectsInvalidServerUrl() {
        val request = "https://placeholder.invalid/v1/auth/me".toHttpUrl()
        val error = assertThrows(IllegalArgumentException::class.java) {
            ServerUrlRewriter.rewrite(request, "not a url")
        }
        assertEquals(true, error.message?.contains("Invalid server URL"))
        assertEquals(null, "not a url".toHttpUrlOrNull())
    }
}
