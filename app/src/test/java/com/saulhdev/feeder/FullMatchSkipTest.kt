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
import com.saulhdev.feeder.manager.sync.greader.AccountTally
import com.saulhdev.feeder.manager.sync.greader.MatchStats
import com.saulhdev.feeder.manager.sync.greader.accountSummary
import com.saulhdev.feeder.manager.sync.greader.fullMatchNeeded
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Szept 739: after the targeted match, the full match read 2,000 items and
 * 3 MB on every Wi-Fi sync and matched none, because nothing here was left
 * waiting for it. It now runs only when something is.
 */
class FullMatchSkipTest {

    private fun feed(n: Int) = UnmatchedFeed("https://feed$n.example.org/rss", 2, 0L)
    private val carried: (String) -> String? = { if (it.contains("feed1")) "feed/1" else null }

    @Test
    fun `nothing unmatched skips it`() {
        assertFalse(fullMatchNeeded(emptyList(), streamsKnown = true, streamFor = carried))
    }

    @Test
    fun `only feeds the server lacks skips it, since they can never match`() {
        assertFalse(fullMatchNeeded(listOf(feed(2), feed(3)), streamsKnown = true, streamFor = carried))
    }

    @Test
    fun `an unmatched article in a feed the server carries runs it`() {
        assertTrue(fullMatchNeeded(listOf(feed(2), feed(1)), streamsKnown = true, streamFor = carried))
    }

    @Test
    fun `with no streams known it runs as before`() {
        assertTrue(fullMatchNeeded(emptyList(), streamsKnown = false, streamFor = { null }))
    }

    @Test
    fun `the history says it was skipped, not that it read nothing`() {
        val line = accountSummary(
            AccountTally(match = MatchStats(pages = 0, items = 0, bytes = 0, finished = true, nothingWaiting = true)),
        )
        assertTrue(line, line.contains("nothing, all matched"))
        assertFalse(line, line.contains("more next time"))
    }

    @Test
    fun `the skip comes after the Wi-Fi check and moves the match on`() {
        val body = File("src/main/java/com/saulhdev/feeder/manager/sync/service/GoogleReaderService.kt").readText()
            .substringAfter("private suspend fun mapRemoteIds").substringBefore("private suspend fun matchRecent")
        val wifi = body.indexOf("waitingForWifi = true")
        val skip = body.indexOf("fullMatchNeeded(")
        assertTrue(wifi in 0 until skip)
        // Skipped counts as finished, so the one end-time write moves it on.
        assertTrue(body.contains("var finished = nothingWaiting"))
        assertTrue(body.contains("while (pages < maxPages) {\n            if (nothingWaiting) break"))
        assertTrue(body.contains("nothingWaiting = nothingWaiting,"))
    }
}
