package com.saulhdev.feeder

import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.data.content.PrefDelegate
import com.saulhdev.feeder.data.content.SyncAccount
import com.saulhdev.feeder.data.db.ID_ALL
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.data.repository.SourcesRepository
import com.saulhdev.feeder.manager.sync.greader.GoogleReaderState
import com.saulhdev.feeder.manager.sync.service.SyncOutcome
import com.saulhdev.feeder.manager.sync.syncFeeds
import com.saulhdev.feeder.utils.FeedHistory
import com.saulhdev.feeder.utils.getSyncDays
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Szept 998: a cleared source stayed empty but for its saved article, whether
 * the phone or the sync server fetches it; a source the server serves kept its
 * old articles once it went quiet, and never got a logo.
 */
class SourceRefillTest : WithServer() {

    private val sources get() = get<SourcesRepository>()
    private val here get() = strings("SELECT feedId || title FROM Article ORDER BY 1")
    private val days get() = getSyncDays(syncPrefs).toLong()

    private fun save(title: String) = runBlocking {
        get<ArticleRepository>().bookmarkArticle(strings("SELECT uuid FROM Article WHERE title = '$title'").single(), true)
    }

    private fun clear(vararg ids: Long) = runBlocking { sources.clearArticles(ids.toList()) }

    /** Answers "nothing new" to a request that has seen [tag] before. */
    private fun unlessSeen(asked: Asked, tag: String, answer: Answer) =
        if (asked.headers["if-none-match"] == "\"$tag\"") Answer(304, headers = mapOf("ETag" to "\"$tag\""))
        else Answer(answer.code, answer.body, answer.headers + mapOf("ETag" to "\"$tag\"", "Cache-Control" to "no-cache"))

    /** For the service and the sync alike: each has its own copy of the preferences here. */
    private fun <T> set(of: (FeedPreferences) -> PrefDelegate<T>, value: T) = listOf(prefs, syncPrefs).forEach {
        of(it).setValue(value)
        waitFor("the setting") { of(it).getValue() == value }
    }

    private fun syncDue() = runBlocking { syncFeeds(context, feedId = ID_ALL, minFeedAgeMinutes = 0) }

    // --- fetched by the phone -------------------------------------------------

    @Test
    fun `a cleared source fills again although its feed has nothing new`() {
        siteFeed(1); siteFeed(2)
        val feeds = mapOf(1L to rss(1, "a", "b", "c"), 2L to rss(2, "d", "e"))
        // One site says "nothing new", the other sends the same again.
        sites { if (it.source == 1L) unlessSeen(it, "v1", feeds.getValue(1)) else feeds.getValue(it.source) }
        syncDue()
        save("a"); save("d")
        clear(1, 2)
        assertEquals(listOf("1a", "2d"), here)
        syncDue()
        assertEquals(listOf("1a", "1b", "1c", "2d", "2e"), here)
        val again = syncDue()
        assertEquals("and is left alone after", 1 to 1, again.unchanged to again.identical)
    }

    @Test
    fun `a longer sync range brings in what the feed still holds`() {
        siteFeed(1)
        val feed = rss(1, "old", daysAgo = 10).let { old -> Answer(200, rss(1, "new").body.replace("</channel>", old.body.substringAfter("</description>").substringBefore("</channel>") + "</channel>"), old.headers) }
        sites { unlessSeen(it, "v1", feed) }
        syncDue()
        assertEquals(listOf("1new"), here)
        set({ it.syncRange }, "1m")
        syncDue()
        assertEquals(listOf("1new", "1old"), here)
    }

