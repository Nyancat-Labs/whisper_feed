package com.saulhdev.feeder

import com.saulhdev.feeder.utils.dropDateLines
import com.saulhdev.feeder.utils.dropPreferredSourceLinks
import com.saulhdev.feeder.utils.isFullDate
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The page's own date, beside the reader's, and its request to be preferred (Szept 1167). */
class DateLineTest {
    private val long = "A paragraph that goes on for long enough to be one of the story's own, with all that it takes to be read as such."

    private fun left(html: String) = Jsoup.parse(html).body().also(::dropDateLines).text()

    @Test
    fun `what is a date and nothing else`() {
        for (date in listOf("Published Dec 30, 2026, 8:00 PM EST", "Updated / Thursday, 31 Dec 2026 00:49", "30 December 2026 12 min read",
            "By 30 Dec 2026, 17:24 · 2 min read", "Last Updated On: Dec 30, 2026 7:20 am CET", "Published - December 28, 2026 08:03 am IST"))
            assertTrue(date, isFullDate(date))
        for (other in listOf("Saturday, Dec. 12", "Published August 2026. Updated annually.", "In May 2026 it rained", "2026", "Dec 29, 2026 | Law, Politics"))
            assertFalse(other, isFullDate(other))
    }

    @Test
    fun `it goes above the text, past a standfirst, and at the end`() {
        assertEquals("$long $long $long", left("<p>$long</p><p><time><span>Published</span> Dec 30, 2026, 8:00 PM EST</time></p><p>$long</p><p>$long</p><p><span>31 Dec 2026</span></p>"))
    }

    @Test
    fun `one in the text stays`() {
        val live = "<p>$long</p><p>$long</p><p>30 Dec 2026, 10:15</p><p>$long</p>"
        assertTrue("10:15" in left(live))
        val within = "<p>It was on <span>30 December 2026</span> that all of this came to pass, and nobody who was there has forgotten it since.</p>"
        assertTrue("30 December" in left(within))
        assertTrue("May 2026" in left("<h2>1 May 2026</h2><ul><li>2 May 2026</li></ul><p>$long</p>"))
    }

    @Test
    fun `the request to be preferred goes, news about it stays`() {
        fun read(html: String) = Jsoup.parse(html).body().also { dropPreferredSourceLinks(it, "https://www.example.org/a") }.text()
        val link = "<a href=\"https://google.com/preferences/source?q=example.org\">"
        assertEquals("One.", read("<span>${link}Follow us</a></span><p>One.</p><p>Like it? Make sure to set us as ${link}a preferred source</a>.</p>"))
        assertEquals("Try it with another site.", read("<p>Try it with <a href=\"https://www.google.com/preferences/source?q=other.example\">another site</a>.</p>"))
    }
}
