package com.saulhdev.feeder

import com.saulhdev.feeder.data.db.models.authorName
import com.saulhdev.feeder.utils.stripPageChrome
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the reader walk found in pages and bylines (Szept 1167). */
class PageAsidesTest {
    private val story = "<p>${"The story goes on and on for a good while. ".repeat(30)}</p>"

    private fun left(html: String) = Jsoup.parse(html, "https://example.org/a").also(::stripPageChrome).body()

    @Test
    fun `a player's words for old browsers go and its sound stays`() {
        val body = left("<main>$story<audio><source src=\"/a.mp3\"><p>Your browser does not support the audio element.</p></audio>" +
            "<video poster=\"/p.jpg\"><source src=\"/v.mp4\">Your browser can't play this.</video></main>")
        assertFalse("browser" in body.text())
        assertEquals(2, body.select("source").size)
    }

    @Test
    fun `closed menus and newsletter boxes go`() {
        val body = left("<main>$story<div class=\"summary__dropdown\"><p>In short, one.</p></div><section class=\"article-newsletter\"><p>Get our news.</p></section></main>")
        assertTrue("goes on and on" in body.text())
        assertFalse("In short" in body.text() || "Get our news" in body.text())
    }

    @Test
    fun `a heading about newsletters and an article in such a box stay`() {
        assertTrue("The boom" in left("<main>$story<h2 id=\"the-newsletter-boom\" class=\"newsletter\">The boom</h2></main>").text())
        assertTrue("goes on and on" in left("<main><div class=\"newsletter\">$story</div></main>").text())
    }

    @Test
    fun `an author's line holds names only`() {
        assertEquals("Jane Roe | Editor", authorName("Jane Roe &#124; Editor"))
        assertEquals("Jane Roe", authorName("jane@example.org (Jane Roe); Jane Roe"))
        assertEquals("Jane Roe, The Example Post", authorName("Jane Roe; (c) 2026; The Example Post"))
        assertEquals("Jane Roe, John Doe", authorName(" Jane Roe, John Doe "))
        assertEquals("staff@example.org", authorName("staff@example.org"))
    }
}
