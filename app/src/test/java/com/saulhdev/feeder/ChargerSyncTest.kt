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

import com.saulhdev.feeder.data.db.models.UnmatchedFeed
import com.saulhdev.feeder.manager.models.waitsForSync
import com.saulhdev.feeder.manager.sync.FEED_OVERRUN_MS
import com.saulhdev.feeder.manager.sync.OUT_OF_TIME_OUTCOME
import com.saulhdev.feeder.manager.sync.feedTimeLeft
import com.saulhdev.feeder.manager.sync.greader.RECENT_MATCH_REASK_MS
import com.saulhdev.feeder.manager.sync.greader.askAgain
import com.saulhdev.feeder.manager.sync.greader.planRecentMatch
import com.saulhdev.feeder.manager.sync.runNotes
import com.saulhdev.feeder.manager.sync.withNotes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Szept 807/808: Android 12 and later refuse a background sync the
 * foreground, so the night's runs on the charger went at the slow end of the
 * phone and reached eight minutes back to back. Each run now costs less.
 */
class ChargerSyncTest {

    private fun source(path: String) = File("src/main/java/com/saulhdev/feeder/$path").readText()

    @Test
    fun `the eight-minute line says whether the foreground was refused`() {
        val line = withNotes(OUT_OF_TIME_OUTCOME, runNotes(queued = false, foreground = false, foregroundRefused = true))
        assertEquals("$OUT_OF_TIME_OUTCOME; foreground refused", line)
        assertTrue("still found by the hold after a cut-off", line.startsWith(OUT_OF_TIME_OUTCOME))
        assertEquals(OUT_OF_TIME_OUTCOME, withNotes(OUT_OF_TIME_OUTCOME, runNotes(false, false, false)))
        assertEquals(listOf("queued", "foreground"), runNotes(queued = true, foreground = true, foregroundRefused = false))
        val worker = source("manager/sync/FeedSyncer.kt")
        val outOfTime = worker.substringAfter("if (done == null) {").substringBefore("return if (automatic)")
        assertTrue(outOfTime.contains("runNotes(queued, inForeground, foregroundRefused)"))
    }

    private val now = 10 * 60 * 60_000L
    private fun feed(n: Int, newest: Long) = UnmatchedFeed("https://feed$n.example.org/rss", 2, newest - 1000, newest)

    @Test
    fun `a feed asked in the last half hour is not asked again, unless something new came`() {
        assertTrue("never asked", askAgain(null, now - 5_000, now))
        assertFalse("asked ten minutes ago, nothing since", askAgain(now - 10 * 60_000, now - 20 * 60_000, now))
        assertTrue("asked ten minutes ago, something since", askAgain(now - 10 * 60_000, now - 60_000, now))
        assertTrue("asked over half an hour ago", askAgain(now - RECENT_MATCH_REASK_MS, now - 2 * RECENT_MATCH_REASK_MS, now))
        assertTrue("a clock that went back", askAgain(now + 60_000, 0L, now))

        val streams = mapOf("https://feed1.example.org/rss" to "s1", "https://feed2.example.org/rss" to "s2")
        val asks = planRecentMatch(
            listOf(feed(1, now - 20 * 60_000), feed(2, now - 20 * 60_000)),
            streamFor = streams::get,
            metered = false,
            now = now,
            askedAt = mapOf("s1" to now - 10 * 60_000),
        )
        assertEquals(listOf("s2"), asks.map { it.stream })
    }

    @Test
    fun `what was asked is kept as it goes, for a run stopped partway`() {
        val service = source("manager/sync/service/GoogleReaderService.kt")
        val body = service.substringAfter("private suspend fun matchRecent").substringBefore("\n    }\n")
        assertTrue(body.contains("askedAt = askedAt,"))
        assertTrue(body.contains("askedAt[ask.stream] = t0\n            GoogleReaderState.setRecentAsks(context, askedAt)\n"))
        assertTrue("before the page is filed", body.indexOf("askedAt[ask.stream] = t0") < body.indexOf("articles.attachRemoteIds("))
    }

    @Test
    fun `a feed under way at the deadline gets a minute more, then waits for next time`() {
        assertEquals(Long.MAX_VALUE, feedTimeLeft(null, 5_000L))
        assertEquals(FEED_OVERRUN_MS + 10_000L, feedTimeLeft(100_000L, 90_000L))
        assertEquals(1L, feedTimeLeft(100_000L, 100_000L + FEED_OVERRUN_MS + 5_000L))
        val sync = source("manager/sync/RssLocalSync.kt")
        assertTrue(sync.contains("withTimeoutOrNull(feedTimeLeft(feedDeadlineMs, System.currentTimeMillis()))"))
        val cut = sync.substringAfter("if (fetched == null) {").substringBefore("return@withPermit")
        assertTrue("left for next time", cut.contains("deferredFeeds.incrementAndGet()"))
        assertTrue("its spinner stops", cut.contains("syncing = false"))
    }

    @Test
    fun `the advance download waits while a sync runs`() {
        assertTrue(waitsForSync(1))
        assertFalse(waitsForSync(0))
        val parser = source("manager/models/FullTextParser.kt")
        assertTrue(parser.contains("if (waitsForSync(syncsRunning.get())) return Result.retry()"))
        assertEquals(2, Regex("setBackoffCriteria\\(BackoffPolicy.LINEAR, FULL_TEXT_BACKOFF_MS").findAll(parser).count())
        val worker = source("manager/sync/FeedSyncer.kt")
        val doWork = worker.substringAfter("override suspend fun doWork(): Result {").substringBefore("\n    }\n")
        assertTrue(doWork.indexOf("syncsRunning.incrementAndGet()") < doWork.indexOf("sync()"))
        assertTrue(doWork.substringAfter("} finally {").contains("syncsRunning.decrementAndGet()"))
    }
}
