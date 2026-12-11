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
import com.saulhdev.feeder.manager.sync.greader.RECENT_MATCH_MAX_PER_FEED
import com.saulhdev.feeder.manager.sync.greader.RECENT_MATCH_METERED_ITEMS
import com.saulhdev.feeder.manager.sync.greader.RECENT_MATCH_MIN_PER_FEED
import com.saulhdev.feeder.manager.sync.greader.RECENT_MATCH_OVERLAP_MS
import com.saulhdev.feeder.manager.sync.greader.RECENT_MATCH_UNMETERED_FEEDS
import com.saulhdev.feeder.manager.sync.greader.RECENT_MATCH_UNMETERED_ITEMS
import com.saulhdev.feeder.manager.sync.greader.RECENT_MATCH_WINDOW_MS
import com.saulhdev.feeder.manager.sync.greader.accountSummary
import com.saulhdev.feeder.manager.sync.greader.planRecentMatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

private const val NOW = 1_800_000_000_000L
private const val HOUR = 60 * 60_000L

/**
 * GitHub #33: a reader with a hundred FreshRSS feeds, sixty of which Whisper
 * could not fetch, saw no read state from the server on their new articles.
 * The match read the whole reading list oldest first, on Wi-Fi only, and
 * never reached the newest. These ask each feed with new articles instead.
 */
class RecentMatchTest {

    private fun feed(n: Int, count: Int = 3, oldest: Long = NOW - HOUR) =
        UnmatchedFeed("https://feed$n.example.org/rss", count, oldest)

    private val everyFeed: (String) -> String? = { "feed/$it" }

    @Test
    fun `a feed the server does not carry is not asked`() {
        val asks = planRecentMatch(
            listOf(feed(1), feed(2), feed(3)),
            streamFor = { if (it.contains("feed2")) null else "feed/$it" },
            metered = false, now = NOW,
        )
        assertEquals(listOf("feed/https://feed1.example.org/rss", "feed/https://feed3.example.org/rss"), asks.map { it.stream })
    }

    @Test
    fun `each feed is asked for twice what is waiting, within limits`() {
        val asks = planRecentMatch(listOf(feed(1, count = 1), feed(2, count = 10), feed(3, count = 400)), everyFeed, false, NOW)
        assertEquals(listOf(RECENT_MATCH_MIN_PER_FEED, 25, RECENT_MATCH_MAX_PER_FEED), asks.map { it.limit })
    }

    @Test
    fun `asked from two hours before the oldest waiting, never more than two days back`() {
        val asks = planRecentMatch(listOf(feed(1, oldest = NOW - 5 * HOUR), feed(2, oldest = NOW - 47 * HOUR)), everyFeed, false, NOW)
        assertEquals(NOW - 5 * HOUR - RECENT_MATCH_OVERLAP_MS, asks[0].since)
        assertEquals(NOW - RECENT_MATCH_WINDOW_MS, asks[1].since)
    }

    @Test
    fun `on mobile data about a hundred items in all, newest feeds first`() {
        val asks = planRecentMatch((1..30).map { feed(it, count = 20) }, everyFeed, metered = true, now = NOW)
        assertTrue(asks.sumOf { it.limit } <= RECENT_MATCH_METERED_ITEMS)
        assertEquals("feed/https://feed1.example.org/rss", asks.first().stream)
        // 45 and 45, then the last 10 to a third feed.
        assertEquals(listOf(45, 45, 10), asks.map { it.limit })
    }

    @Test
    fun `on Wi-Fi at most forty feeds and a thousand items`() {
        val many = planRecentMatch((1..100).map { feed(it, count = 1) }, everyFeed, metered = false, now = NOW)
        assertEquals(RECENT_MATCH_UNMETERED_FEEDS, many.size)
        val big = planRecentMatch((1..39).map { feed(it, count = 100) }, everyFeed, metered = false, now = NOW)
        assertTrue(big.sumOf { it.limit } <= RECENT_MATCH_UNMETERED_ITEMS)
        assertEquals(RECENT_MATCH_UNMETERED_ITEMS / RECENT_MATCH_MAX_PER_FEED, big.size)
    }

    @Test
    fun `two feeds here that are one on the server are asked once`() {
        val asks = planRecentMatch(
            listOf(feed(1, count = 2, oldest = NOW - HOUR), feed(2, count = 3, oldest = NOW - 3 * HOUR)),
            streamFor = { "feed/same" }, metered = false, now = NOW,
        )
        assertEquals(1, asks.size)
        assertEquals(15, asks[0].limit)
        assertEquals(NOW - 3 * HOUR - RECENT_MATCH_OVERLAP_MS, asks[0].since)
    }

    @Test
    fun `nothing waiting asks nothing`() {
        assertTrue(planRecentMatch(emptyList(), everyFeed, metered = true, now = NOW).isEmpty())
    }

    @Test
    fun `the history says what the recent match read, in feeds`() {
        val line = accountSummary(
            AccountTally(recent = MatchStats(pages = 12, items = 140, bytes = null, finished = true, attached = 96)),
        )
        assertTrue(line, line.contains("recent match read 140 items in 12 feeds, 96 matched"))
    }

    @Test
    fun `the recent match runs before the full one, and is not held back by mobile data`() {
        val service = File("src/main/java/com/saulhdev/feeder/manager/sync/service/GoogleReaderService.kt").readText()
        assertTrue(service.indexOf("step(\"matching new\")") in 0 until service.indexOf("step(\"matching\")"))
        val body = service.substringAfter("private suspend fun matchRecent").substringBefore("private suspend fun queueNewlyMatched")
        assertTrue(body.contains("metered = !isUnmetered(context)"))
        assertTrue(!body.contains("waitingForWifi"))
    }

    @Test
    fun `the query reads only unmatched articles of feeds still here`() {
        val dao = File("src/main/java/com/saulhdev/feeder/data/db/dao/FeedArticleDao.kt").readText()
        val query = dao.substringBefore("suspend fun unmatchedFeedsSince").substringAfterLast("@Query(")
        assertTrue(query.contains("Article.remoteId IS NULL"))
        assertTrue(query.contains("Feeds.removedAt = 0"))
        assertTrue(query.contains("ORDER BY MAX(Article.firstSyncedTime) DESC"))
        // A phone off overnight fetched at nine what the server had at one.
        assertTrue(query.contains("Article.pubDateV2 < Article.firstSyncedTime"))
    }
}
