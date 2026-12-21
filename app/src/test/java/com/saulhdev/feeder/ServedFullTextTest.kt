package com.saulhdev.feeder

import com.saulhdev.feeder.data.db.models.Feed
import com.saulhdev.feeder.manager.sync.servedNeedFullText
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URL

/**
 * Szept 910: with articles from the sync server on (837), a background sync
 * that fetched no feed itself never asked for full text, so the server's
 * articles weren't downloaded for offline reading.
 */
class ServedFullTextTest {
    private fun feed(id: Long, byDefault: Boolean = false, off: Boolean = false) = Feed(
        id = id, title = "Feed $id", url = URL("https://news.example.org/$id.xml"),
        fullTextByDefault = byDefault, fullTextOff = off,
    )

    private val feeds = listOf(feed(1, byDefault = true), feed(2), feed(3, off = true))

    @Test
    fun `a served feed with full text on asks for it`() {
        assertTrue(servedNeedFullText(feeds, setOf(1L), fullTextForAll = false))
    }

    @Test
    fun `full text for every feed covers a served feed without its own switch`() {
        assertTrue(servedNeedFullText(feeds, setOf(2L), fullTextForAll = true))
    }

    @Test
    fun `served feeds without full text, or switched off, don't ask`() {
        assertFalse(servedNeedFullText(feeds, setOf(2L), fullTextForAll = false))
        assertFalse(servedNeedFullText(feeds, setOf(3L), fullTextForAll = true))
    }

    @Test
    fun `nothing served, or a feed not served, doesn't ask`() {
        assertFalse(servedNeedFullText(feeds, emptySet(), fullTextForAll = true))
        assertFalse(servedNeedFullText(feeds, setOf(9L), fullTextForAll = true))
    }
}
