package com.saulhdev.feeder

import com.saulhdev.feeder.ui.pages.readerSubtitle
import com.saulhdev.feeder.ui.pages.siteOf
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The line under the reader's headline names the link's site only when it is
 * not the source's own (Szept 856): the byline already names the source.
 */
class ReaderSubtitleTest {

    @Test
    fun `a link on the source's own site shows no address`() {
        assertEquals("", readerSubtitle("https://www.lemonde.fr/societe/article/x.html", "https://www.lemonde.fr/rss/une.xml"))
        assertEquals("", readerSubtitle("https://www.example.org/a", "https://example.org/feed"))
    }

    @Test
    fun `another subdomain of the same site is the same site`() {
        assertEquals("", readerSubtitle("https://www.example.co.uk/story", "https://feeds.example.co.uk/rss"))
    }

    @Test
    fun `an aggregator's link to another site shows that site`() {
        assertEquals("github.com", readerSubtitle("https://github.com/x/y", "https://news.ycombinator.com/rss"))
        assertEquals("www.bbc.co.uk", readerSubtitle("https://www.bbc.co.uk/news/1", "https://feeds.bbci.co.uk/news/rss.xml"))
    }

    @Test
    fun `no link, or no source address, falls back sensibly`() {
        assertEquals("", readerSubtitle("", "https://example.org/feed"))
        assertEquals("", readerSubtitle(null, null))
        assertEquals("example.org", readerSubtitle("https://example.org/a", null))
    }

    @Test
    fun `sites are the last two labels, three under a country's second level`() {
        assertEquals("lemonde.fr", siteOf("www.lemonde.fr"))
        assertEquals("bbc.co.uk", siteOf("www.bbc.co.uk"))
        assertEquals("abc.net.au", siteOf("www.abc.net.au"))
        assertEquals("example.org", siteOf("example.org"))
    }
}
