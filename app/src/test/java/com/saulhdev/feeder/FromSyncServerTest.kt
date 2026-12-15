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
}
