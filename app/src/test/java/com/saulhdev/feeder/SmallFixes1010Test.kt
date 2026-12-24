package com.saulhdev.feeder

import android.Manifest
import android.app.NotificationManager
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import com.saulhdev.feeder.data.db.models.Article
import com.saulhdev.feeder.data.db.models.Feed
import com.saulhdev.feeder.data.db.models.FeedItem
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.manager.sync.BreakingAlert
import com.saulhdev.feeder.manager.sync.cleanUpFeeds
import com.saulhdev.feeder.data.content.SyncAccount
import com.saulhdev.feeder.manager.sync.purgeSwitchedOff
import com.saulhdev.feeder.ui.pages.AccountPage
import com.saulhdev.feeder.ui.pages.ArticleListPage
import com.saulhdev.feeder.ui.pages.ArticlePage
import com.saulhdev.feeder.viewmodels.AccountViewModel
import com.saulhdev.feeder.viewmodels.BrokenFeedsViewModel
import com.saulhdev.feeder.viewmodels.InsecureFeedsViewModel
import com.saulhdev.feeder.viewmodels.Recovery
import com.saulhdev.feeder.viewmodels.Upgrade
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import java.net.URL
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.TimeZone
import kotlin.concurrent.thread
import kotlin.time.Instant

/** The small ones of the sweep of 24 December 2026 (Szept 1010). */
class SmallFixes1010Test : WithFeed() {
    private val account get() = get<SyncAccount>()

    @After
    fun leave() = account.signOut()

    @Test
    fun `a pull without a connection says what it waits for, and stops turning`() {
        connected(false)
        sixty()
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        pull()
        wait("the reason") { s(R.string.sync_waits_for_network) in texts() }
        compose.mainClock.advanceTimeBy(1_000)
        assertFalse(turns())
        connected(true)
        wait("the message to go") { s(R.string.sync_waits_for_network) !in texts() }
        pull()
        Thread.sleep(300)
        compose.mainClock.advanceTimeBy(2_000)
        assertTrue(turns())
        assertFalse(s(R.string.sync_waits_for_network) in texts())
    }

    @Test
    fun `Sync now without a connection says so instead of turning for hours`() {
        connected(false)
        account.signIn("https://example.org/api/greader.php", "reader", "token")
        val model = get<AccountViewModel>()
        show { AccountPage(model) }
        tap(s(R.string.account_sync_now))
        waitForText(s(R.string.sync_waits_for_network))
        assertFalse(turns())
        // It is still waiting for the reader who comes back to the page.
        model.refresh()
        Thread.sleep(200)
        compose.waitForIdle()
        assertTrue(s(R.string.sync_waits_for_network) in texts())
        connected(true)
        tap(s(R.string.account_sync_now))
        compose.waitUntil(5_000) { turns() }
        assertFalse(s(R.string.sync_waits_for_network) in texts())
    }

    /** They were worked out once for each card, and kept until the page was closed. */
    @Test
    fun `why an article is here counts what was done to it since`() {
        feed(1)
        article("a1", title = "Headline 1 ${words[1]}", at = now - 60_000, link = "https://example.org/a/1")
        sql("UPDATE Feeds SET lastSync = $now")
        // With none, there is only one reason.
        sql("UPDATE Article SET imageUrl = 'https://example.org/1.jpg'")
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        fun choose(id: Int) {
            compose.onAllNodesWithContentDescription(s(R.string.more_options)).onLast().performClick()
            compose.waitForIdle()
            tap(s(id))
        }
        choose(R.string.why_this_size)
        waitForText(s(R.string.why_explanation))
        assertFalse(s(R.string.why_pinned) in texts())
        tap(context.getString(android.R.string.ok))
        choose(R.string.pin_article)
        // The pin takes the card's swipe away. The card is made anew for that, and
        // a menu opened before then would close.
        wait("the pin to reach the card") { s(R.string.not_interested) !in texts() }
        choose(R.string.why_this_size)
        waitForText(s(R.string.why_explanation))
        assertTrue("${texts()}", s(R.string.why_pinned) in texts())
    }

