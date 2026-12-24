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
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * What a server read asks for each feed is found by address or id, never by
 * reading through a source's articles or all the unmatched ones (Szept 978).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ServerLookupIndexTest {

    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Application>(), NeoFeedDb::class.java,
    ).allowMainThreadQueries().build()

    private val dao = File("src/main/java/com/saulhdev/feeder/data/db/dao/FeedArticleDao.kt").readText()

    @After
    fun close() = db.close()

    /** How SQLite says it will run the query written above [function]. */
    private fun planOf(function: String): String {
        val before = dao.substringBefore("suspend fun $function(")
        val sql = before.substringAfterLast("@Query(\"").substringBefore("\")")
            .replace(Regex("\\(:\\w+\\)"), "('a', 'b', 'c')")
            .replace(Regex(":\\w+"), "'1'")
        return db.openHelper.writableDatabase.query("EXPLAIN QUERY PLAN $sql").use { rows ->
            buildString { while (rows.moveToNext()) appendLine(rows.getString(3)) }
        }
    }

    private fun assertUses(index: String, function: String) {
        val plan = planOf(function)
        assertTrue("$function: $plan", plan.contains("USING INDEX $index "))
    }

    @Test
    fun `unmatched articles are found by address`() = assertUses("index_Article_link", "unmappedAt")

    @Test
    fun `an id is attached by address`() = assertUses("index_Article_link", "attachRemoteId")

    @Test
    fun `a source's own copies are found by address`() = assertUses("index_Article_link", "guidsByLink")

    @Test
    fun `articles already claimed are found by the server's id`() =
        assertUses("index_Article_remoteId", "guidsByRemoteId")

    @Test
    fun `an article is found by its guid`() = assertUses("index_Article_feedId_guid", "loadArticle")
}
