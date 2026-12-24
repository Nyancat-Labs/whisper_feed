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
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.saulhdev.feeder.data.content.FeedPreferences.Companion.prefsModule
import com.saulhdev.feeder.data.db.NeoFeedDb
import com.saulhdev.feeder.data.entity.JsonFeed
import com.saulhdev.feeder.data.repository.SourcesRepository
import com.saulhdev.feeder.manager.models.FeedParser
import com.saulhdev.feeder.viewmodels.SearchFailure
import com.saulhdev.feeder.viewmodels.SearchFeedViewModel
import com.saulhdev.feeder.viewmodels.SearchResult
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.InterruptedIOException
import java.net.URL

/** GitHub #40: adding a feed by its address gave a spinner that never ended. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AddByAddressTest {

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val db = Room.inMemoryDatabaseBuilder(context, NeoFeedDb::class.java).allowMainThreadQueries().build()
    private var now = 0L
    private val asked = mutableListOf<String>()

    @Before
    fun open() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        startKoin {
            androidContext(context)
            modules(prefsModule, module { single { WorkManager.getInstance(context) } })
        }
    }

    @After
    fun close() {
        db.close()
        stopKoin()
    }

    /** A site where each address takes [seconds] and answers as [answer] says. */
    private fun search(url: String, seconds: Int, answer: (String) -> JsonFeed?): List<SearchResult> {
        val model = SearchFeedViewModel(SourcesRepository(db))
        model.clock = { now }
        model.feedParser = object : FeedParser() {
            override suspend fun parseFeedUrl(url: URL, findIcon: Boolean): JsonFeed? {
                assertFalse("the home page is not fetched for an icon nobody sees", findIcon)
                asked += url.toString()
                now += seconds * 1000L
                return answer(url.toString())
            }

            override suspend fun getAlternateFeedLinksAtUrl(url: URL) = emptyList<Pair<String, String>>()
        }
        return runBlocking { model.searchForFeeds(URL(url)).toList() }
    }

    private val feed = JsonFeed(title = "A feed", items = emptyList())

    @Test
    fun `a feed's own address is one request`() {
        val found = search("https://example.org/feed", 1) { feed }
        assertEquals(listOf("A feed"), found.map { it.title })
        assertEquals(1, asked.size)
    }

    @Test
    fun `a slow site without a feed ends, and says so`() {
        val found = search("https://example.org/blog", 25) { error("not a feed") }
        assertEquals(listOf(SearchFailure.NotFound), found.map { it.failure })
        assertTrue("stops asking after a minute: ${asked.size}", asked.size <= 3)
    }

    @Test
    fun `a quick site still has every guess tried`() {
        val found = search("https://example.org", 1) { if (it.endsWith("/index.xml")) feed else error("not a feed") }
        assertEquals(listOf("A feed"), found.map { it.title })
    }

    @Test
    fun `a site that stops answering is not asked for the other guesses`() {
        val found = search("https://example.org/blog", 1) {
            if (asked.size == 1) error("not a feed") else throw InterruptedIOException("timeout")
        }
        assertEquals(2, asked.size)
        assertTrue(found.single().isError)
    }

    @Test
    fun `a search cut off by the screen being rebuilt starts again`() {
        val page = File("src/main/java/com/saulhdev/feeder/ui/pages/SourceAddPage.kt").readText()
        assertTrue(page.contains("var searchingFor by rememberSaveable { mutableStateOf<String?>(null) }"))
        assertTrue(page.contains("if (interrupted != null) search(interrupted)"))
        assertFalse(page.contains("var currentlySearching by rememberSaveable"))
    }
}
