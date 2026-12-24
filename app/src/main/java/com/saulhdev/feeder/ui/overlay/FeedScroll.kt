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
package com.saulhdev.feeder.ui.overlay

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/** Where one list stands: in the column, and in the grid that Mosaic and wide screens use instead. */
@Stable
class FeedScroll(val list: LazyListState, val grid: LazyStaggeredGridState) {
    val isMoving: Boolean get() = list.isScrollInProgress || grid.isScrollInProgress
}

/**
 * The feed, one source's articles, a search and Saved, each with a place of
 * its own.
 *
 * They shared one, so each opened where another had been left: Saved forty
 * cards down, a search below its best results, and the feed at the top after
 * either (Szept 1002).
 */
@Stable
class FeedScrolls(
    val feed: FeedScroll,
    val source: FeedScroll,
    val search: FeedScroll,
    val saved: FeedScroll,
) {
    val isMoving: Boolean get() = feed.isMoving || source.isMoving || search.isMoving || saved.isMoving

    /** The place of the list on screen: [source] and [query] are what it was made for. */
    fun of(saved: Boolean, source: String?, query: String): FeedScroll = when {
        !saved && source != null -> this.source
        query.isNotEmpty() -> search
        saved -> this.saved
        else -> feed
    }
}

/**
 * [isGrid]: which container the feed uses now. When that changes, because the
 * screen turned or an article opened beside the feed, the places go along to
 * the other one. Only then: done on every visit, it put the feed back where
 * the other container had last been.
 */
@Composable
fun rememberFeedScrolls(isGrid: Boolean): FeedScrolls {
    val feed = rememberFeedScroll()
    val source = rememberFeedScroll()
    val search = rememberFeedScroll()
    val saved = rememberFeedScroll()
    var wasGrid by rememberSaveable { mutableStateOf(isGrid) }
    SideEffect {
        if (wasGrid == isGrid) return@SideEffect
        wasGrid = isGrid
        for (place in listOf(feed, source, search)) {
            if (isGrid) place.grid.requestScrollToItem(place.list.firstVisibleItemIndex)
            else place.list.requestScrollToItem(place.grid.firstVisibleItemIndex)
        }
    }
    return remember(feed, source, search, saved) { FeedScrolls(feed, source, search, saved) }
}

@Composable
private fun rememberFeedScroll(): FeedScroll {
    val list = rememberLazyListState()
    val grid = rememberLazyStaggeredGridState()
    return remember(list, grid) { FeedScroll(list, grid) }
}

/**
 * Starts each search, and each source's articles, at the top. The same one is
 * left where it was when it comes back: after an article, or a turn of the
 * screen. [saved], [source] and [query] as for [FeedScrolls.of]; [typed] is
 * what the search field holds. While that is not empty and [query] is, a
 * source has been opened from the results, and they are left as they were for
 * the way back.
 *
 * Read later narrowed to one [category] is a list of its own too, and so is
 * all of it again.
 */
@Composable
fun StartListsAtTop(
    scrolls: FeedScrolls,
    saved: Boolean,
    source: String?,
    query: String,
    typed: String,
    category: Set<String> = emptySet(),
) {
    StartAtTop(scrolls.source, source.orEmpty())
    StartAtTop(scrolls.saved, if (saved) "of $category" else null)
    StartAtTop(scrolls.search, if (query.isNotEmpty()) "$saved $query" else "".takeIf { typed.isBlank() })
}

/** [shown]: empty while something else is on screen, null to leave things be. */
@Composable
private fun StartAtTop(place: FeedScroll, shown: String?) {
    var started by rememberSaveable { mutableStateOf("") }
    SideEffect {
        if (shown == null || shown == started) return@SideEffect
        started = shown
        if (shown.isEmpty()) return@SideEffect
        place.list.requestScrollToItem(0)
        place.grid.requestScrollToItem(0)
    }
}
