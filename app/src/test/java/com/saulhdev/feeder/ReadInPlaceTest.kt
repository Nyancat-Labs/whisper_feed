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

import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.manager.sync.FeedSyncer
import com.saulhdev.feeder.manager.sync.SyncRestClient
import com.saulhdev.feeder.ui.overlay.rememberDimRead
import com.saulhdev.feeder.utils.READ_DIM
import com.saulhdev.feeder.utils.READ_HIDE
import com.saulhdev.feeder.utils.READ_KEEP
import com.saulhdev.feeder.utils.SyncLog
import com.saulhdev.feeder.utils.TRIP_MAX_MS
import com.saulhdev.feeder.utils.TripOut
import com.saulhdev.feeder.viewmodels.ArticleListViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.robolectric.Robolectric

/** GitHub #41, Szept 1060: with "Hide", an article read keeps its place until the reader leaves the feed or pulls it down. */
class ReadInPlaceTest : WithAppData() {
    private val articles get() = get<ArticleRepository>()
    private val list by lazy { get<ArticleListViewModel>() }

    @Before
    fun fiveUnreadOneRead() {
        prefs.readVisibility.setValue(READ_HIDE)
        prefs.sortingFilter.setValue("chronological")
        prefs.categoryFilter.setValue(emptySet())
        prefs.removeDuplicates.setValue(true)
        feed(1)
        for (n in 1..5) article("a$n", at = 10_000L - n, link = "https://example.org/$n")
        article("old", at = 20_000L, readAt = 5, saved = 1, link = "https://example.org/old")
        waitForFeed("the unread", "a1", "a2", "a3", "a4", "a5")
    }

    private fun shown() = list.articleListState.value.articles

    private fun waitForFeed(what: String, vararg ids: String) = waitFor(what) { shown().map { it.id } == ids.toList() }

    private fun waitForRead(vararg ids: String) =
        waitFor("read: ${ids.toList()}") { shown().filter { it.article.readAt != 0L }.map { it.id } == ids.toList() }

    @Test
    fun `it stays, read, and goes when a refresh is asked for`() {
        list.markReadOnScroll("a1")
        list.markOpened("a3")
        waitForRead("a1", "a3")
        waitForFeed("all in their places", "a1", "a2", "a3", "a4", "a5")
        runBlocking { SyncRestClient().syncAllFeeds() }
        waitForFeed("the unread", "a2", "a4", "a5")
    }

    @Test
    fun `a sync nobody asked for leaves it, as the feed may be on the screen`() {
        list.markOpened("a1")
        waitForRead("a1")
        sync("feed_id" to 1L)
        sync()
        assertEquals(setOf("a1"), articles.readHere.value)
        waitForFeed("all in their places", "a1", "a2", "a3", "a4", "a5")
    }

    /** Szept 1073. */
    @Test
    fun `it goes when the reader leaves Whisper, not for an article in the browser`() {
        prefs.onboardingSeen.setValue(true)
        val app = Robolectric.buildActivity(MainActivity::class.java).setup()
        list.markOpened("a1")
        waitForRead("a1")
        app.get().startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://example.org/1")))
        app.pause().stop()
        assertEquals("away for an article", setOf("a1"), articles.readHere.value)
        app.restart().start().resume()
        assertEquals("back from it", setOf("a1"), articles.readHere.value)
        app.pause().stop()
        waitForFeed("the unread", "a2", "a3", "a4", "a5")
        app.destroy()
    }

    @Test
    fun `an article in the browser that takes a night is leaving too`() {
        val trip = TripOut()
        assertFalse(trip.ends(now = 5))
        trip.begins(now = 1_000)
        assertTrue(trip.isOut)
        assertFalse(trip.ends(now = 1_000 + TRIP_MAX_MS))
        assertFalse(trip.isOut)
        trip.begins(now = 1_000)
        assertTrue(trip.ends(now = 1_001 + TRIP_MAX_MS))
    }

