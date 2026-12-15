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
package com.saulhdev.feeder.manager.sync.greader

import com.saulhdev.feeder.data.db.models.UnmatchedFeed

/**
 * Matching what just arrived, feed by feed.
 *
 * The full match reads the server's whole reading list, oldest first, and
 * waits for Wi-Fi. With a hundred feeds, many of which Whisper could not
 * fetch itself, one reader's every run ended "more next time" with the
 * newest articles still unmatched, and on mobile data none were matched at
 * all: reads and filters set on the server never reached them (GitHub #33).
 *
 * Asking each feed that has new, unmatched articles here for just its newest
 * items reaches the articles the reader is about to see, skips the server's
 * feeds Whisper has nothing from, and is small enough for mobile data.
 */

/** How far back the targeted match looks: the articles a reader is about to see. */
const val RECENT_MATCH_WINDOW_MS = 48 * 60 * 60_000L

/**
 * Asked from a little before the oldest unmatched article, for a server that
 * dated it earlier.
 *
 * FreshRSS (checked on 1.31, Szept 724) reads `ot` as "fetched since, or read
 * or starred since": an older item whose state changed comes back too. It
 * sorts after the new ones and is cut by `n` first, and matching it does no
 * harm, so nothing here assumes every item is newer than `ot`.
 */
const val RECENT_MATCH_OVERLAP_MS = 2 * 60 * 60_000L

/** Items asked of one feed: twice what is waiting and a few more, within these. */
const val RECENT_MATCH_MIN_PER_FEED = 10
const val RECENT_MATCH_MAX_PER_FEED = 50

/** On mobile data: about a hundred items in all, about half a megabyte (5 KB an item on FreshRSS). */
const val RECENT_MATCH_METERED_ITEMS = 100

/** On Wi-Fi: forty feeds or a thousand items, whichever comes first. */
const val RECENT_MATCH_UNMETERED_FEEDS = 40
const val RECENT_MATCH_UNMETERED_ITEMS = 1000

/**
 * How long a feed asked by one run is not asked again by the next, unless
 * something new of it has arrived here since.
 *
 * A run on the charger stopped at eight minutes is tried again soon after,
 * and the retry asked the same forty feeds the same question: the server
 * had not fetched those articles yet, so they stayed unmatched, and every
 * retry spent its matching on them again (Szept 807). Half an hour gives the
 * server time to fetch them.
 */
const val RECENT_MATCH_REASK_MS = 30 * 60_000L

/** Whether a stream asked at [askedAt] is asked again now, its newest arrival here at [newest]. */
fun askAgain(askedAt: Long?, newest: Long, now: Long): Boolean =
    askedAt == null || now - askedAt !in 0 until RECENT_MATCH_REASK_MS || newest > askedAt

/** One feed's newest items, asked of its stream on the server. */
data class RecentAsk(val stream: String, val since: Long, val limit: Int)

/**
 * Which feeds to ask, and for how much.
 *
 * [feeds] come newest first (see FeedArticleDao.unmatchedFeedsSince); a feed
 * with no stream on the server ([streamFor] null) is skipped, since it has
 * nothing to match. Two feeds here that are one on the server are asked once.
 */
fun planRecentMatch(
    feeds: List<UnmatchedFeed>,
    streamFor: (String) -> String?,
    metered: Boolean,
    now: Long,
    /** When each stream was last asked; see [askAgain]. */
    askedAt: Map<String, Long> = emptyMap(),
): List<RecentAsk> {
    val merged = LinkedHashMap<String, Pair<Int, Long>>()
    val newestOf = HashMap<String, Long>()
    for (feed in feeds) {
        val stream = streamFor(feed.url) ?: continue
        val (count, oldest) = merged[stream] ?: (0 to Long.MAX_VALUE)
        merged[stream] = (count + feed.count) to minOf(oldest, feed.oldest)
        newestOf[stream] = maxOf(newestOf[stream] ?: 0L, feed.newest)
    }
    merged.keys.retainAll { askAgain(askedAt[it], newestOf.getValue(it), now) }
    val maxFeeds = if (metered) Int.MAX_VALUE else RECENT_MATCH_UNMETERED_FEEDS
    var budget = if (metered) RECENT_MATCH_METERED_ITEMS else RECENT_MATCH_UNMETERED_ITEMS
    val floor = now - RECENT_MATCH_WINDOW_MS
    val asks = mutableListOf<RecentAsk>()
    for ((stream, value) in merged) {
        if (asks.size >= maxFeeds || budget < RECENT_MATCH_MIN_PER_FEED) break
        val (count, oldest) = value
        val wanted = (count * 2 + 5).coerceIn(RECENT_MATCH_MIN_PER_FEED, RECENT_MATCH_MAX_PER_FEED)
        val limit = minOf(wanted, budget)
        budget -= limit
        asks += RecentAsk(stream, maxOf(oldest - RECENT_MATCH_OVERLAP_MS, floor), limit)
    }
    return asks
}

/**
 * Whether the full match has anything left to do once the targeted one has
 * run (Szept 739).
 *
 * The full match exists to give articles here their server ids. When none in
 * its window is still without one, in a feed the server carries, it would
 * only read the server's whole reading list to match nothing: 2,000 items and
 * 3 MB on every Wi-Fi sync on the test server, all from feeds Whisper has
 * nothing of. Articles of feeds the server lacks can never match, so they
 * don't count. With no streams known (the subscriptions step failed), it runs
 * as before rather than guess.
 */
fun fullMatchNeeded(unmatched: List<UnmatchedFeed>, streamsKnown: Boolean, streamFor: (String) -> String?): Boolean =
    !streamsKnown || unmatched.any { streamFor(it.url) != null }
