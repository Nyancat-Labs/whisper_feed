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
import com.saulhdev.feeder.viewmodels.hiddenAsRead
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

private const val NOW = 1_800_000_000_000L
private const val HOUR = 60 * 60_000L

/**
 * GitHub #33: FreshRSS filters mark articles read on the server. Whisper kept
 * them in the feed under the default "Articles you have read: Keep", so the
 * filter did nothing. What the server read before this phone showed it now
 * stays out; what the reader reads here still follows the setting.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ReadOnServerFirstTest {

    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Application>(),
        NeoFeedDb::class.java,
    ).allowMainThreadQueries().build()

    @After
    fun close() = db.close()

    private val dao get() = db.feedArticleDao()

    private fun sql(s: String) = db.openHelper.writableDatabase.execSQL(s)

    private fun feed(id: Long, removed: Boolean = false) = sql(
        "INSERT INTO Feeds (id, title, description, url, feedImage, lastSync, alternateId, fullTextByDefault, tag, currentlySyncing, isEnabled, removedAt) " +
            "VALUES ($id, 'f$id', '', 'https://example.org/$id', '', 0, 0, 0, '', 0, 1, ${if (removed) NOW else 0})"
    )

    private fun article(uuid: String, feedId: Long = 1, arrived: Long, read: Boolean = false, published: Long = 0, remoteId: String? = null) = sql(
        "INSERT INTO Article (uuid, guid, title, plainTitle, plainSnippet, description, feedId, firstSyncedTime, primarySortTime, categories, pinned, bookmarked, readAt, link, pubDateV2, remoteId) " +
            "VALUES ('$uuid', '$uuid', '', '', '', '', $feedId, $arrived, $arrived, '[]', 0, 0, ${if (read) NOW else 0}, 'https://example.org/a/$uuid', $published, " +
            (remoteId?.let { "'$it'" } ?: "NULL") + ")"
    )

    private fun flag(uuid: String) = db.openHelper.readableDatabase
        .query("SELECT readOnServerFirst FROM Article WHERE uuid = '$uuid'").use { it.moveToFirst(); it.getInt(0) == 1 }

    /** As ArticleRepository.applyServerRead does it. */
    private fun serverRead(ids: List<String>, seenAt: Long) = runBlocking {
        dao.markReadOnServerFirst(ids, seenAt)
        dao.markReadBatch(ids, NOW)
    }

    @Test
    fun `read on the server after the feed was last left is marked, the rest is not`() {
        feed(1)
        val seenAt = NOW - 2 * HOUR
        article("filtered", arrived = NOW - HOUR)
        article("seen-before", arrived = NOW - 3 * HOUR)
        article("read-here", arrived = NOW - HOUR, read = true)
        serverRead(listOf("filtered", "seen-before", "read-here"), seenAt)
        assertTrue(flag("filtered"))
        assertFalse("shown before it was read elsewhere: follows the setting", flag("seen-before"))
        assertFalse("read here: follows the setting", flag("read-here"))
    }

    @Test
    fun `unread again, from here or the server, it comes back`() {
        feed(1)
        article("filtered", arrived = NOW - HOUR)
        serverRead(listOf("filtered"), NOW - 2 * HOUR)
        runBlocking { dao.unmarkRead(listOf("filtered")) }
        assertFalse(flag("filtered"))
    }

    @Test
    fun `out of the feed whatever the setting, except pinned or unread`() {
        assertTrue(hiddenAsRead(hideRead = false, readAt = 1L, pinned = false, readOnServerFirst = true))
        assertFalse(hiddenAsRead(hideRead = false, readAt = 1L, pinned = true, readOnServerFirst = true))
        assertFalse(hiddenAsRead(hideRead = false, readAt = 0L, pinned = false, readOnServerFirst = true))
        assertFalse(hiddenAsRead(hideRead = false, readAt = 1L, pinned = false, readOnServerFirst = false))
    }

    @Test
    fun `only the feed hides them, not Bookmarks`() {
        val vm = File("src/main/java/com/saulhdev/feeder/viewmodels/ArticleListViewModel.kt").readText()
        assertTrue(vm.contains("isFeed && item.article.readOnServerFirst"))
        assertEquals(1, Regex("isFeed = true").findAll(vm).count())
    }

    @Test
    fun `the sync passes when the feed was last left`() {
        val service = File("src/main/java/com/saulhdev/feeder/manager/sync/service/GoogleReaderService.kt").readText()
        assertTrue(service.contains("feedSeenAt.getValue()"))
        assertTrue(service.contains("seenAt = seenAt, "))
    }

    // Szept 722's query, against a real database.
    @Test
    fun `unmatched feeds - counts, the earlier of published and arrived, newest first, removed feeds left out`() = runBlocking {
        feed(1); feed(2); feed(3, removed = true)
        article("a1", 1, arrived = NOW - 5 * HOUR)
        article("a2", 1, arrived = NOW - HOUR, published = NOW - 9 * HOUR)
        article("a3", 1, arrived = NOW - HOUR, remoteId = "matched")
        article("b1", 2, arrived = NOW - 30 * 60_000L)
        article("old", 2, arrived = NOW - 60 * HOUR)
        article("gone", 3, arrived = NOW - HOUR)
        val rows = dao.unmatchedFeedsSince(NOW - 48 * HOUR)
        assertEquals(listOf("https://example.org/2", "https://example.org/1"), rows.map { it.url })
        assertEquals(listOf(1, 2), rows.map { it.count })
        assertEquals(NOW - 9 * HOUR, rows[1].oldest)
    }
}
