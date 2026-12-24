package com.saulhdev.feeder

import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.data.repository.SourcesRepository
import com.saulhdev.feeder.manager.sync.writeServerArticles
import com.saulhdev.feeder.utils.normalizeFeedUrl
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What the reader changes while a sync runs stays changed (Szept 995).
 *
 * A sync reads each source and article before it fetches and writes when it
 * has parsed; here the change is made while the site is answering.
 */
class ChangesDuringSyncTest : WithSites() {
    private val sources: SourcesRepository get() = get()
    private val articles: ArticleRepository get() = get()

    @Test
    fun `a source switched off, renamed, moved or removed meanwhile stays so`() {
        siteFeed(1); siteFeed(2); siteFeed(3); siteFeed(4)
        article("kept", feedId = 3, saved = 1, at = System.currentTimeMillis())
        sites { r ->
            when (r.source) {
                1L -> runBlocking { sources.setEnabled(listOf(1L), false) }
                2L -> runBlocking {
                    sources.updateSource(sources.loadFeedById(2)!!.copy(tag = "Tech", title = "My name", showInAll = false))
                }
                3L, 4L -> runBlocking { sources.deleteSources(listOf(r.source)) }
            }
            rss(r.source, "a", "b")
        }
        val result = syncAll()
        assertEquals("$result", 0, result.failed)
        assertEquals(
            listOf("1|0||Source 1|1|0", "2|1|Tech|My name|0|0", "3|0||Source 3|1|1"),
            strings("SELECT id || '|' || isEnabled || '|' || tag || '|' || title || '|' || showInAll || '|' || (removedAt > 0) FROM Feeds ORDER BY id"),
        )
        // And nothing new is stored for a source that is no longer there.
        assertEquals(listOf("1", "1", "2", "2", "3"), strings("SELECT feedId FROM Article ORDER BY feedId"))
    }

    @Test
    fun `an article saved, pinned, read or put away meanwhile stays so`() {
        siteFeed(1)
        var second = false
        sites { r ->
            if (second) runBlocking {
                val id = strings("SELECT uuid FROM Article WHERE title = 'a'").single()
                articles.bookmarkArticle(id, true)
                articles.setPinned(id, true)
                articles.markOpened(id)
                db.feedArticleDao().setReadingMinutes(id, 7)
                sql("UPDATE Article SET hiddenAt = 5, remoteId = 'server' WHERE uuid = '$id'")
            }
            rss(r.source, "a", "b", text = if (second) "Corrected" else "Text")
        }
        syncAll()
        second = true
        val result = syncAll()
        assertEquals("$result", 0, result.failed)
        assertEquals(
            listOf("a|Corrected a|1|1|1|1|7|5|server", "b|Corrected b|0|0|0|0|0|0|-"),
            strings(
                "SELECT title || '|' || plainSnippet || '|' || bookmarked || '|' || pinned || '|' || (readAt > 0) || '|' || (openedAt > 0)" +
                        " || '|' || readingMinutes || '|' || hiddenAt || '|' || COALESCE(remoteId, '-') FROM Article ORDER BY title"
            ),
        )
    }

    @Test
    fun `the server's copy of an article leaves the reader's part alone too`() = runBlocking {
        siteFeed(1)
        article("x")
        val before = articles.getArticleByGuid("x", 1)!!
        articles.bookmarkArticle("x", true)
        articles.markRead("x")
        writeServerArticles(articles, listOf(before.copy(title = "Corrected") to "text"), context.filesDir)
        assertEquals(listOf("Corrected|1|1"), strings("SELECT title || '|' || bookmarked || '|' || (readAt > 0) FROM Article"))
    }

    @Test
    fun `an article of a source that has gone is not written`() = runBlocking {
        siteFeed(1); siteFeed(2)
        article("x", feedId = 1); article("y", feedId = 2)
        val x = articles.getArticleByGuid("x", 1)!!
        val y = articles.getArticleByGuid("y", 2)!!
        sources.deleteSources(listOf(2L))
        // One write for all the feeds of a server read: the one that has gone
        // used to take the others with it.
        writeServerArticles(
            articles,
            listOf(x.copy(title = "New x") to "", y.copy(uuid = "", guid = "z") to "", x.copy(uuid = "", guid = "w") to ""),
            context.filesDir,
        )
        assertEquals(listOf("w|1", "x|1"), strings("SELECT guid || '|' || feedId FROM Article ORDER BY guid"))
    }

    @Test
    fun `the reader's edit leaves the sync's part alone`() = runBlocking {
        siteFeed(1)
        val open = sources.loadFeedById(1)!!
        sql("UPDATE Feeds SET lastSync = 77, currentlySyncing = 1, feedImage = 'https://example.org/logo.png', consecutiveFailures = 2, failingSince = 9 WHERE id = 1")
        assertTrue(sources.updateSource(open.copy(title = "Mine")))
        sources.editTags(listOf(1L), add = setOf("News"))
        sources.setFullTextByDefault(listOf(1L), true)
        assertEquals(
            listOf("Mine|News|1|77|1|https://example.org/logo.png|2|9"),
            strings(
                "SELECT title || '|' || tag || '|' || fullTextByDefault || '|' || lastSync || '|' || currentlySyncing || '|' || feedImage" +
                        " || '|' || consecutiveFailures || '|' || failingSince FROM Feeds"
            ),
        )
    }

    @Test
    fun `an account's folder doesn't replace a category changed since it was read`() = runBlocking {
        siteFeed(1, tag = "News")
        assertTrue(sources.setCategories(1, listOf("World"), was = "News"))
        sources.editTags(listOf(1L), replaceWith = setOf("Mine"))
        assertFalse(sources.setCategories(1, listOf("World"), was = "News"))
        assertEquals(listOf("Mine"), strings("SELECT tag FROM Feeds"))
    }

    @Test
    fun `an address still written as http is kept as https once it has answered there`() {
        siteFeed(1, scheme = "http")
        val web = sites { rss(it.source, "a") }
        syncAll()
        assertTrue(web.asked.all { it.secure })
        assertEquals(listOf("https://203.0.113.1/feed"), strings("SELECT url FROM Feeds"))
    }

    /** Up to 1.0.8 an address with http's own port was kept as https on that port, where nothing answers. */
    @Test
    fun `a source kept on http's own port is asked where https answers, and kept so`() {
        feed(1, url = "https://203.0.113.1:80/feed")
        feed(2, url = "https://203.0.113.2:8080/feed")
        val web = sites { if (it.headers["host"]!!.endsWith(":80")) Answer(400) else rss(it.source, "a${it.source}") }
        syncAll()
        assertEquals(setOf("203.0.113.1", "203.0.113.2:8080"), web.asked.map { it.headers["host"] }.toSet())
        assertEquals(
            listOf("https://203.0.113.1/feed", "https://203.0.113.2:8080/feed"),
            strings("SELECT url FROM Feeds ORDER BY id"),
        )
        assertEquals(listOf("a1", "a2"), strings("SELECT title FROM Article ORDER BY feedId"))
        // And the same address added again is the one that is there.
        assertEquals(normalizeFeedUrl("https://example.org/feed"), normalizeFeedUrl("https://example.org:80/feed"))
    }
}
