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
import com.saulhdev.feeder.utils.searchGlob
import com.saulhdev.feeder.viewmodels.FeedScope
import com.saulhdev.feeder.viewmodels.answersSearch
import com.saulhdev.feeder.viewmodels.matchesSearch
import com.saulhdev.feeder.viewmodels.searchKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Szept 786: a search loaded every stored article, 21,677 rows and four
 * seconds on a slow phone. The database now picks the candidates, and must
 * never leave out one that the ranking would show.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SearchInDatabaseTest {

    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Application>(),
        NeoFeedDb::class.java,
    ).allowMainThreadQueries().build()
    private val articles = ArticleRepository(db)

    @After
    fun close() = db.close()

    private fun feed(id: Long, title: String, url: String, tag: String = "", enabled: Boolean = true) =
        db.openHelper.writableDatabase.execSQL(
            "INSERT INTO Feeds (id, title, description, url, feedImage, lastSync, alternateId, fullTextByDefault, tag, currentlySyncing, isEnabled, showInAll) " +
                "VALUES (?, ?, '', ?, '', 0, 0, 0, ?, 0, ?, 0)",
            arrayOf<Any>(id, title, url, tag, if (enabled) 1 else 0),
        )

    private var n = 0
    private fun article(feedId: Long, title: String, summary: String = "", link: String = "https://example.org/${n}", hidden: Boolean = false) {
        val uuid = "a${n++}"
        db.openHelper.writableDatabase.execSQL(
            "INSERT INTO Article (uuid, guid, title, plainTitle, plainSnippet, description, link, feedId, firstSyncedTime, primarySortTime, categories, pinned, bookmarked, readAt, pubDateV2, hiddenAt) " +
                "VALUES (?, ?, ?, '', '', ?, ?, ?, ?, ?, '[]', 0, 0, 0, 0, ?)",
            arrayOf<Any>(uuid, uuid, title, summary, link, feedId, n, n, if (hidden) 1 else 0),
        )
    }

    private fun candidates(query: String, chips: Set<String> = emptySet()) = runBlocking {
        val scope = FeedScope(chips, searching = true, all = false, focused = null, muted = emptySet(), mutedTags = emptySet())
        articles.searchFeedItems(query, { it.answersSearch(query) }, { scope.admits(it) }).first()
    }

    private fun found(query: String, chips: Set<String> = emptySet()) =
        candidates(query, chips).filter { it.matchesSearch(query) }.map { it.article.title }.toSet()

    @Test
    fun `source, site, headline and summary are found, the rest is not loaded`() {
        feed(1, "Ars Technica", "https://feeds.arstechnica.com/index")
        feed(2, "Links", "https://links.example.org/feed")
        article(1, "Watchdog")
        article(2, "On ARSTECH")
        article(2, "Elsewhere", summary = "as arstech wrote")
        article(2, "Their page", link = "https://www.arstechnica.com/2/")
        article(2, "Nothing here")
        assertEquals(setOf("Watchdog", "On ARSTECH", "Elsewhere", "Their page"), found("arstech"))
        assertEquals(4, candidates("arstech").size)
        assertEquals("with a space, the site still matches", setOf("Watchdog", "Their page"), found("ars technica"))
    }

    @Test
    fun `case is ignored in every alphabet`() {
        feed(1, "F", "https://example.org/feed")
        listOf("Новости Киева", "İstanbul today", "ÉCOLE", "ΟΔΟΣ", "Łódź", "STRASSE", "tilde ~ [x] 100%_*? ok").forEach { article(1, it) }
        for ((query, title) in listOf(
            "киева" to "Новости Киева", "НОВОСТИ" to "Новости Киева", "istanbul" to "İstanbul today",
            "école" to "ÉCOLE", "οδος" to "ΟΔΟΣ", "łÓdŹ" to "Łódź", "strasse" to "STRASSE",
            "[x]" to "tilde ~ [x] 100%_*? ok", "%_*?" to "tilde ~ [x] 100%_*? ok",
        )) assertEquals(query, setOf(title), found(query))
        assertEquals(emptySet<String>(), found("a*o"))
    }

    @Test
    fun `whatever the ranking accepts, the database lets through`() {
        feed(1, "F", "https://example.org/feed")
        val letters = (0x20..0x24F).map(Int::toChar) + (0x370..0x52F).map(Int::toChar) + listOf('\u017F', '\u212A', '\u1E9E')
        letters.chunked(16).forEach { article(1, it.joinToString("")) }
        val all = candidates("example").ifEmpty { runBlocking { articles.getEnabledFeedItems(1000).first() } }
        assertTrue(all.size > 30)
        for (c in letters.filter { !it.isWhitespace() }) {
            val q = c.toString()
            assertEquals("U+%04X".format(c.code), all.filter { it.matchesSearch(q) }.map { it.id }.toSet(),
                candidates(q).filter { it.matchesSearch(q) }.map { it.id }.toSet())
        }
    }

    /** The feed asks for the first letters only and matches the rest itself. */
    @Test
    fun `what the first letters bring in holds every answer`() {
        assertEquals(null, searchKey(""))
        assertEquals("", searchKey("ar"))
        assertEquals("ars", searchKey("ars technica"))
        feed(1, "Ars Technica", "https://feeds.arstechnica.com/index")
        feed(2, "Links", "https://links.example.org/feed")
        article(1, "Watchdog"); article(2, "A Big Day"); article(2, "abigail"); article(2, "Mars technica l")
        for (q in listOf("ars technica", "arstech", "a big", "a bigger", "abiga", "mars t")) {
            val rows = candidates(searchKey(q)!!).filter { it.matchesSearch(q) }.map { it.id }.toSet()
            assertEquals(q, candidates(q).filter { it.matchesSearch(q) }.map { it.id }.toSet(), rows)
        }
        assertEquals(2, candidates(searchKey("ars technica")!!).count { it.matchesSearch("ars technica") })
    }

    @Test
    fun `it follows the chip, and leaves out hidden articles and sources that are off`() {
        feed(1, "A", "https://a.example/feed", tag = "News,Tech")
        feed(2, "B", "https://b.example/feed", tag = "Misc")
        feed(3, "C", "https://c.example/feed", tag = "News", enabled = false)
        article(1, "arch one"); article(2, "arch two"); article(3, "arch three"); article(1, "arch hidden", hidden = true)
        assertEquals(setOf("arch one", "arch two"), found("arch"))
        assertEquals(setOf("arch one"), found("arch", chips = setOf("Tech")))
        assertEquals(emptySet<String>(), found("arch", chips = setOf("Sport")))
    }

    @Test
    fun `articles older than the feed's window are searched too`() {
        feed(1, "F", "https://example.org/feed")
        article(1, "the needle")
        repeat(700) { article(1, "hay $it") }
        assertEquals(setOf("the needle"), found("needle"))
        assertEquals(700, found("hay").size)
        assertEquals("all of them, newest first", (0 until 700).map { "hay $it" }.reversed() + "the needle", candidates("").map { it.article.title })
    }

    @Test
    fun `a long query and an emoji cut in half still make a pattern`() {
        feed(1, "F", "https://example.org/feed")
        val long = "a".repeat(39) + "\uD83D\uDE00" + "b".repeat(200)
        article(1, long)
        assertEquals(setOf(long), found(long))
        assertEquals("*[Bb]*", searchGlob("b"))
    }
}
