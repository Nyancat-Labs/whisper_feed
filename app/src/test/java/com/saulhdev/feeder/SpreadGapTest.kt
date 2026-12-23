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

import com.saulhdev.feeder.data.db.models.Article
import com.saulhdev.feeder.data.db.models.Feed
import com.saulhdev.feeder.data.db.models.FeedItem
import com.saulhdev.feeder.viewmodels.SPREAD_MAX_GAP_MS
import com.saulhdev.feeder.viewmodels.spreadSources
import org.junit.Assert.assertEquals
import org.junit.Test
import java.net.URL
import kotlin.time.Instant

private const val NOW = 1_800_000_000_000L
private const val HOUR = 60 * 60_000L
private var n = 0

private fun item(source: String, hoursAgo: Long) = FeedItem(
    article = Article(
        uuid = "s${n++}",
        title = "$source $hoursAgo",
        description = "A summary.",
        primarySortTime = Instant.fromEpochMilliseconds(NOW - hoursAgo * HOUR),
    ),
    feed = Feed(id = source.hashCode().toLong(), title = source, url = URL("https://${source.lowercase()}.example/feed")),
)

private fun hours(items: List<FeedItem>) = items.map { (NOW - it.timeMillis) / HOUR }

/**
 * Szept 748: at the tail of All, with sources muted, a 3-day-old card sat
 * below 6-day-old ones. spreadSources held back a fourth article in a row
 * from one source and, with nothing left to place it before, put it last.
 */
class SpreadGapTest {

    @Test
    fun `a held-back article is not put after one days older`() {
        // Four from A around three days ago, then B's from six days ago.
        val feed = listOf(item("A", 70), item("A", 71), item("A", 72), item("A", 73), item("B", 144), item("B", 145))
        val old = spreadSources(feed)
        assertEquals(listOf(70L, 71L, 72L, 144L, 145L, 73L), hours(old))  // the bug, without a limit
        val out = spreadSources(feed, maxGapMs = SPREAD_MAX_GAP_MS)
        assertEquals(listOf(70L, 71L, 72L, 73L, 144L, 145L), hours(out))
    }

    @Test
    fun `within the limit a run is still broken up`() {
        val feed = listOf(item("A", 1), item("A", 1), item("A", 1), item("A", 2), item("B", 3), item("B", 3))
        val out = spreadSources(feed, maxGapMs = SPREAD_MAX_GAP_MS)
        assertEquals(listOf("A", "A", "A", "B", "B", "A"), out.map { it.feedTitle })
    }

    @Test
    fun `nothing is lost`() {
        val feed = (0 until 40).map { item(if (it % 7 == 0) "B" else "A", it * 5L) }
        val out = spreadSources(feed, maxGapMs = SPREAD_MAX_GAP_MS)
        assertEquals(feed.map { it.article.uuid }.sorted(), out.map { it.article.uuid }.sorted())
    }

    /** Szept 851: fourteen Wired cards in one block at the bottom of the feed. */
    @Test
    fun `a long run held back to the end is dealt out among the last cards`() {
        val feed = (0 until 17).map { item("Wired", 10) } + (0 until 8).map { item("ScreenRant", 11L + it % 3) }
        val out = spreadSources(feed, maxGapMs = SPREAD_MAX_GAP_MS)
        assertEquals(feed.map { it.id }.sorted(), out.map { it.id }.sorted())
        var run = 0
        val longest = out.mapIndexed { i, it -> run = if (i > 0 && out[i - 1].sourceId == it.sourceId) run + 1 else 1; run }.max()
        assertEquals(3, longest)
        // The order within each source is untouched.
        for (source in listOf("Wired", "ScreenRant"))
            assertEquals(feed.filter { it.feedTitle == source }.map { it.id }, out.filter { it.feedTitle == source }.map { it.id })
    }

    @Test
    fun `with nothing to put between them, they stay together`() {
        val feed = (0 until 12).map { item("Wired", 10) }
        assertEquals(feed.map { it.id }, spreadSources(feed, maxGapMs = SPREAD_MAX_GAP_MS).map { it.id })
    }
}
