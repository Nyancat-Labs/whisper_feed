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
import com.saulhdev.feeder.data.db.models.Article
import com.saulhdev.feeder.manager.sync.greader.ServerArticle
import com.saulhdev.feeder.manager.sync.greader.ServerEnclosure
import com.saulhdev.feeder.manager.sync.greader.ServerText
import com.saulhdev.feeder.manager.sync.greader.StreamLink
import com.saulhdev.feeder.manager.sync.greader.serverFeed
import com.saulhdev.feeder.manager.sync.greader.takenInSince
import com.saulhdev.feeder.manager.sync.unchangedHere
import kotlin.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Szept 946: on 8a724bd's night, background syncs spent 4-5 minutes reading
 * articles from the sync server for 0 new. FreshRSS, asked oldest first,
 * also sent articles taken in before the read's start, and the phone wrote
 * every article it already had again, row and files.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ServerReadQuietTest {

    private fun taken(id: String, crawlMs: Long?) =
        ServerArticle(id = id, crawlTimeMsec = crawlMs?.toString())

    @Test
    fun `items taken in before the read's start are left out, the rest kept in order`() {
        val since = 1_797_941_908_000L
        val page = listOf(
            taken("old", since - 11 * 24 * 3_600_000L),
            taken("edge", since),
            taken("new", since + 1),
            taken("untimed", null),
        )
        assertEquals(listOf("edge", "new", "untimed"), page.takenInSince(since).map { it.id })
    }

    @Test
    fun `a crawl time that isn't a number is kept rather than lost`() {
        assertEquals(1, listOf(ServerArticle(id = "x", crawlTimeMsec = "soon")).takenInSince(5L).size)
    }

    private fun server(title: String = "Zero coal in prod", body: String = "<p>Strip away the festive magic.</p>") =
        ServerArticle(
            id = "tag:google.com,2005:reader/item/000000000000abcd",
            title = title,
            published = 1_797_930_000L,
            crawlTimeMsec = "1797930005000",
            canonical = listOf(StreamLink(href = "https://example.org/2026/12/22/zero-coal")),
            summary = ServerText(content = body),
            enclosure = listOf(ServerEnclosure(href = "https://example.org/pic.jpg", type = "image/jpeg")),
        )

    /** The server's copy merged onto [onto], as storeServerArticles does. */
    private fun merged(onto: Article, from: ServerArticle): Article {
        val feed = serverFeed("Example", "https://example.org/feed", listOf(from))
        val item = feed.items!!.single()
        return onto.updateFromParsedEntry(item, (item.id ?: item.url).toString(), feed, 7L)
    }

    private val firstSync = Instant.fromEpochMilliseconds(1_797_931_000_000L)

    /** As stored by the read that first brought it in. */
    private fun storedOnce(): Article =
        merged(Article(firstSyncedTime = firstSync), server()).copy(uuid = "u-1")

    @Test
    fun `an article read again just as the server has it is left alone`() {
        val stored = storedOnce()
        val again = merged(stored, server())
        assertEquals(stored, again)
        assertTrue(unchangedHere(stored, again) { true })
    }

    @Test
    fun `a changed headline or text is stored again`() {
        val stored = storedOnce()
        assertFalse(unchangedHere(stored, merged(stored, server(title = "Zero coal in prod, updated"))) { true })
        assertFalse(unchangedHere(stored, merged(stored, server(body = "<p>Longer now.</p>"))) { true })
    }

    @Test
    fun `an article whose text file is gone is written again`() {
        val stored = storedOnce()
        var asked: String? = null
        assertFalse(unchangedHere(stored, merged(stored, server())) { asked = it; false })
        assertEquals("u-1", asked)
    }

    @Test
    fun `an article new to the phone is always stored`() {
        val fresh = merged(Article(firstSyncedTime = firstSync), server())
        assertFalse(unchangedHere(null, fresh) { true })
        // Built but never inserted: no uuid yet.
        assertFalse(unchangedHere(fresh, fresh) { true })
    }
}
