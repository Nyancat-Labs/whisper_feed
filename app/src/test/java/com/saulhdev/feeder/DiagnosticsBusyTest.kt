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

/**
 * The 9 December 2026 ADB run: during a sync, Diagnostics came back without
 * its article counts and Storage, both timed out at 4 s (Szept 699).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class DiagnosticsBusyTest {

    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Application>(),
        NeoFeedDb::class.java,
    ).allowMainThreadQueries().build()

    @After
    fun close() = db.close()

    private fun sql(s: String) = db.openHelper.writableDatabase.execSQL(s)

    private fun article(uuid: String, bookmarked: Boolean) = sql(
        "INSERT INTO Article (uuid, guid, title, plainTitle, plainSnippet, description, feedId, firstSyncedTime, primarySortTime, categories, pinned, bookmarked, readAt, pubDateV2) " +
            "VALUES ('$uuid', '$uuid', '', '', '', '', 1, 1, 1, '[]', 0, ${if (bookmarked) 1 else 0}, 0, 1)"
    )

    @Test
    fun `saved articles are counted, not loaded`() {
        sql(
            "INSERT INTO Feeds (id, title, description, url, feedImage, lastSync, alternateId, fullTextByDefault, tag, currentlySyncing, isEnabled) " +
                "VALUES (1, 'f', '', 'https://example.org/1', '', 0, 0, 0, '', 0, 1)"
        )
        article("a", bookmarked = true)
        article("b", bookmarked = false)
        article("c", bookmarked = true)
        assertEquals(2, runBlocking { db.feedArticleDao().countBookmarked() })

        val diagnostics = File("src/main/java/com/saulhdev/feeder/utils/Diagnostics.kt").readText()
        assertFalse(diagnostics.contains("getBookmarkedFeedItems()"))
        assertTrue(diagnostics.contains("repo.countBookmarked()"))
    }

    /** The two whole-table sections get longer; every other section keeps 4 s. */
    @Test
    fun `the whole-table sections have a longer limit, still bounded`() {
        val diagnostics = File("src/main/java/com/saulhdev/feeder/utils/Diagnostics.kt").readText()
        assertEquals(2, Regex("""withTimeout\(WHOLE_TABLE_TIMEOUT_MS\)""").findAll(diagnostics).count())
        assertTrue(diagnostics.contains("private const val WHOLE_TABLE_TIMEOUT_MS = 15_000L"))
        val storage = diagnostics.substringAfter("appendLine(\"== Storage ==\")").take(80)
        assertTrue(storage.contains("WHOLE_TABLE_TIMEOUT_MS"))
    }
}
