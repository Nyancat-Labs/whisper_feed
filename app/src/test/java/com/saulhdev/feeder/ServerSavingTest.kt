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
import com.saulhdev.feeder.data.content.FeedPreferences.Companion.prefsModule
import com.saulhdev.feeder.data.db.NeoFeedDb
import com.saulhdev.feeder.data.db.models.Feed
import com.saulhdev.feeder.data.entity.Item
import com.saulhdev.feeder.data.entity.JsonFeed
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.manager.sync.cleanUpFeeds
import com.saulhdev.feeder.manager.sync.greader.AccountTally
import com.saulhdev.feeder.manager.sync.greader.AccountTallyStore
import com.saulhdev.feeder.manager.sync.greader.ServerFill
import com.saulhdev.feeder.manager.sync.greader.serverFillSummary
import com.saulhdev.feeder.manager.sync.newAt
import com.saulhdev.feeder.manager.sync.prepareServerArticles
import com.saulhdev.feeder.manager.sync.storeServerArticles
import com.saulhdev.feeder.manager.sync.writeServerArticles
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.URL
import kotlin.time.Clock

/**
 * Szept 978: a server read spent 80 seconds saving 394 articles, with three
 * commits and a look through the feed's old articles for every feed of every
 * fifty. Szept 973: the account page kept the figures of its first visit.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ServerSavingTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val db = Room.inMemoryDatabaseBuilder(context, NeoFeedDb::class.java).allowMainThreadQueries().build()
    private val articles = ArticleRepository(db)

    @Before
    fun open() {
        startKoin {
            androidContext(context)
            modules(prefsModule)
        }
    }

    @After
    fun close() {
        db.close()
        stopKoin()
    }

    private fun sql(s: String) = db.openHelper.writableDatabase.execSQL(s)

    private fun strings(q: String) = db.openHelper.readableDatabase.query(q).use { c ->
        buildList { while (c.moveToNext()) add(c.getString(0)) }
    }

    private fun feed(id: Long) = sql(
        "INSERT INTO Feeds (id, title, description, url, feedImage, lastSync, alternateId, fullTextByDefault, tag, currentlySyncing, isEnabled) " +
            "VALUES ($id, 'F$id', '', 'https://example.org/$id', '', 0, 0, 0, '', 0, 1)"
    )

    private fun old(uuid: String, feedId: Long, saved: Boolean = false) = sql(
        "INSERT INTO Article (uuid, guid, title, plainTitle, plainSnippet, description, feedId, firstSyncedTime, primarySortTime, categories, pinned, bookmarked, readAt, pubDateV2) " +
            "VALUES ('$uuid', '$uuid', '', '', '', '', $feedId, 0, 0, '[]', 0, ${if (saved) 1 else 0}, 0, 1000)"
    )

    private fun store() = runBlocking {
        val link = "https://example.org/a"
        storeServerArticles(
            articles, Feed(id = 1, title = "F1", url = URL("https://example.org/1")),
            JsonFeed(title = "F1", items = listOf(Item(id = "server:$link", url = link, title = "A", content_text = "Text", date_published = Clock.System.now().toString()))),
            temp.root, 100, Clock.System.now(), agedOut = null, idAt = mapOf(link to "77"),
        )
    }

    @Test
    fun `a new article goes in with the server's id, and nothing is written for it after`() {
        feed(1)
        assertEquals(1, store())
        assertEquals(listOf("77"), strings("SELECT remoteId FROM Article"))
        assertEquals(emptyList<Any>(), runBlocking { articles.attachRemoteIds(listOf("https://example.org/a" to "77")) })
        assertEquals("the same again adds nothing", 0, store())
        assertEquals(1, strings("SELECT uuid FROM Article").size)
    }

    @Test
    fun `articles of several feeds are written together, each with its text`() {
        feed(1); feed(2)
        val now = Clock.System.now()
        val toWrite = runBlocking {
            listOf(1L, 2L).flatMap { id ->
                val link = "https://example.org/$id/a"
                prepareServerArticles(
                    articles, Feed(id = id, title = "F$id", url = URL("https://example.org/$id")),
                    JsonFeed(title = "F$id", items = listOf(Item(id = "server:$link", url = link, title = "A$id", content_text = "Text $id", date_published = now.toString()))),
                    temp.root, 100, now, mapOf(link to "7$id"),
                )
            }
        }
        assertEquals("nothing written while preparing", 0, strings("SELECT uuid FROM Article").size)
        runBlocking { writeServerArticles(articles, toWrite, temp.root) }
        assertEquals(2, newAt(toWrite, now))
        assertEquals(listOf("1 71", "2 72"), strings("SELECT feedId || ' ' || remoteId FROM Article ORDER BY feedId"))
        for (uuid in strings("SELECT uuid FROM Article")) assertTrue(File(temp.root, "$uuid.txt.gz").isFile)
    }

    @Test
    fun `old articles go once for all the feeds read, and only theirs`() {
        feed(1); feed(2); feed(3)
        old("a", 1); old("kept", 1, saved = true); old("b", 2); old("other", 3)
        store()
        assertEquals("not feed by feed", 5, strings("SELECT uuid FROM Article").size)
        assertEquals(2, runBlocking { cleanUpFeeds(articles, setOf(1L, 2L), temp.root) })
        assertEquals(listOf("kept", "other"), strings("SELECT uuid FROM Article WHERE pubDateV2 = 1000 ORDER BY uuid"))
        assertEquals(0, runBlocking { cleanUpFeeds(articles, setOf(1L, 2L), temp.root) })
    }

    @Test
    fun `the read cleans up after its last part, whatever ended it`() {
        val service = File("src/main/java/com/saulhdev/feeder/manager/sync/service/GoogleReaderService.kt").readText()
        val read = service.substringAfter("private suspend fun readFromServer(").substringBefore("private suspend fun <T> onceMore(")
        assertEquals("one write for all the feeds of a part", 1, Regex("writeServerArticles\\(").findAll(read).count())
        assertTrue(read.indexOf("ids += idAt.toList()") < read.indexOf("writeServerArticles("))
        assertTrue("noted as read only once written", read.indexOf("writeServerArticles(") < read.indexOf("setServerReadResume("))
        assertTrue(read.indexOf("catch (e: Exception)") < read.indexOf("cleanUpFeeds(articles, served, context.filesDir)"))
        val line = serverFillSummary(ServerFill(feeds = 2, newArticles = 3, whole = true, pages = 1, storeMs = 9_000,
            lookMs = 1_000, filesMs = 500, cleanMs = 4_000))
        assertTrue(line, line.endsWith("saving 9.0s: looking up 1.0s, database 3.5s, files 0.5s, deleting old ones 4.0s)"))
    }

    @Test
    fun `every sync written is announced, and the account page listens`() {
        val before = AccountTallyStore.writes.value
        AccountTallyStore.write(context, AccountTally(serverFeeds = 5))
        assertEquals(before + 1, AccountTallyStore.writes.value)
        assertEquals(5, AccountTallyStore.read(context)?.serverFeeds)
        val model = File("src/main/java/com/saulhdev/feeder/viewmodels/AccountViewModel.kt").readText()
        assertTrue(model.contains("AccountTallyStore.writes.drop(1).collect { refresh() }"))
        val page = File("src/main/java/com/saulhdev/feeder/ui/pages/AccountPage.kt").readText()
        assertTrue(page.contains("LifecycleResumeEffect(Unit) {\n        viewModel.refresh()"))
    }
}
