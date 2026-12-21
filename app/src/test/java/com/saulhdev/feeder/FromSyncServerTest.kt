package com.saulhdev.feeder

import com.saulhdev.feeder.data.db.models.Feed
import com.saulhdev.feeder.manager.sync.greader.AccountTally
import com.saulhdev.feeder.manager.sync.greader.GoogleReaderApi
import com.saulhdev.feeder.manager.sync.greader.ServerFill
import com.saulhdev.feeder.manager.sync.greader.accountSummary
import com.saulhdev.feeder.manager.sync.greader.asItem
import com.saulhdev.feeder.manager.sync.greader.planServerFill
import com.saulhdev.feeder.manager.sync.greader.serverFeed
import com.saulhdev.feeder.manager.sync.greader.serverGuid
import com.saulhdev.feeder.manager.sync.greader.serverReadFrom
import com.saulhdev.feeder.manager.sync.greader.shareOut
import com.saulhdev.feeder.manager.sync.greader.newestFirst
import com.saulhdev.feeder.manager.sync.greader.lastTakenIn
import com.saulhdev.feeder.manager.sync.greader.ServerArticle
import com.saulhdev.feeder.manager.sync.greader.ServerOrigin
import com.saulhdev.feeder.manager.sync.greader.SERVER_READ_OVERLAP_MS
import com.saulhdev.feeder.utils.sloppyLinkToStrictURL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Feeds the phone can't fetch are read from the sync server instead (Szept
 * 716, GitHub #33, with #23 / Szept 545); the phone stays https-only.
 */
class FromSyncServerTest {

    /** Trimmed from a FreshRSS stream/contents reply, addresses replaced. */
    private val reply = """
        {"id":"user/-/state/com.google/reading-list","updated":1765800000,"items":[
          {"id":"tag:google.com,2005:reader/item/0006283a1b2c3d4e","crawlTimeMsec":"1765799000000",
           "timestampUsec":"1765799000000000","published":1765790000,"title":"An essay",
           "canonical":[{"href":"http://example.org/essay.html"}],
           "alternate":[{"href":"http://example.org/essay.html","type":"text/html"}],
           "categories":["user/-/state/com.google/reading-list"],
           "origin":{"streamId":"feed/12","htmlUrl":"http://example.org/","title":"Example"},
           "summary":{"content":"<p>Hello <img src=\"http://example.org/a.jpg\"></p>"},
           "author":"A. Writer"},
          {"id":"tag:google.com,2005:reader/item/0006283a1b2c3d4f","title":"No address","summary":{"content":"x"}}
        ]}
    """.trimIndent()

    private val page = GoogleReaderApi.serverArticlesAdapter.fromJson(reply)!!

    @Test
    fun `a server article becomes an item kept by its address`() {
        val item = page.items[0].asItem()!!
        assertEquals(serverGuid("http://example.org/essay.html"), item.id)
        assertEquals("http://example.org/essay.html", item.url)
        assertEquals("An essay", item.title)
        assertTrue(item.content_html!!.contains("Hello"))
        assertEquals("http://example.org/a.jpg", item.image)
        assertEquals("A. Writer", item.author?.name)
        assertEquals("2025-12-15T09:13:20Z", item.date_published)
    }

    @Test
    fun `an item without an address is left out`() {
        assertNull(page.items[1].asItem())
        assertEquals(1, serverFeed("Example", "https://example.org/feed", page.items).items!!.size)
    }

    private fun feed(id: Long, failures: Int, on: Boolean = true, since: Long = 0L) = Feed(
        id = id, title = "Feed $id", url = sloppyLinkToStrictURL("https://example.org/$id.xml"),
        isEnabled = on, consecutiveFailures = failures, failingSince = since,
    )

    @Test
    fun `only feeds failing here, switched on and carried by the server are read from it`() {
        val feeds = listOf(feed(1, 0), feed(2, 3, since = 200), feed(3, 1, on = false), feed(4, 2, since = 100), feed(5, 4))
        val streams = mapOf(
            "https://example.org/2.xml" to "feed/2", "https://example.org/3.xml" to "feed/3",
            "https://example.org/4.xml" to "feed/4", "https://example.org/1.xml" to "feed/1",
        )
        val asks = planServerFill(feeds) { streams[it] }
        // 5 isn't on the server; 3 is off; 1 works here. Longest failing first.
        assertEquals(listOf(4L, 2L), asks.map { it.feed.id })
        assertEquals("feed/4", asks[0].stream)
    }

    @Test
    fun `the history says it`() {
        val line = accountSummary(AccountTally(fromServer = ServerFill(feeds = 3, newArticles = 12, failed = 1)))
        assertTrue(line, line.contains("from the server 3 feeds the phone couldn't fetch, 12 new, 1 not answered"))
        assertTrue(!accountSummary(AccountTally(fromServer = ServerFill(0, 0))).contains("from the server"))
    }

    @Test
    fun `the phone takes a server copy over when it can fetch the feed again`() {
        val sync = File("src/main/java/com/saulhdev/feeder/manager/sync/RssLocalSync.kt").readText()
        assertTrue(sync.contains("?: item.url?.let { articleRepo.getArticleByGuid(serverGuid(it), syncedFeed.id) }"))
        // And the server's copy of an article the phone holds is not stored.
        assertTrue(sync.contains(".filter { it.url !in here }"))
    }

