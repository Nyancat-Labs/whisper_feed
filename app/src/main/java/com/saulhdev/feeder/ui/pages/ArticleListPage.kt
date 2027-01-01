/*
 * This file is part of Neo Feed
 * Copyright (c) 2025   Saul Henriquez <henriquez.saul@gmail.com>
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

package com.saulhdev.feeder.ui.pages

import com.saulhdev.feeder.ui.components.KeepTyped
import com.saulhdev.feeder.ui.components.letGoOfKeyboardOnScroll
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.BuildConfig
import com.saulhdev.feeder.ui.components.WHATS_NEW_FOR
import com.saulhdev.feeder.ui.components.WhatsNewItem
import com.saulhdev.feeder.ui.components.showWhatsNew
import com.saulhdev.feeder.ui.components.rememberScrollingUp
import androidx.compose.runtime.saveable.rememberSaveable
import com.saulhdev.feeder.ui.components.FeedSnackbarHost
import com.saulhdev.feeder.ui.components.rememberDetailVisit
import com.saulhdev.feeder.ui.components.sayIfOffline
import com.saulhdev.feeder.ui.components.NeedsSignInCard
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import com.saulhdev.feeder.ui.components.BrandTitle
import com.saulhdev.feeder.ui.overlay.feedColumns
import com.saulhdev.feeder.data.entity.SORT_CHRONOLOGICAL
import com.saulhdev.feeder.ui.overlay.feedSegments
import com.saulhdev.feeder.ui.overlay.feedDayBreaks
import com.saulhdev.feeder.ui.overlay.dayHeadingKey
import com.saulhdev.feeder.ui.overlay.DayHeading
import com.saulhdev.feeder.ui.overlay.leadSpansRow
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation.NavigableListDetailPaneScaffold
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.width
import androidx.compose.ui.res.painterResource
import com.saulhdev.feeder.NeoApp
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import com.saulhdev.feeder.R
import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.data.db.models.FeedItem
import com.saulhdev.feeder.utils.extensions.koinNeoViewModel
import com.saulhdev.feeder.utils.newSinceSeen
import com.saulhdev.feeder.ui.overlay.FeedEndReturn
import com.saulhdev.feeder.utils.extensions.openOutside
import com.saulhdev.feeder.manager.sync.SyncRestClient
import com.saulhdev.feeder.ui.components.HeaderToggleAction
import com.saulhdev.feeder.ui.components.OverflowMenu
import com.saulhdev.feeder.ui.components.PullToRefreshStaggeredGrid
import com.saulhdev.feeder.ui.components.PullToRefreshLazyColumn
import com.saulhdev.feeder.ui.icons.Phosphor
import com.saulhdev.feeder.ui.icons.phosphor.ArrowCounterClockwise
import com.saulhdev.feeder.ui.icons.phosphor.CaretUp
import com.saulhdev.feeder.ui.icons.phosphor.SlidersHorizontalFill
import com.saulhdev.feeder.ui.icons.phosphor.SlidersHorizontal
import com.saulhdev.feeder.ui.icons.phosphor.GearSix
import com.saulhdev.feeder.ui.icons.phosphor.Graph
import com.saulhdev.feeder.ui.icons.phosphor.Power
import com.saulhdev.feeder.ui.navigation.LocalNavController
import com.saulhdev.feeder.ui.navigation.NavRoute
import com.saulhdev.feeder.viewmodels.ArticleListViewModel
import com.saulhdev.feeder.viewmodels.cardOf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.saulhdev.feeder.data.repository.SourcesRepository
import com.saulhdev.feeder.utils.extensions.safeShareIntent
import androidx.compose.foundation.gestures.animateScrollBy
import com.saulhdev.feeder.ui.overlay.feedLayoutIsGrid
import com.saulhdev.feeder.utils.VolumeScroll
import com.saulhdev.feeder.ui.overlay.FeedEmphasis
import com.saulhdev.feeder.ui.overlay.TrackReading
import com.saulhdev.feeder.ui.overlay.rememberDimRead
import com.saulhdev.feeder.ui.overlay.rememberShowSummaries
import com.saulhdev.feeder.ui.overlay.rememberSkippedSources
import com.saulhdev.feeder.ui.theme.reducedMotion
import com.saulhdev.feeder.ui.overlay.feedItems
import com.saulhdev.feeder.ui.overlay.rememberFeedFrame
import com.saulhdev.feeder.ui.overlay.feedContentType
import com.saulhdev.feeder.ui.overlay.ActiveFilterBar
import com.saulhdev.feeder.ui.overlay.AnchorFeedOnFocusChange
import com.saulhdev.feeder.ui.overlay.FeedSurface
import com.saulhdev.feeder.ui.overlay.SyncFeedPlace
import com.saulhdev.feeder.ui.overlay.KeepPlaceAsReadGo
import com.saulhdev.feeder.ui.overlay.FEED_HEADER_KEY
import com.saulhdev.feeder.ui.overlay.rememberFeedEndSpace
import com.saulhdev.feeder.ui.overlay.feedEnd
import com.saulhdev.feeder.utils.BrowserReadTimer
import com.saulhdev.feeder.ui.overlay.FeedArticleItem
import com.saulhdev.feeder.ui.overlay.GlanceRow
import com.saulhdev.feeder.ui.overlay.SyncFreshnessLine
import com.saulhdev.feeder.ui.overlay.SyncFreshnessText
import com.saulhdev.feeder.ui.overlay.firstSegmentHasHeading
import com.saulhdev.feeder.ui.overlay.CategoryChipRow
import kotlinx.coroutines.Dispatchers
import androidx.lifecycle.compose.LifecycleResumeEffect
import org.koin.compose.koinInject
import com.saulhdev.feeder.ui.components.FeedSearchBar
import com.saulhdev.feeder.ui.components.rememberSearchFocus
import com.saulhdev.feeder.ui.components.SourceFilterBar
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import com.saulhdev.feeder.ui.overlay.LocalFocusSource
import com.saulhdev.feeder.ui.overlay.StartListsAtTop
import com.saulhdev.feeder.ui.overlay.rememberFeedScrolls
import com.saulhdev.feeder.ui.components.HeaderAction
import com.saulhdev.feeder.ui.icons.phosphor.MagnifyingGlass
import com.saulhdev.feeder.ui.components.FeedEmptyReason
import com.saulhdev.feeder.ui.components.BookmarksEmptyState
import com.saulhdev.feeder.ui.components.EmptyFeedPage
import com.saulhdev.feeder.ui.components.FeedEmptyState
import com.saulhdev.feeder.ui.components.SearchEmptyState
import com.saulhdev.feeder.ui.onboarding.ProvideTourTargets
import com.saulhdev.feeder.ui.onboarding.TourOverlay
import com.saulhdev.feeder.ui.onboarding.TourTarget
import com.saulhdev.feeder.ui.onboarding.tourTarget
import androidx.compose.foundation.layout.Box
import com.saulhdev.feeder.data.content.asState

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalCoroutinesApi::class,
    ExperimentalMaterial3AdaptiveApi::class,
)
@Composable
fun ArticleListPage(
    prefs: FeedPreferences = koinInject(),
    syncClient: SyncRestClient = koinInject(),
    sourcesRepo: SourcesRepository = koinInject(),
    glanceHolder: com.saulhdev.feeder.manager.glance.GlanceStateHolder = koinInject(),
    viewModel: ArticleListViewModel = koinNeoViewModel(),
) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val scope = rememberCoroutineScope()
    // On the way back from another app too: the day may have changed.
    LifecycleResumeEffect(Unit) {
        glanceHolder.refreshIfStale()
        onPauseOrDispose { }
    }
    // Starts, and closes, hidden. With no peek height, Material 3 1.5 gives
    // the sheet no "partly open" position, but the default state still began
    // there and closing still asked for it: the app crashed on a back gesture
    // over the feed (owner's Pixel, 25 October).
    val scaffoldState = rememberBottomSheetScaffoldState(
        bottomSheetState = rememberStandardBottomSheetState(
            initialValue = SheetValue.Hidden,
            skipHiddenState = false,
        )
    )
    val paneNavigator = rememberListDetailPaneScaffoldNavigator<Any>()
    val detailVisit = rememberDetailVisit(paneNavigator)
    val articleId = remember { mutableStateOf("") }

    val state by viewModel.articleListState.collectAsState()
    // Collected once rather than read inside onClick. getValue() is a
    // runBlocking DataStore read, so reading it there blocked the main thread
    // on every article tap - the one moment the UI most has to stay responsive.
    val openMode by prefs.articleOpenMode.asState()
    val bookmarked by viewModel.bookmarksState.collectAsState()
    // The value it has at once: a moment in the usual layout first counted as
    // a change of container, and moved the feed.
    val layout by prefs.feedLayout.asState()
    KeepTyped({ viewModel.searchQuery.value }, viewModel::setSearchQuery)
    val searchQuery by viewModel.searchQuery.collectAsState()
    val focusedSource by viewModel.focusedSource.collectAsState()
    val focusAnchor by viewModel.focusAnchor.collectAsState()
    // Resolved from the articles on screen rather than fetched: the feed is
    // already filtered to this source, so its first card carries the name and
    // the icon the bar needs, and a second query for what is already in hand
    // would be a second query.
    val focusedFeed = remember(focusedSource, state.articles, bookmarked.bookmarkedArticles) {
        cardOf(focusedSource, state, bookmarked)
    }
    // Saveable, as everything here that a fold must not lose (review 65):
    // folding or unfolding rebuilds the screen, and a plain remember came
    // back closed while the query, kept in the view model, still filtered
    // the feed, with no search field to say so or to clear it.
    var searching by rememberSaveable { mutableStateOf(false) }
    val searchFocus = rememberSearchFocus(searching)

    // The same offer the overlay feed makes: hiding a source is one tap from a
    // menu, so the way back is shown where the article disappeared from.
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val waitsText = stringResource(R.string.sync_waits_for_network)
    val syncAll: suspend () -> Unit = {
        syncClient.syncAllFeeds()
        snackbarHostState.sayIfOffline(context, waitsText)
    }
    val hiddenSource by viewModel.recentlyHidden.collectAsState()
    val undoLabel = stringResource(R.string.action_undo)
    LaunchedEffect(hiddenSource) {
        val item = hiddenSource ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = resources.getString(R.string.source_hidden, item.feedTitle),
            actionLabel = undoLabel,
            withDismissAction = true,
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) viewModel.undoHideSource()
        else viewModel.forgetHiddenSource()
    }

    // "Not interested", offered back the same way. Short: the reader has just
    // done it on purpose, and Dismissed today keeps it for the rest of the day.
    val dismissed by viewModel.recentlyDismissed.collectAsState()
    LaunchedEffect(dismissed) {
        dismissed ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = resources.getString(R.string.not_interested_done),
            actionLabel = undoLabel,
            duration = SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) viewModel.undoNotInterested()
        else viewModel.forgetDismissed()
    }

    // Articles marked read without the reader pressing anything - by scrolling
    // past them, or by marking the lot from Settings - are offered back. An
    // article they opened is not: they know they opened it.
    val undoableReads by viewModel.undoableReads.collectAsState()
    // The one offer, whoever marked them. Mark as read calls it at once; a run
    // of scroll marks calls it once the run has settled.
    val offerReadsBack: suspend (Int) -> Unit = { count ->
        val result = snackbarHostState.showSnackbar(
            message = resources.getQuantityString(R.plurals.articles_marked_read, count, count),
            actionLabel = undoLabel,
            withDismissAction = true,
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) viewModel.undoReads()
        else viewModel.forgetUndoableReads()
    }
    LaunchedEffect(undoableReads.size) {
        val count = undoableReads.size
        if (count < UNDO_MIN_COUNT) return@LaunchedEffect
        // A batch arrives one article at a time while scrolling, so wait for
        // the run to finish rather than replacing the snackbar on every mark.
        delay(UNDO_SETTLE_MS)
        if (viewModel.undoableReads.value.size != count) return@LaunchedEffect
        offerReadsBack(count)
    }

    var showBookmarks by rememberSaveable { mutableStateOf(false) }
    // True until DataStore says otherwise, so neither the welcome nor the tour
    // flashes over the feed for a frame on every launch of an app that has
    // already shown both.
    val onboardingSeen by prefs.onboardingSeen.get().collectAsState(initial = true)
    // Until read, as if closed: no card flashing up before the real value.
    val whatsNewSeen by prefs.whatsNewSeen.get().collectAsState(initial = Long.MAX_VALUE)
    val tourSeen by prefs.tourSeen.get().collectAsState(initial = true)
    // The tour is of the feed, its cards and its chips, not of Saved.
    LaunchedEffect(tourSeen) { if (!tourSeen) showBookmarks = false }
    // Saved has a chip of its own, which ends with it. See savedCategory.
    val savedCategory by viewModel.savedCategory.collectAsState()
    LaunchedEffect(showBookmarks) { if (!showBookmarks) viewModel.setSavedCategory(emptySet()) }
    // Movement the reader has not switched off. Everything below asks this
    // rather than assuming; somebody who has set the animation scale to zero
    // has said what they want.
    val animate = !reducedMotion()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(rememberTopAppBarState())

    // Columns by the width the feed has: the window, or the narrow pane
    // beside an open article. See feedColumns.
    val windowWidthDp = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.width.toDp().value.toInt()
    }
    // An article actually open, not merely room for one: on a wide screen the
    // scaffold reports the detail pane expanded with nothing in it, which
    // read as "article open" and kept the tablet in one column.
    val articleSelected = paneNavigator.currentDestination
        ?.takeIf { it.pane == ListDetailPaneScaffoldRole.Detail }?.contentKey != null
    val articleOpenBeside = articleSelected &&
        paneNavigator.scaffoldValue[ListDetailPaneScaffoldRole.List] == PaneAdaptedValue.Expanded
    val feedWidthDp = if (articleOpenBeside) FEED_BESIDE_ARTICLE_DP else windowWidthDp
    val columns = feedColumns(layout, feedWidthDp)
    val isGridLayout = columns > 1
    val scrolls = rememberFeedScrolls(isGridLayout)

    // What is drawn: the articles with their sizes and stories, built off the
    // main thread and never swapped in under a moving finger. See FeedFrame.
    val sort by prefs.sortingFilter.asState()
    val frame = rememberFeedFrame(
        state.articles, state.focusedSource, state.query,
        lanes = if (feedLayoutIsGrid(layout) && sort == SORT_CHRONOLOGICAL) columns else 0,
    ) {
        scrolls.isMoving
    }

    // Which list is on screen, and so where it stands. A source tapped in
    // Saved takes its place, but not before its articles are here.
    val saved = showBookmarks && (focusedSource == null || frame.focus != focusedSource)
    val searched = if (saved) bookmarked.query else frame.query
    val place = scrolls.of(saved, frame.focus, searched)
    val listState = place.list
    val gridState = place.grid
    // Saved is a column on every screen.
    val onGrid = isGridLayout && !saved
    StartListsAtTop(scrolls, saved, frame.focus, searched, typed = searchQuery, category = bookmarked.category)
    // The header with each list, and after a search: scrolling the one before
    // had moved it out of sight.
    LaunchedEffect(place, searching) { scrollBehavior.state.heightOffset = 0f }
    val listEnd = rememberFeedEndSpace { listState.layoutInfo.viewportSize.height }
    val gridEnd = rememberFeedEndSpace { gridState.layoutInfo.viewportSize.height }

    // Whichever container is on screen: Mosaic scrolls the grid, and watching
    // only the list kept Back to top from ever appearing there (reader email,
    // 24 November). The launcher page's FeedScaffold already did this.
    val showFAB by remember(place, onGrid) {
        derivedStateOf {
            if (onGrid) gridState.firstVisibleItemIndex > 4 else listState.firstVisibleItemIndex > 4
        }
    }
    // Only on the way back up (review 83); see rememberScrollingUp.
    val scrollingUp by rememberScrollingUp(place) {
        if (onGrid) gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset
        else listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
    }
    // Volume keys, when the reader has turned them on. Whichever container the
    // layout is using is the one that moves; asking both would fight.
    LaunchedEffect(place, onGrid) {
        VolumeScroll.events.collect { direction ->
            val viewport = if (onGrid) gridState.layoutInfo.viewportSize.height
            else listState.layoutInfo.viewportSize.height
            val distance = viewport * VolumeScroll.PAGE_FRACTION * direction
            if (onGrid) gridState.animateScrollBy(distance)
            else listState.animateScrollBy(distance)
        }
    }

    // "· 8 new" on the freshness line: the feed only, not a search or Saved.
    val seenAt by prefs.feedSeenAt.get().collectAsState(initial = 0L)
    val newCount = remember(frame.articles, seenAt, searching, saved) {
        if (searching || saved) 0 else newSinceSeen(frame.articles, seenAt)
    }
    // From the empty end of the feed back to the new articles. See FeedEndReturn.
    if (!saved) key(place) {
        FeedEndReturn(
            articles = frame.articles,
            visibleKeys = {
                if (isGridLayout) gridState.layoutInfo.visibleItemsInfo.map { it.key }
                else listState.layoutInfo.visibleItemsInfo.map { it.key }
            },
            scrollToTop = { if (isGridLayout) gridState.scrollToItem(0) else listState.scrollToItem(0) },
        )
    }
    // Day headings, in date order only: sorted by title or by source, a
    // heading per day would be scattered through the list. See FeedDays.
    val dayBreaks = remember(frame, sort) {
        if (sort == SORT_CHRONOLOGICAL && frame.query.isEmpty()) feedDayBreaks(frame.articles) else emptyList()
    }
    val segments = remember(frame.articles, dayBreaks) { feedSegments(frame.articles.size, dayBreaks) }

    // Tapping a source narrows the feed to it, opened on the article the tap
    // came from. See FocusAnchor.
    AnchorFeedOnFocusChange(
        appliedFocus = frame.focus,
        anchorId = focusAnchor,
        articles = frame.articles,
        isGrid = isGridLayout,
        listState = scrolls.source.list,
        gridState = scrolls.source.grid,
        breaks = dayBreaks,
    )
    // In step with the launcher panel: opens where the reader last was
    // there, and tells it where the reader stops here. See FeedPlace.
    val articleRepo: ArticleRepository = koinInject()
    KeepPlaceAsReadGo(frame.articles, isGridLayout, scrolls.feed, dayBreaks, enabled = place === scrolls.feed) { articleRepo.lastLetGo }
    val findingPlace = SyncFeedPlace(
        surface = FeedSurface.APP,
        articles = frame.articles,
        isGrid = isGridLayout,
        listState = scrolls.feed.list,
        gridState = scrolls.feed.grid,
        breaks = dayBreaks,
        enabled = !searching && place === scrolls.feed,
    )

    // Whether something is covering the feed. A screen reader does not care
    // what is drawn on top of what: without this the feed behind the welcome
    // panes and the tour stayed in the accessibility tree, so a swipe went
    // straight past the tooltip into the articles underneath - the overlay was
    // modal for everybody except the people it matters most to.
    val covered = !onboardingSeen || (!tourSeen && state.articles.isNotEmpty() && !searching)

    val closeSearch = {
        viewModel.setSearchQuery("")
        searching = false
    }

    // The way out that the reader will reach for first. None of these is a
    // navigation destination - they change the feed in place - so there is no
    // back stack entry for the system to pop, and without this the gesture
    // leaves the app. Back closes the last one opened: of those that are on,
    // the last below is asked.
    BackHandler(enabled = showBookmarks) { showBookmarks = false }
    BackHandler(enabled = searching) { closeSearch() }
    BackHandler(enabled = focusedSource != null) { viewModel.clearFocusedSource() }
    BackHandler(scaffoldState.bottomSheetState.currentValue == SheetValue.Expanded) {
        scope.launch {
            scaffoldState.bottomSheetState.hide()
        }
    }

    ProvideTourTargets {
    // Offered here, so every card on this surface can narrow the feed. See
    // LocalFocusSource.
    CompositionLocalProvider(LocalFocusSource provides viewModel::focusSource) {
    Box(modifier = Modifier.fillMaxSize()) {
    NavigableListDetailPaneScaffold(
        // Back closes what is open beside the list. The default steps back
        // only when the layout changes, and in landscape the list and the
        // detail pane are both shown before and after, so Back was declined
        // and left Whisper (ADB run 9 December 2026, D4).
        defaultBackBehavior = BackNavigationBehavior.PopUntilContentChange,
        modifier = if (covered) Modifier.clearAndSetSemantics { } else Modifier,
        navigator = paneNavigator,
        listPane = {
            AnimatedPane {
                BottomSheetScaffold(
                    scaffoldState = scaffoldState,
                    sheetPeekHeight = 0.dp,
                    containerColor = Color.Transparent,
                    sheetContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    sheetShape = MaterialTheme.shapes.extraSmall,
                    // Below the status bar when fully open (review 3): the
                    // handle sat level with the clock.
                    sheetDragHandle = {
                        BottomSheetDefaults.DragHandle(
                            modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars),
                        )
                    },
                    sheetContent = {
                        // Drawn from the moment it is asked to open, not once
                        // it has arrived (review 1). Waiting for it to arrive
                        // sent an empty strip with a handle up first, and the
                        // sheet only grew once that strip had landed.
                        val sheet = scaffoldState.bottomSheetState
                        if (sheet.currentValue != SheetValue.Hidden || sheet.targetValue != SheetValue.Hidden) {
                            // Clear of the gesture bar (review 9).
                            Box(modifier = Modifier.navigationBarsPadding()) {
                            SortFilterSheet(
                                markReadCounts = { now -> viewModel.unreadCounts(now) },
                                onMarkRead = { range, now ->
                                    viewModel.markAllRead(range, now) { count ->
                                        if (count > 0) scope.launch { offerReadsBack(count) }
                                    }
                                },
                                dismissedToday = viewModel.dismissedToday,
                                onBringBack = { viewModel.bringBack(it) },
                            ) {
                                scope.launch {
                                    scaffoldState.bottomSheetState.hide()
                                }
                            }
                            }
                        } else Spacer(modifier = Modifier.height(8.dp))
                    },
                ) {
                    Scaffold(
                        modifier = Modifier
                            .letGoOfKeyboardOnScroll()
                            .nestedScroll(scrollBehavior.nestedScrollConnection),
                        containerColor = Color.Transparent,
                        topBar = {
                            if (focusedSource != null) SourceFilterBar(
                                title = focusedFeed?.feedTitle.orEmpty(),
                                iconUrl = focusedFeed?.feedIconUrl,
                                onClear = viewModel::clearFocusedSource,
                            ) else if (searching) FeedSearchBar(
                                query = searchQuery,
                                onQueryChange = viewModel::setSearchQuery,
                                onClose = closeSearch,
                                focus = searchFocus,
                            ) else TopAppBar(
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.background,
                                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                                ),
                                // The overlay's header, to the digit. Both were
                                // meant to be sized to the mockup - the mark
                                // standing about twice the cap height of the
                                // name - and only the overlay actually was; this
                                // one kept the number it already had while its
                                // drawable was swapped underneath it, so the two
                                // headers have been quietly different sizes
                                // since.
                                title = { BrandTitle() },
                                scrollBehavior = scrollBehavior,
                                actions = {
                                    // The same three actions the overlay's
                                    // header carries, drawn by the same
                                    // component so the two rows sit on one
                                    // rhythm. The bookmarks toggle used to be
                                    // a Surface with its own padding between
                                    // two IconButtons, which is what made the
                                    // spacing look off.
                                    HeaderAction(
                                        icon = Phosphor.MagnifyingGlass,
                                        description = stringResource(R.string.action_search),
                                        onClick = { searching = true },
                                    )

                                    Box(modifier = Modifier.tourTarget(TourTarget.Filter)) {
                                    HeaderToggleAction(
                                        icon = if (state.isFilterModified) Phosphor.SlidersHorizontalFill
                                        else Phosphor.SlidersHorizontal,
                                        // "Filters", not "Sorting order": the
                                        // active state tracks whether the feed
                                        // is being narrowed, so that is what
                                        // the control should be called - and
                                        // it is what the overlay calls it.
                                        description = stringResource(id = R.string.pref_cat_filters),
                                        active = state.isFilterModified,
                                        onClick = {
                                            scope.launch {
                                                scaffoldState.bottomSheetState.expand()
                                            }
                                        },
                                    )
                                    }

                                    Box(modifier = Modifier.tourTarget(TourTarget.Bookmarks)) {
                                    HeaderToggleAction(
                                        painter = painterResource(R.drawable.ic_whisper_save),
                                        description = stringResource(id = R.string.title_bookmarks),
                                        active = showBookmarks,
                                        onClick = { showBookmarks = !showBookmarks },
                                    )
                                    }

                                    // Straight to Settings rather than a menu
                                    // of four. Three of the four were things
                                    // that belong in Settings and one was
                                    // Settings itself, so the menu existed to
                                    // ask which kind of settings the reader
                                    // wanted - a question with one answer.
                                    HeaderAction(
                                        icon = Phosphor.GearSix,
                                        description = stringResource(R.string.title_settings),
                                        onClick = { navController.navigate(NavRoute.Settings) },
                                        modifier = Modifier.tourTarget(TourTarget.Overflow),
                                    )
                                }
                            )
                        },
                        floatingActionButton = {
                            // Fading and scaling, as the overlay's does. A
                            // button that fades in at full size reads as having
                            // been there all along and missed.
                            AnimatedVisibility(
                                // Out of the way while an Undo is offered: it
                                // sat over the Undo button (owner, 20 October).
                                visible = showFAB && scrollingUp && snackbarHostState.currentSnackbarData == null,
                                enter = fadeIn() + scaleIn(),
                                exit = fadeOut() + scaleOut(),
                            ) {
                                // The small size (review 51): it covers less
                                // of the articles, as the brief asks.
                                SmallFloatingActionButton(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    onClick = {
                                        scope.launch {
                                            if (onGrid) gridState.animateScrollToItem(0)
                                            else listState.animateScrollToItem(0)
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Phosphor.CaretUp,
                                        // The panel's said this; the app's
                                        // said nothing (design audit).
                                        contentDescription = stringResource(R.string.back_to_top),
                                    )
                                }
                            }
                        }
                    ) { paddingValues ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(paddingValues)
                        ) {
                        // Out of sight until it is at the launcher panel's
                        // place, so it appears there rather than at the top
                        // and then jumping. See SyncFeedPlace.
                        Column(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = if (findingPlace) 0f else 1f }) {
                            // Same strip as the launcher surface, reading the same
                            // preference, so a category chosen in one is reflected
                            // in the other. Saved's is its own.
                            val categories by sourcesRepo.sharedTags.collectAsState()
                            val selectedCategories by prefs.categoryFilter.asState()

                            val glance by glanceHolder.state.collectAsState()
                            // Scrolled with the feed rather than fixed above
                            // it, the way the launcher's own page behaves: on a
                            // phone these two take a third of the screen, and a
                            // third of the screen that never moves is a third
                            // of the screen not showing articles.
                            //
                            // They are drawn inside the scrolling container,
                            // which is why read-on-scroll now matches articles
                            // by key rather than by layout position - with
                            // headers in the list those two stopped agreeing.
                            val freshnessBesideHeading =
                                !saved && firstSegmentHasHeading(segments)
                            val header: @Composable () -> Unit = {
                                Column {
                                    GlanceRow(
                                        state = glance,
                                        onSetLocation = {
                                            navController.navigate(NavRoute.GlanceLocation)
                                        },
                                        modifier = Modifier.tourTarget(TourTarget.Glance),
                                    )
                                    // Not above one source, which follows
                                    // no chip (Szept 1012).
                                    if (saved || frame.focus == null) CategoryChipRow(
                                        modifier = Modifier.tourTarget(TourTarget.Chips),
                                        categories = categories,
                                        selected = if (saved) savedCategory else selectedCategories,
                                        onSelectedChange = { picked ->
                                            if (saved) viewModel.setSavedCategory(picked)
                                            else prefs.categoryFilter.set(picked)
                                        },
                                    )
                                    // Named, and undoable, where the shortened
                                    // feed is rather than inside the sheet
                                    // that set it.
                                    ActiveFilterBar()
                                    NeedsSignInCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                        navController.navigate(NavRoute.Account)
                                    }
                                    // Once after an update, until closed, drawn as a top story in this
                                    // layout (Szept 404, 836).
                                    if (!showBookmarks && showWhatsNew(whatsNewSeen, onboardingSeen, BuildConfig.VERSION_CODE)) {
                                        WhatsNewItem(
                                            layout = layout,
                                            // Opened is read, as with a story: gone when the
                                            // reader comes back (owner, 15 December).
                                            onOpen = {
                                                scope.launch(Dispatchers.IO) { prefs.whatsNewSeen.setValue(WHATS_NEW_FOR.toLong()) }
                                                navController.navigate(NavRoute.Changelog)
                                            },
                                            onClose = {
                                                scope.launch(Dispatchers.IO) { prefs.whatsNewSeen.setValue(WHATS_NEW_FOR.toLong()) }
                                            },
                                        )
                                    }
                                    // Beside the first day heading when the
                                    // feed opens on one; on its own line when
                                    // it does not (saved, searching, another
                                    // sort, pinned stories first, empty).
                                    if (!freshnessBesideHeading) SyncFreshnessLine(newCount = newCount)
                                }
                            }
                            val firstHeadingTrailing: @Composable (Modifier) -> Unit = {
                                SyncFreshnessText(modifier = it, textAlign = TextAlign.End, newCount = newCount)
                            }

                            when {
                                saved -> LazyColumn(
                                    state = listState,
                                    contentPadding = FEED_PADDING,
                                ) {
                                    item(key = FEED_HEADER_KEY) { header() }
                                    if (bookmarked.loaded && bookmarked.bookmarkedArticles.isEmpty()) {
                                        item(key = "bookmarks-empty") {
                                            when {
                                                // One step at a time: all that is
                                                // saved first, then everything.
                                                searched.isNotEmpty() -> SearchEmptyState(
                                                    searched,
                                                    onSearchAll = {
                                                        if (savedCategory.isNotEmpty()) viewModel.setSavedCategory(emptySet())
                                                        else showBookmarks = false
                                                    },
                                                    inSaved = savedCategory.isEmpty(),
                                                )

                                                bookmarked.filteredOut -> FeedEmptyState(
                                                    FeedEmptyReason.FilteredOut,
                                                    onShowAll = viewModel::showAllSaved,
                                                )
                                                else -> BookmarksEmptyState()
                                            }
                                        }
                                    }
                                    itemsIndexed(
                                        bookmarked.bookmarkedArticles,
                                        key = { _, item -> item.id },
                                    ) { index, item ->
                                        FeedArticleItem(
                                            item = item,
                                            index = index,
                                            onClick = {
                                                viewModel.markOpened(item.id)
                                                val mode = FeedPreferences.openModeFor(item.feed.openMode, openMode)
                                                if (FeedPreferences.opensOutside(mode, item.link)) {
                                                    // Whisper is about to stop
                                                    // being on screen, so the
                                                    // only clock left is how
                                                    // long until it is again.
                                                    BrowserReadTimer.left(item.id)
                                                    context.openOutside(item.link, mode)
                                                } else {
                                                    scope.launch {
                                                        paneNavigator.navigateTo(
                                                            ListDetailPaneScaffoldRole.Detail,
                                                            item.id
                                                        )
                                                    }
                                                }
                                            },
                                            // The overflow menu offers Pin on
                                            // every card, and this list was
                                            // the one that wired nothing to
                                            // it - so pinning from Bookmarks
                                            // silently did nothing at all.
                                            onPin = { viewModel.setPinned(item.id, it) },
                                            onBookmark = { viewModel.bookmarkArticle(item.id, it) },
                                            onShare = {
                                                context.safeShareIntent(item.link, item.contentTitle)
                                            },
                                            onMoreLikeThis = {
                                                viewModel.recordAffinity(item.sourceId, 1)
                                            },
                                            onLessLikeThis = {
                                                viewModel.recordAffinity(item.sourceId, -1)
                                            },
                                            onHideSource = {
                                                viewModel.hideSource(item)
                                            },
                                        )
                                    }
                                }

                                // The same shapes and the same rhythm the launcher feed
                                // draws, so the two surfaces are not mistaken for
                                // different apps - and the same container, which for
                                // Mosaic is a staggered grid rather than a column.
                                else          -> {
                                    val dimRead = rememberDimRead()
                                    val showSummaries = rememberShowSummaries()
                    val skipped = rememberSkippedSources()
                                    val clusters = frame.clusters
                                    TrackReading(
                                        articles = frame.articles,
                                        isGrid = isGridLayout,
                                        listState = listState,
                                        gridState = gridState,
                                        onRead = { viewModel.markReadOnScroll(it.id) },
                                        onDwell = viewModel::addDwell,
                                        onLeave = viewModel::flushDwell,
                                    )
                                    val article: @Composable (Int, FeedItem, FeedEmphasis) -> Unit =
                                        { index, item, emphasis ->
                                        FeedArticleItem(
                                            item = item,
                                            index = index,
                                            // The tour points at one card, and
                                            // the first is the only one certain
                                            // to be on screen when it runs.
                                            modifier = if (index == 0)
                                                Modifier.tourTarget(TourTarget.Article)
                                            else Modifier,
                                            layout = layout,
                                            emphasis = emphasis,
                                            dimRead = dimRead,
                                            showSummaries = showSummaries,
                                    dimSource = item.feed.id in skipped,
                                            cluster = clusters[item.id],
                                            onPin = { viewModel.setPinned(item.id, it) },
                                            onClick = {
                                                viewModel.markOpened(item.id)
                                                val mode = FeedPreferences.openModeFor(item.feed.openMode, openMode)
                                                if (FeedPreferences.opensOutside(mode, item.link)) {
                                                    // Whisper is about to stop
                                                    // being on screen, so the
                                                    // only clock left is how
                                                    // long until it is again.
                                                    BrowserReadTimer.left(item.id)
                                                    context.openOutside(item.link, mode)
                                                } else {
                                                    scope.launch {
                                                        paneNavigator.navigateTo(
                                                            ListDetailPaneScaffoldRole.Detail,
                                                            item.id
                                                        )
                                                    }
                                                }
                                            },
                                            onBookmark = { viewModel.bookmarkArticle(item.id, it) },
                                            onShare = {
                                                context.safeShareIntent(item.link, item.contentTitle)
                                            },
                                            onMoreLikeThis = { viewModel.recordAffinity(item.sourceId, 1) },
                                            onLessLikeThis = { viewModel.recordAffinity(item.sourceId, -1) },
                                            onHideSource = { viewModel.hideSource(item) },
                                            onDismissStory = { viewModel.dismissStory(item.id) },
                                            onNotInterested = { viewModel.notInterested(item) },
                                        )
                                    }

                                    // One decision for every layout, made once.
                                    val emphasis = frame.emphasis
                                    if (searching && frame.focus == null && searchQuery.isNotBlank() &&
                                        frame.articles.isEmpty() && state.articles.isEmpty() && state.loaded
                                    ) {
                                        // Not before the chip's rows have
                                        // loaded, and with the chips above:
                                        // a search follows the chip (764), so
                                        // switching chips mid-search flashed
                                        // "Nothing matches" and the message
                                        // took the chip row away (owner,
                                        // 13 December, Szept 768).
                                        LaunchedEffect(Unit) { scrollBehavior.state.heightOffset = 0f }
                                        EmptyFeedPage(state.isSyncing, syncAll, FEED_PADDING, { header() }) {
                                            SearchEmptyState(
                                                searchQuery,
                                                onSearchAll = if (selectedCategories.isNotEmpty()) {
                                                    { prefs.categoryFilter.set(emptySet()) }
                                                } else null,
                                            )
                                        }
                                    } else if (frame.articles.isEmpty() &&
                                        (!state.loaded || state.articles.isNotEmpty())
                                    ) {
                                        // Still loading: say nothing rather
                                        // than "Nothing came back". Empty all
                                        // the same, so the bar comes back.
                                        // Also while the rows have arrived but
                                        // their frame is still being built: a
                                        // chip switch empties the list (745),
                                        // and in that gap the empty-state
                                        // message flashed, "first fetch"
                                        // during a sync (Szept 759, 760).
                                        LaunchedEffect(Unit) { scrollBehavior.state.heightOffset = 0f }
                                        EmptyFeedPage(state.isSyncing, syncAll, FEED_PADDING, { header() })
                                    } else if (frame.articles.isEmpty()) {
                                        // A bar scrolled away over the last page came back too late,
                                        // or never, over an empty one (owner, 25 October).
                                        LaunchedEffect(Unit) { scrollBehavior.state.heightOffset = 0f }
                                        // Which reason it is decides what the
                                        // reader should do about it, so they
                                        // are told apart rather than collapsed
                                        // into "nothing here".
                                        EmptyFeedPage(state.isSyncing, syncAll, FEED_PADDING, { header() }) {
                                            FeedEmptyState(
                                                state.emptyReason,
                                                onAddSource = {
                                                    navController.navigate(NavRoute.SourceAdd())
                                                },
                                                onRetry = { scope.launch { syncAll() } },
                                            )
                                        }
                                    } else if (isGridLayout) {
                                        PullToRefreshStaggeredGrid(
                                            isRefreshing = state.isSyncing,
                                            onRefresh = syncAll,
                                            gridState = gridState,
                                            columns = columns,
                                            laneSpacing = if (feedLayoutIsGrid(layout)) 0.dp else 12.dp,
                                            contentPadding = FEED_PADDING,
                                            content = {
                                                item(
                                                    key = FEED_HEADER_KEY,
                                                    span = StaggeredGridItemSpan.FullLine,
                                                ) { header() }
                                                segments.forEach { segment ->
                                                segment.day?.let { day ->
                                                    item(
                                                        key = dayHeadingKey(day),
                                                        span = StaggeredGridItemSpan.FullLine,
                                                        contentType = "day",
                                                    ) {
                                                        DayHeading(
                                                            day,
                                                            first = segment.from == 0,
                                                            trailing = firstHeadingTrailing
                                                                .takeIf { segment.from == 0 },
                                                        )
                                                    }
                                                }
                                                val offset = segment.from
                                                itemsIndexed(
                                                    frame.articles.subList(segment.from, segment.until),
                                                    key = { _, item -> item.id },
                                                    contentType = { i, item ->
                                                        feedContentType(i + offset, item, layout, emphasis)
                                                    },
                                                    // A lead story spans Mosaic's
                                                    // two lanes on a phone, and no
                                                    // more than two anywhere: the
                                                    // grid spans one lane or all of
                                                    // them, and across a tablet's
                                                    // four it was too big, and left
                                                    // a hole in the row above it.
                                                    // In the other layouts, columned
                                                    // only for the width, it keeps
                                                    // to its column.
                                                    span = { i, _ ->
                                                        if (leadSpansRow(layout, columns) &&
                                                            emphasis.getOrNull(i + offset) ==
                                                            FeedEmphasis.Large
                                                        ) StaggeredGridItemSpan.FullLine
                                                        else StaggeredGridItemSpan.SingleLane
                                                    },
                                                ) { i, item ->
                                                    val index = i + offset
                                                    // Articles arriving from a
                                                    // sync used to appear by
                                                    // replacement: the list
                                                    // simply became a
                                                    // different list under the
                                                    // reader's thumb. Keyed
                                                    // items can be moved
                                                    // instead of swapped, and
                                                    // seeing a card move is
                                                    // what tells you it is the
                                                    // same card.
                                                    Box(
                                                        modifier = if (animate) {
                                                            Modifier.animateItem()
                                                        } else Modifier
                                                    ) {
                                                        article(
                                                            index,
                                                            item,
                                                            emphasis.getOrNull(index)
                                                                ?: FeedEmphasis.Medium,
                                                        )
                                                    }
                                                }
                                                }
                                                feedEnd(gridEnd)
                                            },
                                        )
                                    } else {
                                        PullToRefreshLazyColumn(
                                            isRefreshing = state.isSyncing,
                                            onRefresh = syncAll,
                                            listState = listState,
                                            // Said rather than inherited. The
                                            // default is 8dp on all four
                                            // sides, which the launcher feed
                                            // overrides and this one did not
                                            // - so the same card was full
                                            // bleed on one surface and inset
                                            // by eight points on the other,
                                            // and a photograph with a margin
                                            // reads as a component on a page
                                            // rather than as the article.
                                            contentPadding = FEED_PADDING,
                                            content = {
                                                item(key = FEED_HEADER_KEY) { header() }
                                                segments.forEach { segment ->
                                                    segment.day?.let { day ->
                                                        item(key = dayHeadingKey(day), contentType = "day") {
                                                            DayHeading(
                                                                day,
                                                                first = segment.from == 0,
                                                                trailing = firstHeadingTrailing
                                                                    .takeIf { segment.from == 0 },
                                                            )
                                                        }
                                                    }
                                                    val offset = segment.from
                                                    feedItems(
                                                        frame.articles.subList(segment.from, segment.until),
                                                        animate,
                                                        contentType = { i, item ->
                                                            feedContentType(i + offset, item, layout, emphasis)
                                                        },
                                                    ) { i, item ->
                                                        article(
                                                            i + offset,
                                                            item,
                                                            emphasis.getOrNull(i + offset)
                                                                ?: FeedEmphasis.Medium,
                                                        )
                                                    }
                                                }
                                                feedEnd(listEnd)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        // Over the feed rather than in the Scaffold's slot. The slot sits
                        // above the back-to-top button, which steps aside for an Undo, so
                        // the message dropped a line as the button left (owner, 25 October).
                        // The panel has always placed it this way.
                        FeedSnackbarHost(
                            state = snackbarHostState,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(16.dp),
                        )
                        }
                    }
                }
            }
        },
        detailPane = {
            articleId.value = paneNavigator.currentDestination
                ?.takeIf { it.pane == this.paneRole }?.contentKey
                ?.toString().orEmpty()

            articleId.value.takeIf { it.isNotEmpty() }?.let { id ->
                AnimatedPane {
                    detailVisit.SaveableStateProvider(id) {
                        ArticlePage(id) {
                            scope.launch {
                                paneNavigator.navigateBack(BackNavigationBehavior.PopUntilContentChange)
                            }
                        }
                    }
                }
            }
        }
    )

    // The welcome first, then the tour - and the tour waits for articles.
    // Spotlighting an empty feed would teach nothing and look broken, which on
    // a new install is exactly the wrong first impression: the sync that fills
    // it takes a moment longer than the app takes to open.
    when {
        !onboardingSeen -> OnboardingPage {
            scope.launch(Dispatchers.IO) { prefs.onboardingSeen.setValue(true) }
        }

        !tourSeen && state.articles.isNotEmpty() && !searching -> TourOverlay {
            scope.launch(Dispatchers.IO) { prefs.tourSeen.setValue(true) }
        }
    }
    }
    }
    }
}

/**
 * How long a run of automatic read marks has to stop before the undo is
 * offered.
 *
 * It was 1.2 seconds, which is not a pause - it is what happens between two
 * flicks of a thumb, or while looking at a headline. So the offer arrived
 * every few seconds throughout a scroll, covering the article being read to
 * report a number nobody had asked for. Half a minute of genuine stillness
 * means the reading has stopped, which is the only moment the offer is worth
 * the interruption.
 *
 * The cost is honest and accepted: leaving the feed inside that window means
 * the offer never appears and the marks stand. A reader who did not want them
 * still has "What Whisper has learned" and the read-visibility setting; a
 * reader who is scrolling has their screen back, which is the trade being
 * made.
 */
private const val UNDO_SETTLE_MS = 30_000L

/**
 * How many automatic marks are worth mentioning at all.
 *
 * Scrolling past two articles is not an event. The offer exists for the case
 * where a lot went by unnoticed, and below a handful there is nothing to have
 * failed to notice.
 */
private const val UNDO_MIN_COUNT = 5


/**
 * The feed's own padding: vertical breathing room, and nothing at the sides.
 *
 * The same value the launcher feed uses, named once so the two surfaces
 * cannot drift apart again. A card carries its own margins for text; the
 * photograph does not want them, and a list that adds eight points of its own
 * takes that decision away from the card.
 */
private val FEED_PADDING = PaddingValues(vertical = 4.dp)

/**
 * The width the feed is laid out for with an article open beside it: the list
 * pane is narrow then, whatever the window, so one column (two for Mosaic).
 */
private const val FEED_BESIDE_ARTICLE_DP = 360
