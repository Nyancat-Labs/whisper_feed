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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import com.saulhdev.feeder.data.db.models.FeedItem
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt

/** Where one list stands: in the column, and in the grid that Mosaic and wide screens use instead. */
@Stable
class FeedScroll(val list: LazyListState, val grid: LazyStaggeredGridState) {
    val isMoving: Boolean get() = list.isScrollInProgress || grid.isScrollInProgress

    /** How much of the first card is above the top, as a share of its height; null where nothing is drawn. */
    internal fun share(inGrid: Boolean): Float? {
        val height = heightOf(inGrid, if (inGrid) grid.firstVisibleItemIndex else list.firstVisibleItemIndex) ?: return null
        return (if (inGrid) grid.firstVisibleItemScrollOffset else list.firstVisibleItemScrollOffset) / height.toFloat()
    }

    private fun heightOf(inGrid: Boolean, index: Int): Int? =
        (if (inGrid) grid.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }?.size?.height
        else list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }?.size)?.takeIf { it > 0 }

    /**
     * Once the card at [index] is drawn at the top, [share] of it goes above:
     * a card is not as high in the one container as in the other, so pixels
     * don't carry over (Szept 1092). Not if the page has moved since.
     */
    internal suspend fun leaveAbove(inGrid: Boolean, index: Int, share: Float) {
        val height = withTimeoutOrNull(CARD_WAIT_MS) { snapshotFlow { heightOf(inGrid, index) }.filterNotNull().first() } ?: return
        val offset = (share * height).roundToInt()
        if (inGrid) {
            if (grid.firstVisibleItemIndex == index && grid.firstVisibleItemScrollOffset == 0) grid.requestScrollToItem(index, offset)
        } else if (list.firstVisibleItemIndex == index && list.firstVisibleItemScrollOffset == 0) list.requestScrollToItem(index, offset)
    }
}

/** Past this the card isn't coming: another list is on screen. */
private const val CARD_WAIT_MS = 1_000L

