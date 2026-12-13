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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val NOW = 1_800_000_000_000L

/**
 * Szept 761: Statistics' per-source list counted every article with readAt
 * set, so mark all read and reads from a sync server made one source show
 * 1,328 "seen" against 620 seen in all. Statistics now count only articles
 * that reached the screen here; what is learned still counts them all.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class StatisticsOnScreenTest {

    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Application>(),
        NeoFeedDb::class.java,
    ).allowMainThreadQueries().build()

    @After
    fun close() = db.close()

    private fun sql(s: String) = db.openHelper.writableDatabase.execSQL(s)

    private fun article(uuid: String, dwellMs: Long, openedAt: Long) {
        sql(
            "INSERT INTO Article (uuid, guid, title, plainTitle, plainSnippet, description, feedId, firstSyncedTime, primarySortTime, categories, pinned, bookmarked, readAt, link, pubDateV2) " +
                "VALUES ('$uuid', '$uuid', '', '', '', '', 1, $NOW, $NOW, '[]', 0, 0, $NOW, 'https://example.org/a/$uuid', 0)"
        )
        sql("UPDATE Article SET dwellMs = $dwellMs, openedAt = $openedAt WHERE uuid = '$uuid'")
    }

    private fun seen(onScreenOnly: Boolean) = runBlocking {
        db.feedArticleDao().engagementPerSource(
            since = 0, allHistory = true, onScreenOnly = onScreenOnly,
            glancedMs = 1_000, heldMs = 4_000, readingMs = 15_000, finishedMs = 60_000,
            passed = 0, glanced = 1, held = 2, opened = 3, read = 4, finished = 5,
        ).first().single { it.feedId == 1L }.seen
    }

    @Test
    fun `statistics leave out articles marked read without reaching the screen`() {
        sql(
            "INSERT INTO Feeds (id, title, description, url, feedImage, lastSync, alternateId, fullTextByDefault, tag, currentlySyncing, isEnabled, removedAt) " +
                "VALUES (1, 'f1', '', 'https://example.org/1', '', 0, 0, 0, '', 0, 1, 0)"
        )
        article("scrolled", dwellMs = 2_000, openedAt = 0)
        article("opened", dwellMs = 0, openedAt = NOW)
        article("markAllRead", dwellMs = 0, openedAt = 0)

        assertEquals(2, seen(onScreenOnly = true))
        assertEquals(3, seen(onScreenOnly = false))
    }
}