    private fun sync(vararg what: Pair<String, Any>) = runBlocking {
        TestListenableWorkerBuilder<FeedSyncer>(context)
            .setInputData(workDataOf(SyncLog.ORIGIN_KEY to SyncLog.ORIGIN_PULL, *what)).build().doWork()
    }

    @Test
    fun `one read before doesn't come back when it is opened from Read later`() {
        list.markOpened("old")
        waitFor("opened") { strings("SELECT uuid FROM Article WHERE openedAt != 0") == listOf("old") }
        list.markOpened("a2")
        waitForRead("a2")
        waitForFeed("the same five", "a1", "a2", "a3", "a4", "a5")
    }

    @Test
    fun `Mark as read clears the feed at once, and Undo brings it back`() {
        list.markReadOnScroll("a1")
        waitForRead("a1")
        list.markAllRead()
        waitForFeed("nothing")
        list.undoReads()
        waitForFeed("those it had marked", "a2", "a3", "a4", "a5")
    }

    @Test
    fun `choosing Hide hides what was read before`() {
        prefs.readVisibility.setValue(READ_KEEP)
        waitForFeed("all six", "old", "a1", "a2", "a3", "a4", "a5")
        list.markOpened("a1")
        waitForRead("old", "a1")
        prefs.readVisibility.setValue(READ_HIDE)
        waitForFeed("the unread", "a2", "a3", "a4", "a5")
    }

    /** A source that stamps all it has with one time (Szept 1071). */
    private fun allAtOnce(): List<String> {
        sql("UPDATE Article SET primarySortTime = 9000, pubDateV2 = 9000 WHERE uuid != 'old'")
        db.invalidationTracker.refreshAsync()
        waitFor("one moment") { shown().size == 5 && shown().all { it.timeMillis == 9000L } }
        return shown().map { it.id }
    }

    @Test
    fun `those of one moment keep their order as they are read`() {
        val order = allAtOnce()
        for (id in listOf(order[3], order[1], order[4])) {
            list.markReadOnScroll(id)
            waitFor("$id read") { shown().any { it.id == id && it.article.readAt != 0L } }
            assertEquals(order, shown().map { it.id })
        }
    }

    @Test
    fun `and when one is pinned, as the others keep theirs`() {
        val order = allAtOnce()
        sql("UPDATE Article SET pinned = 1 WHERE uuid = '${order[2]}'")
        db.invalidationTracker.refreshAsync()
        waitFor("pinned first") { shown().firstOrNull()?.id == order[2] }
        assertEquals(order - order[2], shown().drop(1).map { it.id })
    }

    @Test
    fun `a read copy of the same moment still counts for the other`() {
        val order = allAtOnce()
        feed(2)
        article("twin1", at = 9000, feedId = 2, link = "https://example.org/1", readAt = 5)
        article("twin3", at = 9000, feedId = 2, link = "https://example.org/3", readAt = 5)
        db.invalidationTracker.refreshAsync()
        waitForFeed("without the two read elsewhere", *(order - "a1" - "a3").toTypedArray())
    }

    @Test
    fun `one turned down goes, read or not`() {
        list.markOpened("a1")
        waitForRead("a1")
        runBlocking { articles.hideArticle("a1", 1) }
        waitForFeed("the others", "a2", "a3", "a4", "a5")
    }
}

/** Grey says that it is read, and with "Hide" that it is about to go. */
class ReadGreyTest : WithPages() {
    @Test
    fun `read articles are grey with Grey out, and in the feed with Hide`() {
        val grey = mutableMapOf<Boolean, Boolean>()
        show { Grey(grey) }
        for ((setting, inFeed, inSaved) in listOf(
            Triple(READ_KEEP, false, false), Triple(READ_DIM, true, true), Triple(READ_HIDE, true, false),
        )) {
            prefs.readVisibility.setValue(setting)
            compose.waitUntil(5_000) { compose.waitForIdle(); grey == mapOf(false to inFeed, true to inSaved) }
        }
    }

    @Composable
    private fun Grey(into: MutableMap<Boolean, Boolean>) {
        for (saved in listOf(false, true)) into[saved] = rememberDimRead(saved)
    }
}
