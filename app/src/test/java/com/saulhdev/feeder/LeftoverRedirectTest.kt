package com.saulhdev.feeder

import com.saulhdev.feeder.utils.ImageTrace
import com.saulhdev.feeder.utils.LeftoverRedirect
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pictures that failed with a redirect OkHttp did not follow (Szept 563, ADB
 * run 7 December 2026: 12 of 289, every one "http 301").
 */
class LeftoverRedirectTest {

    private val from = "https://img.example.org/a/b.jpg".toHttpUrl()

    @Test
    fun `each reason OkHttp leaves a redirect is named`() {
        assertEquals(LeftoverRedirect.NO_LOCATION, LeftoverRedirect.problem(from, null))
        assertEquals(LeftoverRedirect.NO_LOCATION, LeftoverRedirect.problem(from, "  "))
        assertEquals(LeftoverRedirect.OTHER_SCHEME, LeftoverRedirect.problem(from, "ftp://cdn.example.org/x.jpg"))
        assertEquals(LeftoverRedirect.BAD_PORT, LeftoverRedirect.problem(from, "https://cdn.example.org:abc/x.jpg"))
        assertEquals(LeftoverRedirect.BAD_HOST, LeftoverRedirect.problem(from, "https://cdn.exa mple.org/x.jpg"))
        assertEquals(LeftoverRedirect.BAD_HOST, LeftoverRedirect.problem(from, "https://[bad]/x.jpg"))
        assertEquals(LeftoverRedirect.NOT_FOLLOWED, LeftoverRedirect.problem(from, "https://cdn.example.org/x.jpg"))
    }

    @Test
    fun `only an address a browser would forgive is tried again`() {
        assertEquals(
            "https://cdn.example.org/x.jpg",
            LeftoverRedirect.repaired(from, "https://cdn.example.org:abc/x.jpg").toString(),
        )
        assertEquals(
            "https://cdn.example.org/x.jpg",
            LeftoverRedirect.repaired(from, "https://cdn.exa mple.org/x.jpg").toString(),
        )
        assertNull(LeftoverRedirect.repaired(from, null))
        assertNull(LeftoverRedirect.repaired(from, "ftp://cdn.example.org/x.jpg"))
        // OkHttp could read it and did not follow: nothing to repair here.
        assertNull(LeftoverRedirect.repaired(from, "https://cdn.example.org/x.jpg"))
    }

    /** Stands in for the network, below the interceptor under test. */
    private fun client(answer: (Request) -> Response) = OkHttpClient.Builder()
        .addInterceptor(LeftoverRedirect.interceptor)
        .addInterceptor(Interceptor { answer(it.request()) })
        .build()

    private fun response(request: Request, code: Int, location: String? = null) = Response.Builder()
        .request(request).protocol(Protocol.HTTP_2).code(code).message("")
        .apply { if (location != null) header("Location", location) }
        .body("".toResponseBody()).build()

    @Test
    fun `a repairable redirect is fetched once more, at the repaired address`() {
        val asked = mutableListOf<String>()
        val result = client { request ->
            asked += request.url.toString()
            if (request.url.host == "img.example.org") response(request, 301, "https://cdn.example.org:abc/x.jpg")
            else response(request, 200)
        }.newCall(Request.Builder().url(from).build()).execute()
        assertEquals(200, result.code)
        assertEquals(listOf(from.toString(), "https://cdn.example.org/x.jpg"), asked)
    }

    @Test
    fun `an unrepairable redirect reaches the report with its reason and no address`() {
        val result = client { response(it, 301) }.newCall(Request.Builder().url(from).build()).execute()
        assertEquals(301, result.code)
        // What Coil 2 throws for it: HttpException's message is "HTTP <code>: <message>".
        val reason = ImageTrace.reasonOf(RuntimeException("HTTP ${result.code}: ${result.message}"))
        assertEquals("http 301 (no Location)", reason)
    }

    @Test
    fun `other statuses pass through untouched`() {
        val result = client { response(it, 404) }.newCall(Request.Builder().url(from).build()).execute()
        assertEquals(404, result.code)
        assertEquals("http 404", ImageTrace.reasonOf(RuntimeException("HTTP 404: Not Found")))
    }
}