    @Test
    fun `the step runs before the matching and is bounded`() {
        val service = File("src/main/java/com/saulhdev/feeder/manager/sync/service/GoogleReaderService.kt").readText()
        assertTrue(service.indexOf("step(\"from server\")") in 1 until service.indexOf("step(\"matching new\")"))
        assertTrue(service.contains("if (System.currentTimeMillis() > stopAt) { stoppedEarly = true; break }"))
    }

    @Test
    fun `the note is in every language`() {
        val res = File("src/main/res")
        res.listFiles()!!.filter { it.name.startsWith("values") }.map { File(it, "strings.xml") }.filter { it.exists() && it.readText().contains("broken_on_server") }
            .forEach { assertTrue(it.path, it.readText().contains("name=\"broken_from_server\"")) }
    }

    // Articles from the server by default (owner, 15 December, Szept 837).

    @Test
    fun `the reading list starts an hour back, never before the sync range`() {
        val now = 100L * 24 * 60 * 60_000
        val week = now - 7L * 24 * 60 * 60_000
        assertEquals(week, serverReadFrom(0L, now, 7))
        assertEquals(now - 60_000 - SERVER_READ_OVERLAP_MS, serverReadFrom(now - 60_000, now, 7))
        assertEquals(week, serverReadFrom(week - 1, now, 7))
    }

    @Test
    fun `the reading list is shared out by feed, leaving out feeds not here or switched off`() {
        val on = feed(1, 0); val off = feed(2, 0, on = false)
        val items = listOf(
            ServerArticle(id = "a", origin = ServerOrigin("feed/1")),
            ServerArticle(id = "b", origin = ServerOrigin("feed/2")),
            ServerArticle(id = "c", origin = ServerOrigin("feed/9")),
            ServerArticle(id = "d", origin = ServerOrigin("feed/1")),
        )
        val shared = shareOut(items) { mapOf("feed/1" to on, "feed/2" to off)[it] }
        assertEquals(setOf(on), shared.keys)
        assertEquals(listOf("a", "d"), shared[on]!!.map { it.id })
    }

    @Test
    fun `newest first, so the cap keeps the newest, and the read goes on from the latest taken in`() {
        val items = listOf(
            ServerArticle(id = "old", published = 10, crawlTimeMsec = "20000"),
            ServerArticle(id = "new", published = 30, crawlTimeMsec = "40000"),
        )
        assertEquals(listOf("new", "old"), items.newestFirst().map { it.id })
        assertEquals(40_000L, items.lastTakenIn())
    }

    @Test
    fun `on by default, on the Account page, first in What's new`() {
        val prefs = File("src/main/java/com/saulhdev/feeder/data/content/FeedPreferences.kt").readText()
        val pref = prefs.substringAfter("var articlesFromServer = BooleanPref(").substringBefore(")")
        assertTrue(pref.contains("defaultValue = true"))
        val page = File("src/main/java/com/saulhdev/feeder/ui/pages/AccountPage.kt").readText()
        assertTrue(page.contains("SwitchPreference(pref = prefs.articlesFromServer)"))
        val card = File("src/main/java/com/saulhdev/feeder/ui/components/WhatsNewCard.kt").readText()
        assertTrue(card.substringAfter("val WHATS_NEW_NOTES = listOf(").substringBefore(")").trim().lines()
            .first { it.trim().startsWith("R.string") }.contains("whats_new_4"))
    }

    @Test
    fun `the server's feeds aren't fetched twice, and a server that fails still leaves the news`() {
        val service = File("src/main/java/com/saulhdev/feeder/manager/sync/service/GoogleReaderService.kt").readText()
        assertTrue(service.contains("skipFeeds = read?.served.orEmpty(),"))
        // Read failed: null, so every feed is fetched here.
        assertTrue(service.contains("if (pages == 0) return null"))
        // Failed before the feeds: fetched in the catch, except for a revoked token.
        assertTrue(service.contains("if (fetchedHere == null && t.message?.contains(\"401\") != true) {"))
    }

    @Test
    fun `the server's whole article is kept as the full text, a summary isn't`() {
        val sync = File("src/main/java/com/saulhdev/feeder/manager/sync/RssLocalSync.kt").readText()
        assertTrue(sync.contains("if (article.description.length >= SERVER_FULL_TEXT_MIN_CHARS) {"))
    }

    @Test
    fun `the history says where the articles came from`() {
        val line = accountSummary(AccountTally(fromServer = ServerFill(feeds = 40, newArticles = 212, whole = true)))
        assertTrue(line, line.contains("articles from the server: 40 feeds with new, 212 new"))
        assertTrue(accountSummary(AccountTally(fromServer = ServerFill(0, 0, whole = true))).contains("articles from the server: 0 feeds"))
    }

    @Test
    fun `the switch and the What's new line are in every language`() {
        File("src/main/res").listFiles()!!.filter { it.name.startsWith("values") }
            .map { File(it, "strings.xml") }.filter { it.exists() && it.readText().contains("whats_new_3") }
            .forEach { f ->
                val t = f.readText()
                listOf("whats_new_4", "pref_articles_from_server", "pref_articles_from_server_summary")
                    .forEach { assertTrue("${f.path} $it", t.contains("name=\"$it\"")) }
            }
    }
}
