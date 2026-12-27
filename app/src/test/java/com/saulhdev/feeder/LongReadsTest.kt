package com.saulhdev.feeder

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.saulhdev.feeder.data.db.NeoFeedDb
import com.saulhdev.feeder.data.db.dao.FeedArticleDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Android reads a long result a window at a time and runs the query again for
 * each, so articles deleted in between made the next one fail: "Couldn't read
 * row N from CursorWindow", and the app closed (Szept 678; Neo Feed has it as
 * its issue 66). In a transaction it is one snapshot from start to end.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LongReadsTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()

    // A file, not memory: only there can one read while another writes.
    private val db = Room.databaseBuilder(context, NeoFeedDb::class.java, "long-reads").build()

    private fun sql(s: String) = db.openHelper.writableDatabase.execSQL(s)

    /** Half of them come and go. Long ids, so that they fill several windows of 2 MB. */
    private fun fill(from: Int) = sql(
        "WITH RECURSIVE n(i) AS (SELECT $from UNION ALL SELECT i + 1 FROM n WHERE i < ${from + ROWS - 1}) " +
            "INSERT INTO Article (uuid, guid, title, plainTitle, plainSnippet, description, link, remoteId, feedId, firstSyncedTime, primarySortTime, categories, pinned, bookmarked, readAt, pubDateV2) " +
            "SELECT printf('%0400d', i), 'g' || i, '', '', '', '', printf('https://example.org/%0400d', i), printf('%0400d', i), 1, 1, i, '[]', 0, 0, 0, 1 FROM n",
    )

    @Before
    fun articles() {
        sql(
            "INSERT INTO Feeds (id, title, description, url, feedImage, lastSync, alternateId, fullTextByDefault, tag, currentlySyncing, isEnabled, showInAll) " +
                "VALUES (1, 'F', '', 'https://example.org/1', '', 0, 0, 1, '', 0, 1, 1)",
        )
        fill(0)
    }

    @After
    fun close() {
        db.close()
        context.deleteDatabase("long-reads")
    }

    private fun check(name: String, read: suspend FeedArticleDao.() -> List<*>) = runBlocking {
        val stop = AtomicBoolean()
        val failed = withContext(Dispatchers.IO) {
            val writer = launch {
                while (!stop.get()) {
                    fill(ROWS)
                    sql("DELETE FROM Article WHERE primarySortTime >= $ROWS")
                }
            }
            (1..TIMES).mapNotNull {
                runCatching { db.feedArticleDao().read().size }
                    .fold({ size -> if (size == ROWS || size == 2 * ROWS) null else "$size rows" }, { it.message?.take(60) ?: "$it" })
            }.also { stop.set(true); writer.join() }
        }
        assertEquals(name, emptyList<String>(), failed)
    }

    @Test fun `every id`() = check("loadAllUuids") { loadAllUuids() }
    @Test fun `a source's ids`() = check("unsavedIdsInFeeds") { unsavedIdsInFeeds(listOf(1)) }
    @Test fun `the ids to clean up`() = check("getItemsToBeCleanedFromFeeds") { getItemsToBeCleanedFromFeeds(listOf(1), 5) }
    @Test fun `the headlines`() = check("unsavedHeadlines") { unsavedHeadlines() }
    @Test fun `the unread`() = check("unreadIdsBefore") { unreadIdsBefore(Long.MAX_VALUE) }
    @Test fun `the server's`() = check("loadMapped") { loadMapped() }
    @Test fun `those waiting for their full text`() = check("getArticleIdLinks") { getArticleIdLinks(true, -1).first() }
    @Test fun `the search`() = check("searchArticleIds") { searchArticleIds(true, emptyList(), true, emptyList(), "", "") }
    @Test fun `the addresses, which were right already`() = check("loadFeedLinks") { loadFeedLinks() }

    private companion object {
        const val ROWS = 8_000
        const val TIMES = 10
    }
}
