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
import com.saulhdev.feeder.manager.sync.greader.ServerArticle
import com.saulhdev.feeder.manager.sync.greader.StreamLink
import com.saulhdev.feeder.manager.sync.greader.notHereYet
import com.saulhdev.feeder.manager.sync.greader.serverFeed
import com.saulhdev.feeder.manager.sync.greader.serverGuid
import com.saulhdev.feeder.manager.sync.greader.serverIdsByLink
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Szept 896: with articles from the sync server (837), the rig's OnePlus got
 * 62 doubles in two syncs on 6513aec. The server's copy of an article already
 * here under another guid is not stored again.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ServerDoublesTest {

    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Application>(),
        NeoFeedDb::class.java,
    ).allowMainThreadQueries().build()

    @After
    fun close() = db.close()

    private fun sql(s: String) = db.openHelper.writableDatabase.execSQL(s)

    private fun feed(id: Long) = sql(
        "INSERT INTO Feeds (id, title, description, url, feedImage, lastSync, alternateId, fullTextByDefault, tag, currentlySyncing, isEnabled) " +
            "VALUES ($id, 'f$id', '', 'https://example.org/feed$id', '', 0, 0, 0, '', 0, 1)"
    )

    private fun article(uuid: String, guid: String, feedId: Long, remoteId: String?) = sql(
        "INSERT INTO Article (uuid, guid, title, plainTitle, plainSnippet, description, feedId, firstSyncedTime, primarySortTime, categories, pinned, bookmarked, readAt, link, remoteId) " +
            "VALUES ('$uuid', '$guid', '', '', '', '', $feedId, 0, 0, '[]', 0, 0, 0, 'https://example.org/$uuid', ${remoteId?.let { "'$it'" } ?: "NULL"})"
    )

    private fun server(id: String, link: String, title: String) =
        ServerArticle(id = id, title = title, canonical = listOf(StreamLink(href = link)))

    private fun titles(articles: List<ServerArticle>, heldBy: Map<String, Set<String>> = emptyMap()) =
        serverFeed("f", "https://example.org/feed", articles).items.orEmpty()
            .notHereYet(serverIdsByLink(articles), heldBy)
            .map { it.title }

    @Test
    fun `a headline and address changed by the publisher don't bring the story in twice`() {
        // The phone fetched it under the old address and guid; a match gave
        // it the server's id. The server now has the new address.
        val page = listOf(server("101", "https://example.org/news/new-headline", "Rachel Riley shares how…"))
        assertEquals(emptyList<String>(), titles(page, heldBy = mapOf("101" to setOf("phone-guid"))))
    }

    @Test
    fun `the same article twice on a page is stored once, the newest`() {
        val page = listOf(
            server("202", "https://example.org/immich", "Immich v4.0 Release"),
            server("202", "https://example.org/immich", "Immich v4.0"),
        )
        assertEquals(listOf("Immich v4.0 Release"), titles(page))
    }

    @Test
    fun `the server's own copy is still updated, a new article still comes in`() {
        val page = listOf(
            server("303", "https://example.org/kept", "Updated headline"),
            server("404", "https://example.org/fresh", "Something new"),
        )
        val held = mapOf("303" to setOf(serverGuid("https://example.org/kept")))
        assertEquals(listOf("Updated headline", "Something new"), titles(page, held))
    }

    @Test
    fun `an id the server sent in a form that can't be read leaves the article to its guid`() {
        val page = listOf(server("not an id", "https://example.org/odd", "Odd"))
        assertEquals(listOf("Odd"), titles(page))
    }

    @Test
    fun `the ids held are this feed's, with every guid holding each`() {
        feed(1)
        feed(2)
        article("a", "phone-a", feedId = 1, remoteId = "1")
        // An older double: both guids are returned, so neither is doubled again.
        article("b", "phone-b", feedId = 1, remoteId = "2")
        article("b2", serverGuid("https://example.org/b-new"), feedId = 1, remoteId = "2")
        article("c", "phone-c", feedId = 2, remoteId = "3")
        article("d", "phone-d", feedId = 1, remoteId = null)
        val held = runBlocking { ArticleRepository(db).guidsByRemoteId(1, listOf("1", "2", "3", "9")) }
        assertEquals(
            mapOf("1" to setOf("phone-a"), "2" to setOf("phone-b", serverGuid("https://example.org/b-new"))),
            held,
        )
        assertEquals(emptyMap<String, Set<String>>(), runBlocking { ArticleRepository(db).guidsByRemoteId(1, emptyList()) })
    }
}
