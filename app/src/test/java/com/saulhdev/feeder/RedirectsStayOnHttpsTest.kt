package com.saulhdev.feeder

import com.saulhdev.feeder.manager.bookmarks.onlyPublicHttps
import com.saulhdev.feeder.manager.models.getResponse
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URL

/**
 * Feeds, articles, pictures and the weather are only ever asked for over
 * https, wherever a site sends the app next (Szept 992).
 */
class RedirectsStayOnHttpsTest {

    private fun ask(client: OkHttpClient, url: String): Pair<Int, String> =
        client.newCall(Request.Builder().url(url).build()).execute().use { it.code to it.body.string() }

    private fun FakeWeb.addresses() = asked.map { (if (it.secure) "https://" else "http://") + it.host + it.path }

    @Test
    fun `a redirect to an http address is asked for over https`() {
        FakeWeb { r ->
            when {
                !r.secure -> Answer(200, "in clear")
                r.host == "203.0.113.1" -> Answer(302, headers = mapOf("Location" to "http://203.0.113.2/new?a=b"))
                else -> Answer(200, "over https")
            }
        }.use { web ->
            assertEquals(200 to "over https", ask(OkHttpClient.Builder().onlyPublicHttps().build(), "http://203.0.113.1/feed"))
            assertEquals(listOf("https://203.0.113.1/feed", "https://203.0.113.2/new?a=b"), web.addresses())
        }
    }

    @Test
    fun `a site that sends https back to http is left there, not asked round and round`() {
        FakeWeb { r -> Answer(301, headers = mapOf("Location" to "http://${r.host}${r.path}")) }.use { web ->
            assertEquals(301, ask(OkHttpClient.Builder().onlyPublicHttps().build(), "https://203.0.113.1/feed").first)
            assertEquals(listOf("https://203.0.113.1/feed"), web.addresses())
        }
    }

    @Test
    fun `an endless chain of redirects ends`() {
        var n = 0
        FakeWeb { Answer(302, headers = mapOf("Location" to "http://203.0.113.1/${n++}")) }.use { web ->
            assertEquals(302, ask(OkHttpClient.Builder().onlyPublicHttps().build(), "https://203.0.113.1/feed").first)
            assertTrue("${web.asked.size}", web.asked.size <= 7)
            assertTrue(web.asked.all { it.secure })
        }
    }

    @Test
    fun `a feed's password stays with the feed's own site`() {
        FakeWeb { r ->
            when {
                r.host != "203.0.113.1" -> Answer(401, headers = mapOf("WWW-Authenticate" to "Basic realm=\"x\""))
                r.headers["authorization"] == null -> Answer(401, headers = mapOf("WWW-Authenticate" to "Basic realm=\"x\""))
                else -> Answer(302, headers = mapOf("Location" to "http://203.0.113.2/feed"))
            }
        }.use { web ->
            val client = OkHttpClient.Builder().onlyPublicHttps().build()
            val code = runBlocking { client.getResponse(URL("https://reader:secret@203.0.113.1/feed")).use { it.code } }
            assertEquals(401, code)
            assertTrue(web.asked.any { it.host == "203.0.113.1" && it.headers["authorization"] != null })
            assertFalse(web.asked.any { it.host == "203.0.113.2" && it.headers["authorization"] != null })
            assertTrue(web.asked.all { it.secure })
        }
    }

    @Test
    fun `a client that asks for http anyway gets no connection`() {
        // The guard behind the guard: redirects between https and http
        // switched back on, so OkHttp itself goes to the http address.
        FakeWeb { Answer(302, headers = mapOf("Location" to "http://203.0.113.2/new")) }.use { web ->
            val client = OkHttpClient.Builder().onlyPublicHttps().followSslRedirects(true).build()
            val failed = runCatching { ask(client, "https://203.0.113.1/feed") }.exceptionOrNull()
            assertTrue("$failed", failed is java.net.UnknownServiceException)
            assertEquals(listOf("https://203.0.113.1/feed"), web.addresses())
        }
    }
}
