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
import androidx.test.core.app.ApplicationProvider
import com.saulhdev.feeder.manager.sync.greader.GoogleReaderState
import com.saulhdev.feeder.manager.sync.greader.SERVER_READ_OVERLAP_MS
import com.saulhdev.feeder.manager.sync.greader.ServerArticle
import com.saulhdev.feeder.manager.sync.greader.ServerFill
import com.saulhdev.feeder.manager.sync.greader.readReached
import com.saulhdev.feeder.manager.sync.greader.serverFillSummary
import com.saulhdev.feeder.manager.sync.greader.serverReadFrom
import com.saulhdev.feeder.manager.sync.greader.serverReadPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Szept 966: on mobile data a read of the server ran out of its 3 minutes,
 * began the same page again at the next sync, and brought 0 new. One that is
 * cut off now goes on from where it stopped.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ServerReadResumeTest {

    private val now = 100L * 24 * 60 * 60_000
    private fun taken(ms: Long?) = ServerArticle(id = "$ms", crawlTimeMsec = ms?.toString())

    @Test
    fun `a read that was cut off goes on from where it stopped`() {
        val last = now - 60 * 60_000
        // Even inside the hour read again for late arrivals.
        assertEquals(last - 20_000, serverReadFrom(last, now, 7, resume = last - 20_000))
        assertEquals(last - SERVER_READ_OVERLAP_MS, serverReadFrom(last, now, 7, resume = 0L))
        val week = now - 7L * 24 * 60 * 60_000
        assertEquals(week, serverReadFrom(last, now, 7, resume = week - 5))
    }

    @Test
    fun `how far it got never goes back`() {
        assertEquals(900L, readReached(500L, listOf(taken(700), taken(900), taken(null))))
        // FreshRSS also sends older ones first; a part of only those.
        assertEquals(500L, readReached(500L, listOf(taken(100), taken(200))))
        assertEquals(500L, readReached(500L, emptyList()))
    }

    @Test
    fun `what it got to is kept until a read finishes`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        GoogleReaderState.setServerReadDone(app, 1_000L)
        GoogleReaderState.setServerReadResume(app, 1_500L)
        assertEquals(1_500L, GoogleReaderState.serverReadResume(app))
        assertEquals(1_000L, GoogleReaderState.serverReadSince(app))
        GoogleReaderState.setServerReadDone(app, 2_000L)
        assertEquals(0L, GoogleReaderState.serverReadResume(app))
        assertEquals(2_000L, GoogleReaderState.serverReadSince(app))
    }

    @Test
    fun `smaller pages on mobile data`() {
        assertEquals(200, serverReadPage(unmetered = true))
        assertEquals(50, serverReadPage(unmetered = false))
    }

    @Test
    fun `the history splits downloading from saving`() {
        val line = serverFillSummary(ServerFill(feeds = 52, newArticles = 0, stoppedEarly = true, whole = true,
            pages = 3, items = 150, bytes = 900_000, downloadMs = 170_000, slowestPageMs = 80_000, storeMs = 9_000))
        assertTrue(line, line.contains("rest next time (150 items in 3 pages, "))
        assertTrue(line, Regex("downloading \\S+.*, slowest page \\S+.*, saving \\S+").containsMatchIn(line))
        // The feeds the phone couldn't fetch are read one by one, without these.
        assertTrue(!serverFillSummary(ServerFill(3, 1)).contains("downloading"))
    }

    @Test
    fun `every run finishes its first part, and notes each`() {
        val read = File("src/main/java/com/saulhdev/feeder/manager/sync/service/GoogleReaderService.kt").readText()
            .substringAfter("private suspend fun readFromServer(").substringBefore("/** ")
        assertTrue(read.contains("if (parts > 0 && System.currentTimeMillis() > stopAt) { cutShort = true; break@parts }"))
        assertTrue(read.indexOf("parts++") < read.indexOf("GoogleReaderState.setServerReadResume(context, reached)"))
    }
}
