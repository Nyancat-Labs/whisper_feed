/*
 * This file is part of Whisper
 * Copyright (c) 2026   Whisper contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.saulhdev.feeder

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.saulhdev.feeder.data.db.NeoFeedDb
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.data.repository.FEED_WINDOW
import com.saulhdev.feeder.viewmodels.FeedScope
import com.saulhdev.feeder.viewmodels.NAMED_SORT_PER_SOURCE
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
 * Sorted by source or by title, every source is in the list (Szept 765: All
 * sorted A–Z left out Ars Technica and others quiet for a few hours), and a
 * search follows the selected chip (Szept 764).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class NamedSortWindowTest {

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
    private fun article(feedId: Long, time: Long, hidden: Boolean = false) {
        val uuid = "a${n++}"
        sql(
            "INSERT INTO Article (uuid, guid, title, plainTitle, plainSnippet, description, feedId, firstSyncedTime, primarySortTime, categories, pinned, bookmarked, readAt, pubDateV2, hiddenAt) " +
                "VALUES ('$uuid', '$uuid', '', '', '', '', $feedId, $time, $time, '[]', 0, 0, 0, $time, ${if (hidden) 1 else 0})"
        )
    }

    /** A busy source fills the window; a quiet one has 30 older articles. */
    private fun busyAndQuiet() {
        feed(1, tag = "News"); feed(2, tag = "Tech")
        repeat(600) { article(1, time = 2_000_000L + it) }
        repeat(30) { article(2, time = 1_000_000L + it) }
    }

    private fun all(perSource: Int) = runBlocking {
        articles.getEnabledFeedItems(FEED_WINDOW, everything = false, perSource = perSource).first()
    }

    @Test
    fun `date order keeps the plain window`() {
        busyAndQuiet()
        val items = all(perSource = 0)
        assertEquals(FEED_WINDOW, items.size)
        assertTrue(items.none { it.feed.id == 2L })
    }

    @Test
    fun `sorted by source, the quiet source's newest are added`() {
        busyAndQuiet()
        val items = all(NAMED_SORT_PER_SOURCE)
        assertEquals(FEED_WINDOW + NAMED_SORT_PER_SOURCE, items.size)
        val quiet = items.filter { it.feed.id == 2L }.map { it.article.primarySortTime.toEpochMilliseconds() }
        // Its newest ten, not any ten.
        assertEquals((1_000_020L..1_000_029L).toList(), quiet.sorted())
        assertEquals(items.size, items.map { it.id }.toSet().size)
    }

    @Test
    fun `a source with fewer than ten gives all it has, and hidden ones stay out`() {
        feed(1); feed(2)
        repeat(600) { article(1, time = 2_000_000L + it) }
        repeat(3) { article(2, time = 1_000L + it) }
        article(2, time = 5_000L, hidden = true)
        val quiet = all(NAMED_SORT_PER_SOURCE).filter { it.feed.id == 2L }
        assertEquals(3, quiet.size)
    }

    @Test
    fun `a source kept out of All stays out when sorted by source`() {
        feed(1); feed(2, showInAll = false)
        repeat(600) { article(1, time = 2_000_000L + it) }
        repeat(5) { article(2, time = 1_000L + it) }
        assertTrue(all(NAMED_SORT_PER_SOURCE).none { it.feed.id == 2L })
    }

    @Test
    fun `under a chip too`() {
        busyAndQuiet()
        feed(3, tag = "News")
        repeat(5) { article(3, time = 500L + it) }
        val scope = FeedScope(setOf("News"), false, false, null, emptySet(), emptySet(), perSource = NAMED_SORT_PER_SOURCE)
        val items = runBlocking { articles.getFeedItemsFromSources(FEED_WINDOW, scope.perSource) { scope.admits(it) }.first() }
        assertEquals(5, items.count { it.feed.id == 3L })
        assertTrue(items.none { it.feed.id == 2L })
    }

    @Test
    fun `a search under a chip covers that chip only, and its kept-out sources`() {
        feed(1, tag = "News"); feed(2, tag = "Misc"); feed(3, tag = "News", showInAll = false)
        val scope = FeedScope(setOf("News"), searching = true, all = false, focused = null, muted = emptySet(), mutedTags = emptySet())
        assertTrue(scope.narrowsSources)
        val admitted = runBlocking { db.feedSourceDao().loadFeeds() }.filter(scope::admits).map { it.id }
        assertEquals(listOf(1L, 3L), admitted.sorted())
        assertFalse(2L in admitted)
    }
}
