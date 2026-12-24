package com.saulhdev.feeder

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import com.saulhdev.feeder.data.content.SyncAccount
import com.saulhdev.feeder.data.db.models.Article
import com.saulhdev.feeder.data.db.models.Feed
import com.saulhdev.feeder.data.db.models.FeedItem
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.ui.components.SeekBarPreference
import com.saulhdev.feeder.ui.overlay.FeedArticleItem
import com.saulhdev.feeder.ui.overlay.FeedEmphasis
import com.saulhdev.feeder.ui.pages.AccountPage
import com.saulhdev.feeder.ui.pages.ArticleListPage
import com.saulhdev.feeder.ui.pages.BackupPage
import com.saulhdev.feeder.utils.LAYOUT_CARDS
import com.saulhdev.feeder.utils.LAYOUT_LIST
import com.saulhdev.feeder.utils.LAYOUT_LIST_PICTURES
import com.saulhdev.feeder.utils.LAYOUT_MAGAZINE
import com.saulhdev.feeder.utils.LAYOUT_MOSAIC
import com.saulhdev.feeder.viewmodels.AccountViewModel
import com.saulhdev.feeder.viewmodels.LearnedSource
import com.saulhdev.feeder.viewmodels.LearnedViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URL
import kotlin.time.Instant

/** What was left over from the sweep of 24 December 2026 (Szept 1023). */
class SmallFixes1023Test : WithFeed() {
    @After
    fun leave() = get<SyncAccount>().signOut()

    private fun learned(): Map<Long, LearnedSource> =
        runBlocking { get<LearnedViewModel>().sources.first { it.isNotEmpty() } }.associateBy { it.id }

    /** A source was faded as passed over for articles read on another device, or marked read all at once. */
    @Test
    fun `only what reached this screen counts as seen`() {
        for (f in 1..4L) feed(f)
        for (n in 1..160) article("a$n", feedId = 1L + (n - 1) / 40, at = now - n * 60_000L)
        prefs.dimSkipped.setValue(true)
        runBlocking {
            // The first is read on another device, the second marked read here,
            // the third scrolled past, and of the fourth one is opened.
            get<ArticleRepository>().applyServerRead(read = (1..40).map { "a$it" }, unread = emptyList(), seenAt = 0)
            sql("UPDATE Article SET readAt = $now, dwellMs = 200 WHERE feedId = 3")
            sql("UPDATE Article SET readAt = $now, openedAt = $now WHERE uuid = 'a121'")
            get<ArticleRepository>().markAllRead()
        }
        val sources = learned()
        assertEquals(listOf(0, 0, 40, 1), (1..4L).map { sources.getValue(it).seen })
        assertEquals(listOf(0, 0, 0, 1), (1..4L).map { sources.getValue(it).opened })
        assertEquals(listOf(false, false, true, false), (1..4L).map { sources.getValue(it).faded })
    }

    /** The small card and both lists kept quiet about it: an article was first for no reason to be seen. */
    @Test
    fun `a pinned article says so in every shape it has`() {
        fun item(id: String, pinned: Boolean) = FeedItem(
            article = Article(
                uuid = id, title = "Headline $id", description = "A summary.", pinned = pinned,
                primarySortTime = Instant.fromEpochMilliseconds(now - 90 * 60_000),
            ),
            feed = Feed(id = 1, title = "Source 1", url = URL("https://example.org/feed")),
        )
        val shapes = listOf(LAYOUT_CARDS, LAYOUT_MAGAZINE, LAYOUT_MOSAIC, LAYOUT_LIST, LAYOUT_LIST_PICTURES)
            .flatMap { layout -> FeedEmphasis.entries.map { layout to it } }
        show {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                shapes.forEachIndexed { n, (layout, size) ->
                    FeedArticleItem(
                        item = item("$n", pinned = true), index = 5, onClick = {}, onBookmark = {}, onShare = {},
                        layout = layout, emphasis = size,
                    )
                }
                FeedArticleItem(
                    item = item("not", pinned = false), index = 5, onClick = {}, onBookmark = {}, onShare = {},
                    layout = LAYOUT_LIST,
                )
            }
        }
        val said = texts().filter { it == s(R.string.pinned_label) || it.startsWith("Headline ") }
        assertEquals(shapes.indices.flatMap { listOf(s(R.string.pinned_label), "Headline $it") } + "Headline not", said)
    }

    /** A settings restore on this very page left them as they were, until it was opened again. */
    @Test
    fun `a switch and a slider show what a restore put there`() {
        prefs.platformBackupCloud.setValue(false)
        show {
            Column {
                SeekBarPreference(pref = prefs.overlayTransparency)
                BackupPage()
            }
        }
        scrollTo(16)
        fun on() = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState))
            .fetchSemanticsNodes().single { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == s(R.string.pref_platform_cloud) } == true
            }.config[SemanticsProperties.ToggleableState] == ToggleableState.On
        assertFalse(on())
        prefs.platformBackupCloud.setValue(true)
        wait("the switch to turn on") { on() }
        tap(s(R.string.pref_platform_cloud))
        assertFalse(on())
        waitFor("the choice to be kept") { !prefs.platformBackupCloud.getValue() }
        assertFalse(on())

        prefs.overlayTransparency.setValue(0.4f)
        wait("the slider to move") { "40%" in texts() }
    }

    /** Wi-Fi that leads nowhere counts as a connection to Android, but not one it starts a sync on. */
    @Test
    fun `on Wi-Fi without internet the feed says what a sync waits for`() {
        connected(true, online = false)
        sixty()
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        pull()
        wait("the reason") { s(R.string.sync_waits_for_network) in texts() }
        compose.mainClock.advanceTimeBy(1_000)
        assertFalse(turns())
    }

    @Test
    fun `on Wi-Fi without internet Sync now says so too`() {
        connected(true, online = false)
        get<SyncAccount>().signIn("https://example.org/api/greader.php", "reader", "token")
        show { AccountPage(get<AccountViewModel>()) }
        tap(s(R.string.account_sync_now))
        waitForText(s(R.string.sync_waits_for_network))
        assertFalse(turns())
        connected(true)
        tap(s(R.string.account_sync_now))
        compose.waitUntil(5_000) { turns() }
        assertTrue(s(R.string.sync_waits_for_network) !in texts())
    }
}