    private fun tidyUp() = runBlocking {
        cleanUpFeeds(get(), listOf(1), context.filesDir)
        purgeSwitchedOff(get(), get(), context.filesDir)
    }

    private fun stored() = strings("SELECT uuid FROM Article ORDER BY uuid")

    /** It was gone from under the reader: "not found", in the middle of a sentence. */
    @Test
    fun `an article being read is not tidied away before it is closed`() {
        val longAgo = now - 60 * 24 * 60 * 60_000L
        feed(1)
        feed(2, enabled = 0)
        sql("UPDATE Feeds SET disabledAt = 1 WHERE id = 2")
        article("aged", title = "Aged out", at = longAgo)
        article("other", at = longAgo)
        article("off", title = "Switched off", feedId = 2, at = now)
        article("another", feedId = 2, at = now)
        show { ArticlePage("aged"); ArticlePage("off", viewModel = get()) }
        tidyUp()
        assertEquals(listOf("aged", "off"), stored())
        closePages()
        tidyUp()
        assertEquals(emptyList<String>(), stored())
        // Open in two places, and closed in one: still open.
        article("aged", at = longAgo)
        val articles = get<ArticleRepository>()
        articles.setOpen("aged", true)
        articles.setOpen("aged", true)
        articles.setOpen("aged", false)
        tidyUp()
        assertEquals(listOf("aged"), stored())
        articles.setOpen("aged", false)
        tidyUp()
        assertEquals(emptyList<String>(), stored())
    }

    private val newYork = ZoneId.of("America/New_York")

    /** A story three sources have, told an hour ago. */
    private fun story(name: String, at: Long) = listOf("BBC", "Reuters", "Guardian").mapIndexed { i, source ->
        FeedItem(
            article = Article(
                uuid = "$name$i",
                title = listOf("Hurricane $name makes landfall in Florida", "$name strikes Florida coast as thousands evacuate", "Florida braces as Hurricane $name arrives")[i],
                primarySortTime = Instant.fromEpochMilliseconds(at - 60 * 60_000),
            ),
            feed = Feed(id = i + 1L, title = source, tag = "News", url = URL("https://example.org/$i")),
        )
    }

    /** The day was London's: in New York the next three came at seven in the evening. */
    @Test
    fun `three alerts a day, by the reader's own day`() {
        shadowOf(context).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val before = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone(newYork))
        try {
            BreakingAlert.reset(context)
            fun check(day: Int, hour: Int, name: String?): Int {
                val at = ZonedDateTime.of(2026, 12, day, hour, 0, 0, 0, newYork).toInstant().toEpochMilli()
                BreakingAlert.check(context, true, name?.let { story(it, at) }.orEmpty(), at)
                return shadowOf(context.getSystemService(NotificationManager::class.java)).size()
            }
            assertEquals(0, check(24, 9, null))
            val sent = listOf("Alberta" to 10, "Bonnie" to 14, "Clarence" to 18, "Delphine" to 20, "Ernesto" to 23)
                .map { (name, hour) -> check(24, hour, name) }
            assertEquals(listOf(1, 2, 3, 3, 3), sent)
            assertEquals("the next morning", 4, check(25, 1, "Fernanda"))
        } finally {
            TimeZone.setDefault(before)
            BreakingAlert.reset(context)
        }
    }

    /** Many sources are looked at together, and two answers at once left one of them "Looking" for good. */
    @Test
    fun `answers that come at the same moment are all kept`() {
        fun all(model: Any, value: Any) {
            val set = model.javaClass.declaredMethods.single { it.name == "set" }.apply { isAccessible = true }
            List(8) { t -> thread { for (i in 0 until 2_000L) set.invoke(model, t * 10_000L + i, value) } }.forEach { it.join() }
        }
        val insecure = get<InsecureFeedsViewModel>()
        all(insecure, Upgrade.NoHttps)
        assertEquals(16_000, insecure.state.value.size)
        val broken = get<BrokenFeedsViewModel>()
        all(broken, Recovery.NothingFound)
        assertEquals(16_000, broken.recovery.value.size)
    }
}
