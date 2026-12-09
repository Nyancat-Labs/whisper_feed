package com.saulhdev.feeder

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.saulhdev.feeder.data.db.NeoFeedDb
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.data.repository.FEED_WINDOW
import com.saulhdev.feeder.viewmodels.FeedScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Muting sources narrows the query, not the 500 newest rows of everything
 * (ADB run 9 December 2026: 13 sources left unmuted showed only about three
 * hours of articles).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class MutedSourcesWindowTest {

    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Application>(),
        NeoFeedDb::class.java,
    ).allowMainThreadQueries().build()
    private val articles = ArticleRepository(db)

    @After
    fun close() = db.close()

    private fun sql(s: String) = db.openHelper.writableDatabase.execSQL(s)

    private fun feed(id: Long, tag: String = "", showInAll: Boolean = true) = sql(
        "INSERT INTO Feeds (id, title, description, url, feedImage, lastSync, alternateId, fullTextByDefault, tag, currentlySyncing, isEnabled, showInAll) " +
            "VALUES ($id, 'F$id', '', 'https://example.org/$id', '', 0, 0, 0, '$tag', 0, 1, ${if (showInAll) 1 else 0})"
    )

    private var n = 0
    private fun article(feedId: Long, time: Long) {
        val uuid = "a${n++}"
        sql(
            "INSERT INTO Article (uuid, guid, title, plainTitle, plainSnippet, description, feedId, firstSyncedTime, primarySortTime, categories, pinned, bookmarked, readAt, pubDateV2) " +
                "VALUES ('$uuid', '$uuid', '', '', '', '', $feedId, $time, $time, '[]', 0, 0, 0, $time)"
        )
    }

    /** A busy source with 600 recent articles, a quiet one with 10 older ones. */
    private fun busyAndQuiet() {
        feed(1, tag = "News"); feed(2, tag = "Tech")
        repeat(600) { article(1, time = 2_000_000L + it) }
        repeat(10) { article(2, time = 1_000_000L + it) }
    }

    private fun scope(muted: Set<String> = emptySet(), mutedTags: Set<String> = emptySet(), focused: String? = null) =
        FeedScope(chips = emptySet(), searching = false, all = focused == null, focused = focused, muted = muted, mutedTags = mutedTags)

    private fun load(scope: FeedScope) = runBlocking {
        articles.getFeedItemsFromSources(FEED_WINDOW) { scope.admits(it) }.first()
    }

    @Test
    fun `with the busy source muted, every article of the quiet one shows`() {
        busyAndQuiet()
        val items = load(scope(muted = setOf("1")))
        assertEquals(10, items.size)
        assertTrue(items.all { it.feed.id == 2L })
    }

    @Test
    fun `a muted category works the same way`() {
        busyAndQuiet()
        assertEquals(10, load(scope(mutedTags = setOf("News"))).size)
    }

    @Test
    fun `focusing a quiet source reaches its older articles`() {
        busyAndQuiet()
        assertEquals(10, load(scope(focused = "2")).size)
    }

    @Test
    fun `the plain feed still keeps the window and the All exclusions`() {
        assertFalse(scope().narrowsSources)
        feed(3, showInAll = false)
        val all = scope()
        val hidden = db.feedSourceDao().let { runBlocking { it.loadAllFeeds() } }.first { it.id == 3L }
        assertFalse(all.admits(hidden))
    }
}
