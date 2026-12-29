package com.saulhdev.feeder

import com.saulhdev.feeder.manager.bookmarks.plainHttpAllowed
import com.saulhdev.feeder.manager.sync.greader.GoogleReaderApi
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ServerSocket
import java.util.Collections
import kotlin.concurrent.thread

/**
 * Szept 641 (GitHub #30): cleartext is allowed by the platform config, and
 * refused in the app except for the sync server reaching a home address.
 */
class PlainHttpAtHomeTest {

    private fun ip(s: String) = InetAddress.getByName(s)

    @Test
    fun `https is always allowed`() {
        assertTrue(plainHttpAllowed(isHttps = true, reached = ip("93.184.216.34")))
        assertTrue(plainHttpAllowed(isHttps = true, reached = null))
    }

    @Test
    fun `plain http reaches home addresses`() {
        listOf("192.168.1.50", "10.0.0.2", "172.16.5.4", "127.0.0.1", "169.254.1.1", "fd00::5", "fe80::1")
            .forEach { assertTrue(it, plainHttpAllowed(isHttps = false, reached = ip(it))) }
    }

    @Test
    fun `plain http over Tailscale's range is allowed, it is already encrypted`() {
        assertTrue(plainHttpAllowed(isHttps = false, reached = ip("100.101.102.103")))
    }

    @Test
    fun `plain http to a public address is refused`() {
        listOf("93.184.216.34", "1.1.1.1", "2606:4700:4700::1111")
            .forEach { assertFalse(it, plainHttpAllowed(isHttps = false, reached = ip(it))) }
    }

    @Test
    fun `plain http with no known address is refused`() {
        assertFalse(plainHttpAllowed(isHttps = false, reached = null))
    }

    /**
     * A proxy on the home network: what it was asked for, and its answer. A
     * request through one connects to the proxy, so the address reached is a
     * home one whatever the request is for (Szept 1049).
     */
    private fun <T> throughHomeProxy(answer: (String) -> String, use: (GoogleReaderApi) -> T): Pair<T, List<String>> {
        val asked = Collections.synchronizedList(mutableListOf<String>())
        ServerSocket(0, 5, ip("127.0.0.1")).use { server ->
            thread(isDaemon = true) {
                runCatching {
                    while (true) server.accept().use { socket ->
                        val lines = generateSequence(socket.getInputStream().bufferedReader()::readLine)
                            .takeWhile { it.isNotEmpty() }.toList()
                        asked += lines.first().split(" ")[1]
                        socket.getOutputStream().write(answer(asked.last()).toByteArray())
                    }
                }
            }
            val client = GoogleReaderApi.defaultClient.newBuilder()
                .proxy(Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", server.localPort)))
                .build()
            return use(GoogleReaderApi("http://nas.local", client)) to asked.toList()
        }
    }

    private fun answered(status: String, header: String = "", body: String = "") =
        "HTTP/1.1 $status\r\n${header}Content-Length: ${body.length}\r\nConnection: close\r\n\r\n$body"

    @Test
    fun `through a home proxy, a server at home is reached over plain http`() {
        val (list, asked) = throughHomeProxy({ answered("200 OK", body = """{"subscriptions":[]}""") }) {
            runBlocking { it.subscriptions("token") }
        }
        assertTrue(list.isEmpty())
        assertEquals(1, asked.size)
    }

    @Test
    fun `through a home proxy, a redirect to the internet over plain http is refused`() {
        val (result, asked) = throughHomeProxy({ url ->
            if ("nas.local" in url) answered("302 Found", "Location: http://rss.example.org/list\r\n")
            else answered("200 OK", body = """{"subscriptions":[]}""")
        }) { runCatching { runBlocking { it.subscriptions("token") } } }
        assertTrue("$result", result.exceptionOrNull()?.message.orEmpty().contains("CLEARTEXT"))
        assertTrue("$asked", asked.none { "example.org" in it })
    }

    @Test
    fun `behind a proxy the name decides, not the proxy's own address`() {
        fun allowed(host: String, proxy: Proxy.Type?) =
            plainHttpAllowed(isHttps = false, reached = ip("192.168.1.2"), proxy = proxy, host = host)
        listOf(Proxy.Type.HTTP, Proxy.Type.SOCKS, null).forEach {
            assertTrue(allowed("nas.local", it))
            assertTrue(allowed("192.168.1.50", it))
            assertFalse(allowed("rss.example.org", it))
        }
        assertTrue("without one, the address reached", allowed("rss.example.org", Proxy.Type.DIRECT))
    }

    private val main = File("src/main")

    @Test
    fun `cleartext is on in the config only because the app enforces it`() {
        val config = File(main, "res/xml/network_security_config.xml").readText()
        assertTrue(config.contains("cleartextTrafficPermitted=\"true\""))
        val greader = File(main, "java/com/saulhdev/feeder/manager/sync/greader/GoogleReaderApi.kt").readText()
        assertTrue("the sync client must carry the home-only guard", greader.contains(".plainHttpOnlyAtHome()"))
    }
}
