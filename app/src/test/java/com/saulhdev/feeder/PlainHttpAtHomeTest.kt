package com.saulhdev.feeder

import com.saulhdev.feeder.manager.bookmarks.plainHttpAllowed
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.net.InetAddress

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

    private val main = File("src/main")

    @Test
    fun `cleartext is on in the config only because the app enforces it`() {
        val config = File(main, "res/xml/network_security_config.xml").readText()
        assertTrue(config.contains("cleartextTrafficPermitted=\"true\""))
        val greader = File(main, "java/com/saulhdev/feeder/manager/sync/greader/GoogleReaderApi.kt").readText()
        assertTrue("the sync client must carry the home-only guard", greader.contains(".plainHttpOnlyAtHome()"))
    }
}
