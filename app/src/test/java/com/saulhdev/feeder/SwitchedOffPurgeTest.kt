package com.saulhdev.feeder

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.saulhdev.feeder.data.db.NeoFeedDb
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.data.repository.SourcesRepository
import com.saulhdev.feeder.manager.sync.SWITCHED_OFF_GRACE_MS
import com.saulhdev.feeder.manager.sync.purgeSwitchedOff
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Szept 614: a source switched off for a day loses its unsaved articles. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SwitchedOffPurgeTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Application>(),
        NeoFeedDb::class.java,
    ).allowMainThreadQueries().build()
    private val articles = ArticleRepository(db)

    // The repository asks for WorkManager when it is built; nothing here
    // schedules work.
    private val sources: SourcesRepository by lazy {
        val context = ApplicationProvider.getApplicationContext<Application>()
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        startKoin { modules(module { single { WorkManager.getInstance(context) } }) }
        SourcesRepository(db)
    }

    @After
    fun close() {
        db.close()
        stopKoin()
    }

    private fun sql(s: String) = db.openHelper.writableDatabase.execSQL(s)

    private fun feed(id: Long, enabled: Boolean, disabledAt: Long = 0L) = sql(
        "INSERT INTO Feeds (id, title, description, url, feedImage, lastSync, alternateId, fullTextByDefault, tag, currentlySyncing, isEnabled, disabledAt) " +
            "VALUES ($id, 'F$id', '', 'https://example.org/$id', '', 0, 0, 0, '', 0, ${if (enabled) 1 else 0}, $disabledAt)"
    )

    private var n = 0
    private fun article(feedId: Long, saved: Boolean = false) {
        val uuid = "a${n++}"
        sql(
            "INSERT INTO Article (uuid, guid, title, plainTitle, plainSnippet, description, feedId, firstSyncedTime, primarySortTime, categories, pinned, bookmarked, readAt, pubDateV2) " +
                "VALUES ('$uuid', '$uuid', '', '', '', '', $feedId, 0, 0, '[]', 0, ${if (saved) 1 else 0}, 0, 0)"
        )
    }

    private fun count(feedId: Long): Int =
        db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM Article WHERE feedId = $feedId").use {
            it.moveToFirst(); it.getInt(0)
        }

    private fun purge() = runBlocking { purgeSwitchedOff(sources, articles, temp.root) }

    @Test
    fun `a day after switching off, everything but the saved ones goes`() {
        val longAgo = System.currentTimeMillis() - SWITCHED_OFF_GRACE_MS - 60_000
        feed(1, enabled = false, disabledAt = longAgo)
        repeat(3) { article(1) }
        article(1, saved = true)
        assertEquals(3, purge())
        assertEquals(1, count(1))
    }

    @Test
    fun `within the day, nothing goes`() {
        feed(1, enabled = false, disabledAt = System.currentTimeMillis() - 60_000)
        repeat(3) { article(1) }
        assertEquals(0, purge())
        assertEquals(3, count(1))
    }

    @Test
    fun `switched off with no time starts its day now rather than losing everything`() {
        feed(1, enabled = false)
        repeat(3) { article(1) }
        assertEquals(0, purge())
        assertEquals(3, count(1))
    }

    @Test
    fun `a source that is on is never touched, whatever its old time says`() {
        feed(1, enabled = true, disabledAt = 1L)
        repeat(3) { article(1) }
        assertEquals(0, purge())
        assertEquals(3, count(1))
    }
}
