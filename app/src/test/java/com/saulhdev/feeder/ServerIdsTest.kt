package com.saulhdev.feeder

import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.manager.sync.service.SyncOutcome
import com.saulhdev.feeder.utils.sameFeedByTitle
import com.saulhdev.feeder.utils.sitesOfFeed
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Szept 997: articles kept the ids of the server before, so the next one's
 * list of unread marked them all read; two feeds that were both called "News"
 * became one; and an unread article the server had thrown away was marked read.
 */
class ServerIdsTest : WithServer() {

    private val day = 86_400_000L

    /** An article here that a server may know: [id] is what that server calls it. */
    private fun known(name: String, id: Long?, feed: Int = 1, daysAgo: Long = 1, readAt: Long = 0) {
        val link = "https://203.0.113.$feed/$name"
        article(name, title = name, feedId = feed.toLong(), at = System.currentTimeMillis() - daysAgo * day, link = link, readAt = readAt)
        if (id != null) sql("UPDATE Article SET remoteId = '$id' WHERE uuid = '$name'")
    }

    private val articles get() = strings("SELECT uuid || ' ' || COALESCE(remoteId, '-') || CASE WHEN readAt > 0 THEN ' read' ELSE '' END FROM Article ORDER BY uuid")

    private fun synced(account: com.saulhdev.feeder.data.content.SyncAccount) =
        sync(account).let { assertTrue("$it", it is SyncOutcome.Success) }

    // --- another account --------------------------------------------------

    @Test
    fun `signing in to another server forgets the ids of the one before`() {
        siteFeed(1)
        sites { Answer(404) }
        known("a", null, daysAgo = 4); known("b", null, daysAgo = 0)
        val first = server(1).apply { items = listOf(ServerItem(1, "a", 100, 4), ServerItem(1, "b", 101)); unread = setOf(100, 101) }
        val account = signedIn(first)
        synced(account)
        assertEquals(listOf("a 100", "b 101"), articles)

        account.signOut()
        val second = server(1).apply { items = listOf(ServerItem(1, "a", 700, 4), ServerItem(1, "b", 701)); unread = setOf(700, 701) }
        account.signIn(second.address, "reader", "token")
        synced(account)
        assertEquals("the new server's ids, and still unread", listOf("a 700", "b 701"), articles)

        runBlocking { get<ArticleRepository>().markRead("a") }
        com.saulhdev.feeder.manager.sync.greader.GoogleReaderState.updateOutbox(context) { it.withRead(listOf("a"), true) }
        synced(account)
        val sent = second.sent.filter { "edit-tag" in it }
        assertTrue("$sent", sent.any { "i=700" in it } && sent.none { "i=100" in it })
    }

    @Test
    fun `another reader of the same server is another account`() {
        siteFeed(1)
        sites { Answer(404) }
        known("a", null)
        val server = server(1).apply { items = listOf(ServerItem(1, "a", 100)); unread = setOf(100) }
        val account = signedIn(server)
        synced(account)
        server.items = listOf(ServerItem(1, "a", 500)); server.unread = setOf(500)
        account.signIn(server.address, "somebody", "token")
        synced(account)
        assertEquals(listOf("a 500"), articles)
    }

    @Test
    fun `signing out and in again to the same account keeps the ids`() {
        siteFeed(1)
        sites { Answer(404) }
        // Fetched here, only the last two days are matched by address.
        syncPrefs.articlesFromServer.setValue(false)
        known("old", 90, daysAgo = 6)
        val server = server(1).apply { items = listOf(ServerItem(1, "old", 90, 6), ServerItem(1, "a", 100)); unread = setOf(90, 100) }
        val account = signedIn(server).apply { lastSync = 1 }
        synced(account)
        assertTrue("an account from before this was noted keeps its ids: $articles", "old 90" in articles)
        account.signOut()
        account.signIn(server.address, "reader", "token")
        synced(account)
        assertTrue("$articles", "old 90" in articles)
    }

    // --- articles the server no longer has ----------------------------------

    @Test
    fun `read there is read here, thrown away there is not`() {
        siteFeed(1)
        sites { Answer(404) }
        known("read", 1); known("gone", 2); known("unread", 3)
        val server = server(1).apply { items = listOf(ServerItem(1, "read", 1, 1), ServerItem(1, "unread", 3, 1)); unread = setOf(3) }
        val account = signedIn(server).apply { lastSync = 1 }
        synced(account)
        assertEquals(listOf("gone 2", "read 1 read", "unread 3"), articles)

        // Asked once: with nothing else missing, the next sync leaves it.
        server.asked.clear()
        synced(account)
        assertEquals(emptyList<String>(), server.asked.filter { "stream/items/ids" in it && "s=user/-/state/com.google/read&" in java.net.URLDecoder.decode(it, "UTF-8") })
        assertEquals(listOf("gone 2", "read 1 read", "unread 3"), articles)
    }

