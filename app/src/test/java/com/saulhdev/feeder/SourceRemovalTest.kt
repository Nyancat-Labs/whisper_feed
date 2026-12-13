package com.saulhdev.feeder

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.saulhdev.feeder.data.content.FeedPreferences.Companion.prefsModule
import com.saulhdev.feeder.data.db.ID_ALL
import com.saulhdev.feeder.data.db.NeoFeedDb
import com.saulhdev.feeder.data.db.models.Feed
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.data.repository.SourcesRepository
import com.saulhdev.feeder.manager.sync.SWITCHED_OFF_GRACE_MS
import com.saulhdev.feeder.manager.sync.oneTimeSyncName
import com.saulhdev.feeder.manager.sync.purgeSwitchedOff
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.URL

/**
 * Taking sources away, on a real database (owner, 4 December 2026): what a
 * deleted source leaves, what a switched-off one keeps, and that deleting
 * one source and deleting several follow the same rule.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SourceRemovalTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Application>(),
        NeoFeedDb::class.java,
    ).allowMainThreadQueries().build()
    private val articles = ArticleRepository(db)

    private val sources: SourcesRepository by lazy {
        val context = ApplicationProvider.getApplicationContext<Application>()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        startKoin {
            androidContext(context)
            modules(prefsModule, module { single { WorkManager.getInstance(context) } })
        }
        SourcesRepository(db)
    }

    @After
    fun close() {
        db.close()
        stopKoin()
    }

    private fun sql(s: String) = db.openHelper.writableDatabase.execSQL(s)

    private fun feed(id: Long, enabled: Boolean = true, disabledAt: Long = 0L) = sql(
        "INSERT INTO Feeds (id, title, description, url, feedImage, lastSync, alternateId, fullTextByDefault, tag, currentlySyncing, isEnabled, disabledAt) " +
            "VALUES ($id, 'F$id', '', 'https://example.org/$id', '', 0, 0, 0, '', 0, ${if (enabled) 1 else 0}, $disabledAt)"
    )

    private var n = 0
    private fun article(feedId: Long, saved: Boolean = false, pinned: Boolean = false) {
        val uuid = "a${n++}"
        sql(
            "INSERT INTO Article (uuid, guid, title, plainTitle, plainSnippet, description, feedId, firstSyncedTime, primarySortTime, categories, pinned, bookmarked, readAt, pubDateV2) " +
                "VALUES ('$uuid', '$uuid', '', '', '', '', $feedId, 0, 0, '[]', ${if (pinned) 1 else 0}, ${if (saved) 1 else 0}, 0, 0)"
        )
    }

    private fun count(where: String): Int =
        db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM $where").use { it.moveToFirst(); it.getInt(0) }

    private fun articlesOf(feedId: Long) = count("Article WHERE feedId = $feedId")
    private fun rowExists(feedId: Long) = count("Feeds WHERE id = $feedId") == 1
    private fun listed(): List<Long> = runBlocking { db.feedSourceDao().getAllFeeds().first().map { it.id } }

    @Test
    fun `a deleted source with nothing saved goes at once, articles and all`() {
        feed(1); repeat(4) { article(1) }
        runBlocking { sources.removeSource(1) }
        assertFalse(rowExists(1))
        assertEquals(0, articlesOf(1))
    }

    @Test
    fun `a deleted source keeps only what was saved or pinned, and is listed nowhere`() {
        feed(1); repeat(4) { article(1) }
        article(1, saved = true)
        article(1, pinned = true)
        runBlocking { sources.removeSource(1) }
        assertTrue(rowExists(1))
        assertEquals(2, articlesOf(1))
        assertFalse(1L in listed())
    }

    @Test
    fun `deleting several sources keeps what was saved from them, as deleting one does`() {
        feed(1); feed(2); feed(3)
        repeat(3) { article(1); article(2); article(3) }
        article(2, saved = true)
        runBlocking { sources.deleteSources(listOf(1L, 2L)) }
        assertFalse(rowExists(1))
        assertEquals(0, articlesOf(1))
        assertEquals(1, articlesOf(2))
        assertEquals(listOf(3L), listed())
        assertEquals(3, articlesOf(3))
    }

    @Test
    fun `undoing a several-source delete brings a kept source back once, not twice`() {
        feed(1); feed(2)
        article(1, saved = true); article(2)
        runBlocking { sources.deleteSources(listOf(1L, 2L)) }
        sources.undoDeleteSources()
        val deadline = System.currentTimeMillis() + 5_000
        while (listed().size < 2 && System.currentTimeMillis() < deadline) Thread.sleep(20)
        assertEquals(2, listed().size)
        assertTrue(1L in listed())
        assertEquals(2, count("Feeds"))
        // The undo queues a sync after restoring the rows. Waited for here,
        // or it ran after stopKoin and failed whichever test came next
        // ("KoinApplication has not been started", Szept 770).
        val work = WorkManager.getInstance(ApplicationProvider.getApplicationContext<Application>())
        while (work.getWorkInfosForUniqueWork(oneTimeSyncName(ID_ALL)).get().isEmpty() &&
            System.currentTimeMillis() < deadline
        ) Thread.sleep(20)
        assertTrue(work.getWorkInfosForUniqueWork(oneTimeSyncName(ID_ALL)).get().isNotEmpty())
    }

    @Test
    fun `the day-old purge leaves a deleted source's saved articles alone`() {
        feed(1); article(1, saved = true); article(1)
        runBlocking { sources.removeSource(1, now = System.currentTimeMillis() - SWITCHED_OFF_GRACE_MS * 3) }
        runBlocking { purgeSwitchedOff(sources, articles, temp.root) }
        assertEquals(1, articlesOf(1))
    }

    @Test
    fun `a switched-off source keeps pinned articles through the purge too`() {
        feed(1, enabled = false, disabledAt = System.currentTimeMillis() - SWITCHED_OFF_GRACE_MS - 60_000)
        repeat(3) { article(1) }
        article(1, pinned = true)
        assertEquals(3, runBlocking { purgeSwitchedOff(sources, articles, temp.root) })
        assertEquals(1, articlesOf(1))
        assertTrue(1L in listed())
    }

    @Test
    fun `switching a source off through the repository starts its day`() {
        feed(1); article(1)
        runBlocking { sources.setEnabled(listOf(1L), false) }
        val stamped = count("Feeds WHERE id = 1 AND isEnabled = 0 AND disabledAt > 0")
        assertEquals(1, stamped)
        assertEquals(0, runBlocking { purgeSwitchedOff(sources, articles, temp.root) })
        runBlocking { sources.setEnabled(listOf(1L), true) }
        assertEquals(1, count("Feeds WHERE id = 1 AND disabledAt = 0"))
    }

    /**
     * Szept 679 (ADB run, 7 December 2026): re-adding a deleted source that
     * still held saved articles wiped them. The address is unique and an
     * insert replaces the old row, and replacing it cascades to its articles.
     */
    @Test
    fun `re-adding a deleted source with saved articles brings the same row back, saved articles and all`() {
        feed(1); sql("UPDATE Feeds SET tag = 'Tech' WHERE id = 1")
        article(1, saved = true); article(1)
        runBlocking { sources.removeSource(1) }
        val back = Feed(title = "F1", url = URL("https://example.org/1"), tag = "News")
        assertEquals(1, runBlocking { sources.insertSources(listOf(back)) })
        assertEquals(1, count("Feeds"))
        assertTrue(1L in listed())
        assertEquals(1, count("Article WHERE feedId = 1 AND bookmarked = 1"))
        assertEquals(1, count("Feeds WHERE id = 1 AND tag = 'Tech'"))
    }

    @Test
    fun `re-adding one deleted source through the single add keeps its saved articles too`() {
        feed(1); article(1, saved = true)
        runBlocking { sources.removeSource(1) }
        runBlocking { sources.insertSource(Feed(title = "F1", url = URL("http://example.org/1"))) }
        assertEquals(1, count("Feeds"))
        assertTrue(1L in listed())
        assertEquals(1, count("Article WHERE feedId = 1 AND bookmarked = 1"))
    }
}
