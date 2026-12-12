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
import com.saulhdev.feeder.data.db.models.Feed
import com.saulhdev.feeder.manager.models.SourceToRoom
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.URL

/**
 * Re-adding a deleted source from an OPML file made a new row and lost what
 * was saved from it (ADB run 12 December 2026, Szept 742). The import now
 * puts the kept row back, as the library and the add screen do.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class OpmlReAddTest {

    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Application>(),
        NeoFeedDb::class.java,
    ).allowMainThreadQueries().build()

    @After
    fun close() = db.close()

    private fun sql(s: String) = db.openHelper.writableDatabase.execSQL(s)

    private fun scalar(q: String): Long =
        db.openHelper.readableDatabase.query(q).use { it.moveToFirst(); it.getLong(0) }

    private fun removedFeedWithSave(url: String) {
        sql(
            "INSERT INTO Feeds (id, title, description, url, feedImage, lastSync, alternateId, fullTextByDefault, tag, currentlySyncing, isEnabled, showInAll, removedAt) " +
                "VALUES (7, 'Kept', '', '$url', '', 0, 0, 0, 'Science', 0, 0, 1, 1000)"
        )
        sql(
            "INSERT INTO Article (uuid, guid, title, plainTitle, plainSnippet, description, feedId, firstSyncedTime, primarySortTime, categories, pinned, bookmarked, readAt, pubDateV2) " +
                "VALUES ('saved', 'saved', '', '', '', '', 7, 1, 1, '[]', 0, 1, 0, 1)"
        )
    }

    private fun import(url: String) = runBlocking {
        SourceToRoom(db.feedSourceDao()).saveItem(Feed(title = "From OPML", url = URL(url), tag = "Imported"))
    }

    @Test
    fun `the kept row comes back with its saved article`() {
        removedFeedWithSave("https://example.org/feed")
        import("https://example.org/feed")
        assertEquals(1, scalar("SELECT COUNT(*) FROM Feeds"))
        assertEquals(0, scalar("SELECT removedAt FROM Feeds WHERE id = 7"))
        assertEquals(1, scalar("SELECT bookmarked FROM Article WHERE uuid = 'saved'"))
    }

    @Test
    fun `a differently spelt address finds the kept row too`() {
        removedFeedWithSave("https://example.org/feed")
        import("http://www.example.org/feed/")
        assertEquals(1, scalar("SELECT COUNT(*) FROM Feeds"))
        assertEquals(1, scalar("SELECT COUNT(*) FROM Article WHERE bookmarked = 1"))
    }

    @Test
    fun `a new address is still added`() {
        removedFeedWithSave("https://example.org/feed")
        import("https://example.org/other")
        assertEquals(2, scalar("SELECT COUNT(*) FROM Feeds"))
    }
}
