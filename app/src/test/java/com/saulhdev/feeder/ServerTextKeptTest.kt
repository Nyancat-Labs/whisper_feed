package com.saulhdev.feeder

import com.saulhdev.feeder.manager.models.isThinExtraction
import com.saulhdev.feeder.manager.sync.greader.SERVER_FULL_TEXT_MIN_CHARS
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * GitHub #23, Szept 843: with an account, an article's own text is the
 * server's (storeServerArticles). Text under SERVER_FULL_TEXT_MIN_CHARS is
 * taken for a summary, so "Fetch full articles" may still fetch the page,
 * but Whisper's extraction replaces the server's text only when it is
 * longer. When the fetch fails, the reader shows the server's text.
 */
class ServerTextKeptTest {

    @Test
    fun `a short article FreshRSS scraped in full is kept over a shorter extraction`() {
        val server = 1_200
        assertTrue(server < SERVER_FULL_TEXT_MIN_CHARS)
        assertTrue(isThinExtraction(extractedChars = 900, feedChars = server))
    }

    @Test
    fun `a summary from a rate-limited server gives way to a longer extraction`() {
        assertFalse(isThinExtraction(extractedChars = 4_000, feedChars = 300))
    }
}
