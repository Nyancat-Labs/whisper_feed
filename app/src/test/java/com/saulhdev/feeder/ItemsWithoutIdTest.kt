package com.saulhdev.feeder

import com.saulhdev.feeder.data.db.MIGRATION_34_35
import com.saulhdev.feeder.data.entity.Item
import com.saulhdev.feeder.data.entity.guid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * Feeds whose items carry no id, or no link either. RSS allows both, and only
 * the last article of such a feed was ever there (Szept 1001).
 */
class ItemsWithoutIdTest : WithSites() {
    private var items = 1..3
    private val dates = (0L..5L).map(::date)

    /** Notices with nothing but a headline, a text and a date; [more] adds elements. */
    private fun notices(more: (Int) -> String = { "" }) = sites {
        Answer(
            200,
            """<?xml version="1.0"?><rss version="2.0"><channel><title>Town</title><description>d</description>""" +
                items.joinToString("") { "<item><title>Notice $it</title>${more(it)}<description>Text $it</description><pubDate>${dates[it]}</pubDate></item>" } +
                "</channel></rss>",
            mapOf("Content-Type" to "application/rss+xml"),
        )
    }

    private fun titles() = strings("SELECT title FROM Article ORDER BY title")

    @Test
    fun `without id and link each article is kept, and the next sync adds the new one`() {
        siteFeed(1)
        notices()
        syncAll()
        assertEquals(listOf("Notice 1", "Notice 2", "Notice 3"), titles())
        val before = strings("SELECT uuid FROM Article WHERE title = 'Notice 2'")
        items = 2..4
        syncAll()
        assertEquals(listOf("Notice 1", "Notice 2", "Notice 3", "Notice 4"), titles())
        assertEquals(before, strings("SELECT uuid FROM Article WHERE title = 'Notice 2'"))
    }

    @Test
    fun `an empty guid is no id`() {
        siteFeed(1)
        notices { "<guid></guid><link>https://203.0.113.1/$it</link>" }
        syncAll()
        items = 2..4
        syncAll()
        assertEquals(listOf("Notice 1", "Notice 2", "Notice 3", "Notice 4"), titles())
    }

    @Test
    fun `those stored under the old shared id are known after the upgrade, not added again`() {
        siteFeed(1)
        notices()
        syncAll()
        val before = strings("SELECT uuid || title FROM Article ORDER BY title")
        sql("UPDATE Article SET guid = 'null'")
        MIGRATION_34_35.migrate(db.openHelper.writableDatabase)
        items = 1..4
        syncAll()
        assertEquals(before, strings("SELECT uuid || title FROM Article ORDER BY title").take(3))
        assertEquals(listOf("Notice 1", "Notice 2", "Notice 3", "Notice 4"), titles())
    }

    @Test
    fun `the id is the same however the feed writes the date`() {
        fun at(date: String?) = Item(id = null, title = "Notice", content_text = "Text", date_published = date).guid()
        assertEquals(at("2026-12-24T12:00:00Z"), at("2026-12-24T13:00:00.000+01:00"))
        assertNotEquals(at("2026-12-24T12:00:00Z"), at("2026-12-25T12:00:00Z"))
        // Without a date, by the text.
        assertEquals(at(null), at("not a date"))
        assertNotEquals(at(null), Item(id = null, title = "Notice", content_text = "Another").guid())
        assertEquals("https://example.org/1", Item(id = " ", url = "https://example.org/1").guid())
        assertEquals("one", Item(id = "one", url = "https://example.org/1").guid())
    }
}