/** [FeedScroll.share] as it was when the screen went away, for the turn that made it go. */
private class LeftShare(var restored: Float = 0f) {
    var now: () -> Float? = { null }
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
    val shares = listOf(feed, source, search).map { place ->
        rememberSaveable(saver = Saver({ it.now() ?: it.restored }, { LeftShare(it) })) { LeftShare() }
            .also { left -> left.now = { place.share(wasGrid) } }
    }
    val scope = rememberCoroutineScope()
    SideEffect {
        if (wasGrid == isGrid) return@SideEffect
        wasGrid = isGrid
        listOf(feed, source, search).forEachIndexed { i, place ->
            // Nothing is drawn yet where the turn has started the page anew.
            val share = place.share(!isGrid) ?: shares[i].restored
            val index = if (isGrid) place.list.firstVisibleItemIndex else place.grid.firstVisibleItemIndex
            if (isGrid) place.grid.requestScrollToItem(index) else place.list.requestScrollToItem(index)
            if (share > 0f) scope.launch { place.leaveAbove(isGrid, index, share) }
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

/**
 * With "Hide", the articles read go all at once, while the reader is away.
 * Then the page stands on the article that was at its top or, if that one has
 * gone, on the first after it that is still there (Szept 1073).
 *
 * The list by itself holds on to a card that was on screen, if one is left.
 * With all of them read it keeps the number of the first instead, which is as
 * many articles further on as went above it. It does so too after Android has
 * closed Whisper in the background, when all it has saved is that number, so
 * the articles are saved here as well.
 */
@Composable
fun KeepPlaceAsReadGo(
    articles: List<FeedItem>,
    isGrid: Boolean,
    place: FeedScroll,
    breaks: List<DayBreak> = emptyList(),
    /** Off while another list is on screen. */
    enabled: Boolean = true,
    /** See ArticleRepository.lastLetGo. */
    letGo: () -> Set<String> = { emptySet() },
) {
    val drawn = remember { DrawnFeed(articles, breaks) }
    val grid by rememberUpdatedState(isGrid)
    val saved = LocalSaveableStateRegistry.current
    val restored = remember {
        @Suppress("UNCHECKED_CAST")
        arrayOf(saved?.consumeRestored(PLACE_KEY) as? ArrayList<String>)
    }
    DisposableEffect(saved) {
        val entry = saved?.registerProvider(PLACE_KEY) {
            // Not back in place yet: what was to be restored still is.
            restored[0] ?: place.top(grid, drawn)?.let { top ->
                val from = drawn.articles.subList(top.position, minOf(top.position + PLACE_SAVED, drawn.articles.size))
                ArrayList(listOf("${top.above} ${top.offset}") + from.map { it.id })
            }
        }
        onDispose { entry?.unregister() }
    }
    SideEffect {
        val old = drawn.articles
        // As it was drawn last, with the old articles.
        val top = if (enabled && old !== articles) place.top(isGrid, drawn) else null
        drawn.articles = articles
        drawn.breaks = breaks
        if (!enabled || articles.isEmpty()) return@SideEffect
        val back = restored[0]
        if (back != null) {
            restored[0] = null
            val ids = back.drop(1)
            val id = ids.firstOrNull { id -> articles.any { it.id == id } } ?: return@SideEffect
            val (above, offset) = back[0].split(' ').map(String::toInt)
            place.standOn(isGrid, feedListIndex(articles.indexOfFirst { it.id == id }, breaks) + above, if (id == ids[0]) offset else 0)
        } else if (top != null) {
            val next = placeOnceReadGone(old, articles, top.position, letGo()) ?: return@SideEffect
            val same = articles[next].id == old[top.position].id
            place.standOn(isGrid, feedListIndex(next, breaks) + top.above, if (same) top.offset else 0)
        }
    }
}

/** What the list on screen was made from. */
private class DrawnFeed(var articles: List<FeedItem>, var breaks: List<DayBreak>)

/**
 * The first article on screen: its [position] among the articles, how many
 * items the page has [above] them besides the header, and the scroll offset
 * that puts it where it is.
 */
private class TopArticle(val position: Int, val above: Int, val offset: Int)

/** Null at the header, where the page stays by itself. */
private fun FeedScroll.top(isGrid: Boolean, drawn: DrawnFeed): TopArticle? {
    if ((if (isGrid) grid.firstVisibleItemIndex else list.firstVisibleItemIndex) == 0) return null
    val seen = if (isGrid) grid.layoutInfo.visibleItemsInfo.map { Triple(it.index, it.key, it.offset.y) }
    else list.layoutInfo.visibleItemsInfo.map { Triple(it.index, it.key, it.offset) }
    val positions = HashMap<Any, Int>(drawn.articles.size * 2)
    drawn.articles.forEachIndexed { i, item -> positions[item.id] = i }
    val (index, key, top) = seen.firstOrNull { it.second in positions } ?: return null
    val position = positions.getValue(key)
    return TopArticle(position, index - feedListIndex(position, drawn.breaks), -top)
}

private fun FeedScroll.standOn(isGrid: Boolean, index: Int, offset: Int) =
    if (isGrid) grid.requestScrollToItem(index, offset) else list.requestScrollToItem(index, offset)

private const val PLACE_KEY = "feed place"

/** How many articles from the top of the screen on are saved: enough for one to be unread. */
private const val PLACE_SAVED = 60

/**
 * Where in [now] the list belongs that stood at [stood] in [before], or null
 * for leaving it alone: nothing went up to there, or something that wasn't
 * read did, and then this is another list and not the same one tidied.
 * [letGo]: those that went as read, which the list may not have drawn as such.
 */
internal fun placeOnceReadGone(before: List<FeedItem>, now: List<FeedItem>, stood: Int, letGo: Set<String>): Int? {
    if (now.isEmpty() || stood !in before.indices) return null
    val places = HashMap<String, Int>(now.size * 2)
    now.forEachIndexed { i, item -> places[item.id] = i }
    val gone = before.subList(0, stood + 1).filter { it.id !in places }
    if (gone.isEmpty() || gone.any { it.article.readAt == 0L && it.id !in letGo }) return null
    for (i in stood until before.size) places[before[i].id]?.let { return it }
    return now.lastIndex
}
