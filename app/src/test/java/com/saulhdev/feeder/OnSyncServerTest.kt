package com.saulhdev.feeder

import com.saulhdev.feeder.manager.sync.greader.onSyncServer
import com.saulhdev.feeder.utils.normalizeFeedUrl
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URL

/**
 * Szept 712: a feed that fails here may still work on the sync server, and
 * deleting it here unsubscribes it there. The pages that offer Delete warn
 * only for feeds the server holds.
 */
class OnSyncServerTest {

    private val scraped = URL("https://example.org/news/")
    private val onServer = setOf(normalizeFeedUrl(scraped))

    @Test
    fun `a feed the server holds is on the server`() {
        assertTrue(onSyncServer(scraped, signedIn = true, everOnServer = onServer))
    }

    @Test
    fun `the same feed written differently still counts`() {
        // http vs https, www. and a trailing slash are one subscription to the sync.
        val written = URL("http://www.example.org/news")
        assertTrue(onSyncServer(written, signedIn = true, everOnServer = onServer))
    }

    @Test
    fun `a feed only here is not on the server`() {
        val local = URL("https://example.org/other.xml")
        assertFalse(onSyncServer(local, signedIn = true, everOnServer = onServer))
    }

    @Test
    fun `signed out, nothing is on a server`() {
        // What was remembered from an account since removed must not warn.
        assertFalse(onSyncServer(scraped, signedIn = false, everOnServer = onServer))
    }
}