    @Test
    fun `the last unread one read there is read here`() {
        siteFeed(1)
        sites { Answer(404) }
        known("a", 1)
        val server = server(1).apply { items = listOf(ServerItem(1, "a", 1, 1)) }
        synced(signedIn(server).apply { lastSync = 1 })
        assertEquals(listOf("a 1 read"), articles)
    }

    @Test
    fun `a server that can't list what is read is taken at its word as before`() {
        siteFeed(1)
        sites { Answer(404) }
        known("a", 1); known("b", 2)
        val server = server(1).apply { listsRead = false; items = listOf(ServerItem(1, "a", 1, 1), ServerItem(1, "b", 2, 1)); unread = setOf(2) }
        val account = signedIn(server).apply { lastSync = 1 }
        synced(account)
        assertEquals(listOf("a 1 read", "b 2"), articles)
        // Nothing unread at all may as well be an odd answer.
        server.unread = emptySet()
        synced(account)
        assertEquals(listOf("a 1 read", "b 2"), articles)
    }

    @Test
    fun `read here before the server had it goes up, and stays read`() {
        siteFeed(1)
        sites { Answer(404) }
        for (fromServer in listOf(true, false)) {
            syncPrefs.articlesFromServer.setValue(fromServer)
            sql("DELETE FROM Article")
            known("a", null, daysAgo = 0, readAt = 5)
            val server = server(1).apply { items = listOf(ServerItem(1, "a", 100)); unread = setOf(100) }
            synced(signedIn(server))
            assertEquals("from the server: $fromServer", listOf("a 100 read"), articles)
            assertTrue("${server.sent}", server.sent.any { "edit-tag" in it && "i=100" in it })
        }
    }

    // --- one title, two feeds ------------------------------------------------

    @Test
    fun `two sites that call their feed the same stay two feeds`() {
        feed(1, title = "News", url = "https://203.0.113.1/feed")
        sites { rss(1, "a") }
        val server = server().apply { feeds = listOf(ServerFeed(2, title = "News")) }
        synced(signedIn(server))
        assertEquals(listOf("https://203.0.113.1/feed", "https://203.0.113.2/feed"), strings("SELECT url FROM Feeds ORDER BY url"))
        assertTrue("sent up: ${server.sent}", server.sent.any { "subscription/quickadd" in it || "subscription/edit" in it })
    }

    @Test
    fun `one site's feed at another address is still one feed`() {
        feed(1, title = "News", url = "https://203.0.113.1/feed")
        sites { rss(1, "a") }
        val server = server().apply { feeds = listOf(ServerFeed(1, title = "News", url = "https://203.0.113.1/rss.xml")) }
        synced(signedIn(server))
        assertEquals(listOf("https://203.0.113.1/feed"), strings("SELECT url FROM Feeds"))
        assertFalse("nothing to send: ${server.sent}", server.sent.any { "subscription/quickadd" in it })
    }

    @Test
    fun `the site of a feed is its address and where its articles lead`() {
        assertEquals(setOf("example.org"), sitesOfFeed("https://feeds.example.org/rss", emptyList()))
        assertEquals("behind a feed service", setOf("example.org"),
            sitesOfFeed("https://feeds.feedburner.com/x", listOf("https://www.example.org/a", "https://example.org/b", "https://example.com/c")))
        assertEquals("a feed of links is of its own site alone", setOf("example.org"),
            sitesOfFeed("https://example.org/links", listOf("https://a.example.com/", "https://b.example.net/")))
        assertEquals(emptySet<String>(), sitesOfFeed("https://www.youtube.com/feeds/videos.xml?channel_id=x", listOf("https://www.youtube.com/watch?v=y")))
        assertEquals("not an address", emptySet<String>(), sitesOfFeed("nonsense", listOf("also nonsense")))
    }

    @Test
    fun `one title is one feed on one site, or when it says enough by itself`() {
        assertTrue(sameFeedByTitle("News", setOf("example.org"), setOf("example.org", "example.com")))
        assertFalse(sameFeedByTitle("The Harbour Gazette", setOf("example.org"), setOf("example.com")))
        assertTrue("a site that can't be told", sameFeedByTitle("The Harbour Gazette", emptySet(), setOf("example.com")))
        assertFalse(sameFeedByTitle("News", emptySet(), setOf("example.com")))
    }
}
