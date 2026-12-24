package com.saulhdev.feeder

import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.manager.sync.greader.GoogleReaderState
import com.saulhdev.feeder.manager.sync.greader.ServerAnswered
import com.saulhdev.feeder.manager.sync.greader.signInRefused
import com.saulhdev.feeder.manager.sync.service.SyncOutcome
import com.saulhdev.feeder.manager.sync.service.toSyncResult
import com.saulhdev.feeder.manager.sync.service.withoutAccountSync
import com.saulhdev.feeder.utils.syncOutcome
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.ConnectException

/**
 * Szept 996: a server that refuses the sign-in signed the reader out without a
 * word, threw away what waited to be sent and left them without news; and so
 * did any failure with "401" somewhere in its text.
 */
class ServerSignInTest : WithServer() {

    private fun read(vararg ids: String) = GoogleReaderState.updateOutbox(context) { it.withRead(ids.toList(), true) }
    private val waiting get() = GoogleReaderState.outbox(context).read

    @Test
    fun `only the server's own 401 ends a sign-in`() {
        assertTrue(signInRefused(ServerAnswered(401, "reader/api/0/subscription/list")))
        assertTrue("inside another", signInRefused(IOException("x", ServerAnswered(401, "token"))))
        assertFalse(signInRefused(ServerAnswered(503, "feed/401")))
        assertFalse(signInRefused(ConnectException("Failed to connect to /192.0.2.1:14011")))
        assertFalse(signInRefused(null))
    }

    @Test
    fun `a server that cannot be reached is not a sign-out, whatever its address`() {
        siteFeed(1)
        sites { rss(1, "a") }
        // Nothing listens at a port with 401 in it.
        val account = account().apply { signIn("http://127.0.0.1:14011/api/greader.php", "reader", "token") }
        assertTrue(sync(account) is SyncOutcome.Failed)
        assertTrue(account.isSignedIn)
        assertFalse(account.needsSignIn.value)
        assertEquals("fetched here all the same", listOf("a"), strings("SELECT title FROM Article"))
    }

    @Test
    fun `a refused sign-in keeps the account, what waits to be sent and the news`() {
        siteFeed(1)
        sites { rss(1, "a", "b") }
        val server = server(1).apply { refuse = 401 }
        val account = signedIn(server)
        read("one")
        val outcome = sync(account)
        assertTrue("$outcome", outcome is SyncOutcome.SignedOut)
        assertTrue(syncOutcome(outcome.toSyncResult()).startsWith("partial (signed out by the server, feeds fetched here, 1 feed"))
        assertEquals(listOf("a", "b"), strings("SELECT title FROM Article ORDER BY title"))
        assertTrue(account.isSignedIn)
        assertTrue(account.needsSignIn.value)
        assertTrue("and after a restart", account().needsSignIn.value)
        assertEquals(setOf("one"), waiting)

        // The server takes it again: the next sync finds out by itself.
        server.refuse = 0
        assertTrue(sync(account) is SyncOutcome.Success)
        assertFalse(account.needsSignIn.value)
        assertFalse(account().needsSignIn.value)
    }

    @Test
    fun `signing in again to the same account sends what waited, another starts from nothing`() {
        siteFeed(1)
        sites { rss(1, "a") }
        val server = server(1).apply { items = listOf(ServerItem(1, "a", 10)); unread = setOf(10) }
        val account = signedIn(server)
        sync(account)
        server.refuse = 401
        val a = strings("SELECT uuid FROM Article WHERE title = 'a'").single()
        runBlocking { get<ArticleRepository>().markRead(a) }
        read(a)
        sync(account)
        assertEquals(setOf(a), waiting)

        server.refuse = 0
        account.signIn(server.address + "/", "reader", "new token")
        assertFalse(account.needsSignIn.value)
        assertEquals("still waiting for this server", setOf(a), waiting)
        assertTrue(account.lastSync > 0)
        sync(account)
        assertTrue("${server.sent}", server.sent.any { it.startsWith("reader/api/0/edit-tag") && "i=10" in it })
        assertEquals(emptySet<String>(), waiting)

        read(a)
        account.signIn(server.address, "somebody", "token")
        assertEquals(emptySet<String>(), waiting)
        assertEquals(0L, account.lastSync)
    }

    @Test
    fun `a sync stops asking the server once the reader has signed out`() {
        syncPrefs.articlesFromServer.setValue(true)
        siteFeed(1)
        sites { rss(1, "a") }
        val server = server(1)
        val account = signedIn(server)
        server.before = { if ("subscription/list" in it) account.signOut() }
        val outcome = sync(account)
        assertTrue("$outcome", outcome is SyncOutcome.Success)
        assertTrue("the last request was the one it left in: ${server.asked}", "subscription/list" in server.asked.last())
        assertEquals("the feed was fetched here", listOf("a"), strings("SELECT title FROM Article"))
        assertEquals("nothing written for an account that is gone", 0L, account.lastSync)
    }

    @Test
    fun `a sign-in waits for the sync of the account before it, but not for ever`() {
        siteFeed(1)
        sites { rss(1, "a") }
        val server = server(1)
        val account = signedIn(server)
        val order = java.util.concurrent.CopyOnWriteArrayList<String>()
        val inside = java.util.concurrent.CountDownLatch(1)
        server.before = { if ("subscription/list" in it) { inside.countDown(); Thread.sleep(600); order += "sync" } }
        val syncing = kotlin.concurrent.thread { sync(account) }
        inside.await()
        runBlocking { withoutAccountSync(waitMs = 100) { order += "too soon" } }
        account.signOut()
        runBlocking { withoutAccountSync { order += "signed in" } }
        syncing.join()
        assertEquals(listOf("too soon", "sync", "signed in"), order)
    }
}