    /** Szept 1117: "nothing new" about an empty feed took it off Feeds that stopped working. */
    @Test
    fun `an empty feed stays counted while its site says nothing new, until it has articles`() {
        siteFeed(1); siteFeed(2)
        var feed = rss(1)
        var tag = "v1"
        // One site says "nothing new", the other sends the same again.
        sites { if (it.source == 1L) unlessSeen(it, tag, feed) else feed }
        fun failures() = strings("SELECT consecutiveFailures FROM Feeds ORDER BY id").map { it.toInt() }
        for (round in 1..3) {
            syncDue()
            assertEquals(listOf(round, round), failures())
        }
        assertTrue(listOf(1L, 2L).all { FeedHistory.cameBackEmpty(FeedHistory.read(context, it)) })
        feed = rss(1, "a"); tag = "v2"
        syncDue()
        assertEquals("with an article", listOf(0, 0), failures())
        syncDue()
        assertEquals("and nothing new since", listOf(0, 0), failures())
    }

    @Test
    fun `a download that was never stored is not taken for nothing new`() {
        siteFeed(1)
        var round = 1
        sites { if (round == 1) unlessSeen(it, "v1", rss(1, "a")) else unlessSeen(it, "v2", Answer(200, "<rss><channel><item>cut off", mapOf("Content-Type" to "application/rss+xml"))) }
        syncDue()
        round = 2
        assertEquals("twice an error, not once", listOf(0, 0), List(2) { syncDue().unchanged })
    }

    // --- fetched by the server --------------------------------------------------

    private fun fromServer(vararg feeds: Int) = server(*feeds).also { set({ it.articlesFromServer }, true) }
    private fun synced(account: SyncAccount) = sync(account).let { assertTrue("$it", it is SyncOutcome.Success) }

    @Test
    fun `a cleared source fills again from the server, and only that one is asked`() {
        siteFeed(1); siteFeed(2)
        sites { Answer(404) }
        val server = fromServer(1, 2).apply { items = listOf(ServerItem(1, "a", 1, 3), ServerItem(1, "b", 2, 3), ServerItem(2, "c", 3, 3)); unread = setOf(1, 2, 3) }
        val account = signedIn(server)
        synced(account)
        save("a")
        clear(1)
        assertEquals(listOf("1a", "2c"), here)
        server.asked.clear()
        synced(account)
        assertEquals(listOf("1a", "1b", "2c"), here)
        fun askedFor(feed: Int) = server.asked.count { "stream/contents/feed/$feed" in it }
        assertEquals("source 1 whole, source 2 not", 1 to 0, askedFor(1) to askedFor(2))
        synced(account)
        assertEquals("once", 1, askedFor(1))
    }

    /** Szept 1042. Those the server's filter had read (GitHub #33) stay hidden. */
    @Test
    fun `what was read here is not hidden when a cleared source fills again`() {
        siteFeed(1)
        sites { Answer(404) }
        set({ it.feedSeenAt }, 1L)
        val server = fromServer(1).apply {
            items = listOf(ServerItem(1, "readhere", 1, 1), ServerItem(1, "filtered", 2, 1), ServerItem(1, "unread", 3, 1)); unread = setOf(1, 3)
        }
        val account = signedIn(server)
        fun hidden() = strings("SELECT title FROM Article WHERE readAt != 0 AND readOnServerFirst = 1")
        fun read() = strings("SELECT title FROM Article WHERE readAt != 0 ORDER BY title")
        synced(account)
        assertEquals(listOf("filtered"), hidden())
        runBlocking { get<ArticleRepository>().markRead(strings("SELECT uuid FROM Article WHERE title = 'readhere'").single()) }
        // As the sync sends it.
        server.unread = setOf(3)
        // Twice: the second time from what came back.
        repeat(2) {
            clear(1)
            assertEquals(emptyList<String>(), here)
            synced(account)
            assertEquals(listOf("filtered", "readhere"), read())
            assertEquals(listOf("filtered"), hidden())
            assertEquals("asked once", emptySet<String>(), GoogleReaderState.readHere(context))
        }
    }

    @Test
    fun `a source switched on again catches up with what came in meanwhile`() {
        siteFeed(1)
        siteFeed(2)
        sites { Answer(404) }
        val server = fromServer(1, 2)
        val account = signedIn(server)
        synced(account)
        runBlocking { sources.setEnabled(listOf(1L), false) }
        synced(account)
        // Taken in by the server while it was off, and more than an hour before it is on again.
        server.items = listOf(ServerItem(1, "missed", 1, 1)); server.unread = setOf(1)
        runBlocking { sources.setEnabled(listOf(1L), true) }
        synced(account)
        assertEquals(listOf("1missed"), here)
    }

    @Test
    fun `a longer sync range or a word unblocked reads the server's list again`() {
        siteFeed(1)
        sites { Answer(404) }
        set({ it.syncRange }, "1w")
        set({ it.blockedWords }, setOf("rain"))
        val server = fromServer(1).apply { items = listOf(ServerItem(1, "sun", 1, 1), ServerItem(1, "rain", 2, 2), ServerItem(1, "old", 3, 10)); unread = setOf(1, 2, 3) }
        val account = signedIn(server)
        synced(account)
        assertEquals(listOf("1sun"), here)
        set({ it.syncRange }, "1m")
        synced(account)
        assertEquals(listOf("1old", "1sun"), here)
        set({ it.blockedWords }, emptySet())
        synced(account)
        assertEquals(listOf("1old", "1rain", "1sun"), here)
        val since = GoogleReaderState.serverReadSince(context)
        set({ it.syncRange }, "1w")
        synced(account)
        assertTrue("a shorter one doesn't", GoogleReaderState.serverReadSince(context) >= since)
    }

    @Test
    fun `old articles of a quiet source go`() {
        siteFeed(1); siteFeed(2)
        sites { Answer(404) }
        val at = System.currentTimeMillis() - (days + 5) * 86_400_000L
        article("old1", feedId = 1, at = at); article("old2", feedId = 2, at = at); article("kept", feedId = 2, at = at, saved = 1)
        val server = fromServer(1, 2).apply { items = listOf(ServerItem(1, "new", 10)); unread = setOf(10) }
        synced(signedIn(server))
        assertEquals(listOf("1new", "2Title kept"), here)
    }

    @Test
    fun `a saved article without a link stops neither the sync nor the full articles`() {
        siteFeed(1)
        sites { Answer(404) }
        article("bare", saved = 1, at = System.currentTimeMillis())
        article("linked", saved = 1, at = System.currentTimeMillis(), link = "https://203.0.113.1/linked")
        synced(signedIn(fromServer(1)))
        val articles = get<ArticleRepository>()
        runBlocking {
            assertEquals(listOf("linked"), articles.getFeedsItemsWithDefaultFullTextParse(allFeeds = true, since = 0).first().map { it.uuid })
            assertEquals(listOf("linked"), articles.savedArticleIdLinks().map { it.uuid })
            assertEquals(setOf("bare", "linked"), articles.savedIds().toSet())
        }
    }

    @Test
    fun `a source the server serves gets its site's logo, looked for once`() {
        siteFeed(1); siteFeed(2); siteFeed(3)
        sql("UPDATE Feeds SET feedImage = 'https://203.0.113.3/mark.png' WHERE id = 3")
        val web = sites {
            if (it.path == "/" && it.source == 1L) Answer(200, "<html><head><link rel=\"icon\" href=\"/logo.png\"></head></html>", mapOf("Content-Type" to "text/html"))
            else Answer(404)
        }
        val server = fromServer(1, 2, 3)
        val account = signedIn(server)
        synced(account)
        assertEquals(listOf("https://203.0.113.1/logo.png", "", "https://203.0.113.3/mark.png"), strings("SELECT feedImage FROM Feeds ORDER BY id").map { if (it == "https:") "" else it })
        assertEquals("source 2 has none, source 3 had one", setOf(1L, 2L), web.asked.filter { it.path != "/feed" }.map { it.source }.toSet())
        val asked = web.asked.size
        synced(account)
        assertEquals("not asked again", asked, web.asked.size)
    }
}
