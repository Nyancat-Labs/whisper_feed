/*
 * This file is part of Neo Feed
 * Copyright (c) 2025   Neo Feed Team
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

package com.saulhdev.feeder.viewmodels

import androidx.lifecycle.viewModelScope
import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.ui.overlay.isNamedSort
import com.saulhdev.feeder.ui.overlay.oneCategory
import com.saulhdev.feeder.data.db.models.Feed
import com.saulhdev.feeder.data.db.models.FeedItem
import com.saulhdev.feeder.data.entity.SORT_SOURCE
import com.saulhdev.feeder.data.entity.SORT_TITLE
import com.saulhdev.feeder.data.entity.SortFilterModel
import com.saulhdev.feeder.utils.SOURCE_ORDER
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.data.repository.FEED_WINDOW
import com.saulhdev.feeder.data.repository.FeedHoldings
import com.saulhdev.feeder.data.repository.SourcesRepository
import com.saulhdev.feeder.manager.sync.greader.SERVER_GUID_PREFIX
import com.saulhdev.feeder.ui.components.FeedEmptyReason
import com.saulhdev.feeder.ui.overlay.ArticleWeight.MAX_CONSECUTIVE_FROM_SOURCE
import com.saulhdev.feeder.utils.READ_HIDE
import com.saulhdev.feeder.utils.extensions.NeoViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import com.saulhdev.feeder.utils.FeedTrace
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlin.math.abs

class ArticleListViewModel(
    private val articleRepo: ArticleRepository,
    private val feedsRepo: SourcesRepository,
    val prefs: FeedPreferences,
) : NeoViewModel() {
    private val ioScope = viewModelScope.plus(Dispatchers.IO)

    init {
        // Choosing "Hide" hides what has been read so far, at once.
        ioScope.launch {
            prefs.readVisibility.get().distinctUntilChanged().drop(1).collect { articleRepo.letReadGo() }
        }
    }

    /**
     * What the user is searching for, empty when they are not.
     *
     * Local to what has already been downloaded: every article in the feed is
     * already in the database, so this needs no network, no account and no
     * index - and it works on a train.
     */
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    fun setSearchQuery(value: String) {
        _searchQuery.value = value
    }

    /**
     * The search once typing pauses, so a fast typist does not ask the
     * database on every keystroke. Clearing it takes effect at once.
     */
    @OptIn(FlowPreview::class)
    private val settledQuery: Flow<String> =
        _searchQuery.debounce { if (it.isBlank()) 0L else SEARCH_DEBOUNCE_MS }
            .map { it.trim() }
            .distinctUntilChanged()

    /**
     * The one source the feed is narrowed to, or null for all of them.
     *
     * Set by tapping a source's name on a card. Deliberately *not* stored in a
     * preference, unlike the filter sheet's own settings: this is a detour
     * that a back gesture ends, and a narrowing that survived a restart would
     * be a feed that had quietly lost most of itself with nothing on screen
     * still explaining why.
     */
    private val _focusedSource = MutableStateFlow<String?>(null)
    val focusedSource: StateFlow<String?> = _focusedSource.asStateFlow()

    /**
     * The article the source was tapped on, for its articles to open at.
     *
     * A filtered feed is a different list of a different length, and the
     * scroll position is an index into whichever list is on screen. Keeping
     * it across the change therefore points at a different story - tap a
     * source on one article and the filtered feed opens somewhere else
     * entirely, which is precisely what it looked like. The article id is the
     * one thing both lists agree on.
     */
    private val _focusAnchor = MutableStateFlow<String?>(null)
    val focusAnchor: StateFlow<String?> = _focusAnchor.asStateFlow()

    fun focusSource(sourceId: String, anchorArticleId: String? = null) {
        _focusAnchor.value = anchorArticleId
        _focusedSource.value = sourceId
    }

    fun clearFocusedSource() {
        _focusedSource.value = null
    }

    /**
     * The category chosen in Read later, for as long as that is open.
     *
     * Its own, not the feed's: Read later opens on All, so a chip left on in
     * the feed never hides something that was saved, and the feed is as it was
     * on the way back (owner, 24 December 2026, Szept 1027). Not stored, for
     * the same reason as the source above.
     */
    private val _savedCategory = MutableStateFlow<Set<String>>(emptySet())
    val savedCategory: StateFlow<Set<String>> = _savedCategory.asStateFlow()

    fun setSavedCategory(picked: Set<String>) {
        _savedCategory.value = picked
    }

    /** "Show all" in Read later: its category goes, and what is muted only if that hides everything by itself. */
    fun showAllSaved() {
        val muted = bookmarksState.value.allMuted
        setSavedCategory(emptySet())
        if (muted) ioScope.launch {
            prefs.tagsFilter.setValue(emptySet())
            prefs.sourcesFilter.setValue(emptySet())
        }
    }

    private val sortFilterState = combine(
        prefs.sortingFilter.get(),
        prefs.sortingAsc.get(),
        prefs.sourcesFilter.get(),
        prefs.tagsFilter.get(),
    ) { sort, sortAsc, sources, tags ->
        SortFilterModel(sort, sortAsc, sources, tags)
    }
        .stateIn(
            ioScope,
            SharingStarted.Eagerly,
            SortFilterModel()
        )

    /**
     * The sort settings and the focused source, as one value.
     *
     * Folded together rather than passed separately, and the reason is a
     * crash. The combine below takes five flows, which is the last of the
     * typed overloads; a sixth silently selects the `Array<Any?>` version
     * where the positions are checked by nobody, and the last time this list
     * changed length that produced an ArrayIndexOutOfBoundsException on a
     * background worker with no line number in it. See CombineArityTest.
     *
     * So anything new travels with something already there.
     */
    private data class FeedFilter(
        val sort: SortFilterModel,
        val focusedSource: String?,
    )

    private val filterState = combine(sortFilterState, _focusedSource, ::FeedFilter)

    /**
     * Articles for the current category selection, with sync-time invalidation
     * bursts collapsed.
     *
     * A sync writes `currentlySyncing` to Feeds twice per source and inserts
     * that source's articles, and every one of those writes invalidates this
     * query - which joins Feeds. Syncing fifty imported sources therefore
     * re-ran the whole query, its relation join and the processing below well
     * over a hundred times, each time handing Compose a fresh list to diff.
     *
     * The first emission after a category change is passed straight through, so
     * tapping a chip stays immediate; only the invalidations that follow are
     * held back and coalesced.
     */
    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    private val categoryArticles: Flow<ScopedArticles> =
        // Categories narrow the feed (include); the filter sheet's tagsFilter
        // mutes (exclude) and is applied in processArticles. These were the same
        // preference read both ways, so any selection cancelled itself out.
        //
        // A search follows the selected chip (owner, 13 December 2026, Szept
        // 764): it searched everything while the chip stayed lit, so a Misc
        // article turned up under Cyber, News and Tech. With no chip it still
        // covers every source, those kept out of All included, as the "Show
        // in All" copy promises. The worry that made it ignore the chip, an
        // article seeming gone because it sits in another category, is met
        // by "Search all categories" on the no-results message.
        //
        // Focusing one source bypasses the chip: the tap named a source, not
        // a source within whichever chip happens to be selected. Left in force, tapping a Tech source while
        // the News chip was active would open an empty screen that had
        // obediently done what both instructions said. A search is set aside in
        // the same way, and is there again on the way back.
        combine(
            // One category at a time: several, saved before that, is All.
            prefs.categoryFilter.get().map { oneCategory(it) },
            settledQuery.map(::searchKey).distinctUntilChanged(),
            _focusedSource,
            // The filter sheet's muted sources and categories. Applied in the
            // query, not only in processArticles: after the window they
            // thinned the newest 500 rows of everything, so with most sources
            // muted the rest showed only their last few hours (ADB run
            // 9 December 2026: 13 sources left, three hours of articles).
            sortFilterState.map { Triple(it.sourcesFilter, it.tagsFilter, isNamedSort(it.sort)) }
                .distinctUntilChanged(),
            // Decided in the query too, or the read ones take up the window
            // (Szept 1001). See hiddenAsRead and withPinnedAndCopies.
            combine(prefs.readVisibility.get(), prefs.removeDuplicates.get()) { read, once -> (read == READ_HIDE) to once }
                .distinctUntilChanged(),
        ) { categories, typed, focused, (muted, mutedTags, named), (hideRead, once) ->
            val key = typed.takeIf { focused == null }
            val searching = key != null
            // The search travels with the categories rather than being
            // read again inside flatMapLatest. distinctUntilChanged below
            // compares whatever comes through here, and with only the
            // categories in it, starting a search while no chip was selected
            // would produce the same empty set twice - so the query would not
            // restart and the wider limit would never take effect.
            //
            // All itself - no chip, no search, no focus - is the one view that
            // leaves out the sources kept out of it. See Feed.showInAll.
            val all = categories.isEmpty() && !searching && focused == null
            val chips = (if (focused != null) emptySet() else categories)
            FeedScope(
                chips, searching, all, focused, muted, mutedTags, requested = categories,
                perSource = if (named && !searching && focused == null) NAMED_SORT_PER_SOURCE else 0,
                searchKey = key,
                hideRead = hideRead,
                once = once,
            )
        }
            .distinctUntilChanged()
            .flatMapLatest { scope ->
                // A search covers everything that has been downloaded, which is
                // what the feature promises; capping it to the window would
                // make that quietly untrue for older articles.
                val limit = FEED_WINDOW
                val source =
                    if (scope.searchKey != null) articleRepo.searchFeedItems(
                        scope.searchKey,
                        names = { feed -> feed.answersSearch(scope.searchKey) },
                        admits = { feed -> scope.admits(feed) },
                    )
                    else if (scope.narrowsSources) articleRepo.getFeedItemsFromSources(limit, scope.perSource, scope.hideRead, scope.once) { feed -> scope.admits(feed) }
                    else articleRepo.getEnabledFeedItems(limit, everything = !scope.all, perSource = scope.perSource, hideRead = scope.hideRead, once = scope.once)
                // The debounce that used to live here has moved into the
                // repository, onto the invalidation signal itself - see
                // ArticleRepository.whenChanged. Debouncing here dropped lists
                // that had already been built, which is to say it saved the
                // processing below and none of the cost that mattered.
                //
                // What arrives now has already survived that, so every
                // emission counted here is a query that genuinely ran.
                val traced = source.onEach { FeedTrace.emission(it.size) }
                // Hidden once read, but not before the next refresh.
                if (scope.hideRead) combine(traced, articleRepo.readHere) { items, inPlace -> ScopedArticles(items, scope, inPlace) }
                else traced.map { ScopedArticles(it, scope) }
            }
            .conflate()

    /**
     * The expensive part - deduplication, muting and sorting - kept off the flow
     * that carries sync status. `isSyncing` toggles independently of the
     * content, and combining the two meant every toggle re-sorted the whole
     * list for a result that was identical to the one before it.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val processedArticles: Flow<ProcessedFeed> = combine(
        categoryArticles,
        filterState,
        prefs.removeDuplicates.get(),
        settledQuery,
        prefs.readVisibility.get(),
        // Named parameters rather than an indexed array, and that is the whole
        // point of writing it this way. The array overload of `combine` takes
        // any number of flows and hands back `Array<Any?>`, so the positions
        // are checked by nobody: when the hidden-sources flow was taken out of
        // the middle of this list, the two reads below it went on pointing at
        // 4 and 5. Five flows, index 5 - every launch, on a background worker,
        // as an ArrayIndexOutOfBoundsException with no line number in it.
        //
        // The five-flow overload is typed. One flow fewer and this stops
        // compiling rather than crashing on somebody's phone.
    ) { scoped, filter, removeDuplicate, settled, readVisibility ->
        val scope = scoped.scope
        // The source was tapped, whatever had been searched for: see above.
        val query = if (filter.focusedSource == null) settled else ""
        // Rows loaded for one search or one source are not all there is for
        // another. Until the new ones arrive, the list stays what it was.
        if (!scope.covers(filter.focusedSource, query)) return@combine null
        val started = System.nanoTime()
        val processed = processArticles(
            articles = scoped.articles,
            sfm = filter.sort,
            removeDuplicate = removeDuplicate,
            query = query,
            hideRead = readVisibility == READ_HIDE,
            inPlace = scoped.inPlace,
            focusedSource = filter.focusedSource,
            isFeed = true,
        ).also { FeedTrace.processed((System.nanoTime() - started) / 1_000) }
        // The narrowing travels with the list it produced rather than being
        // combined in beside it. Read separately, the screen can be handed a
        // fresh focus with the previous list still attached - and the scroll
        // that lands on the anchor article would then measure the list being
        // left rather than the one arriving.
        ProcessedFeed(processed, filter.focusedSource, scope, query)
            // Of a source just tapped these rows are the newest only. They
            // will do for the moment if the article tapped is among them.
            .takeIf { filter.focusedSource == scope.focused || processed.any { it.id == _focusAnchor.value } }
    }
        .filterNotNull()
        // Nothing to show, and nothing looked for: the page says why.
        .flatMapLatest { feed ->
            if (feed.articles.isNotEmpty() || feed.query.isNotEmpty()) flowOf(feed)
            else articleRepo.holdings(feed.scope::admits).map { feed.copy(holdings = it) }
        }
        .flowOn(Dispatchers.Default)

    val articleListState: StateFlow<ArticleListState> = combine(
        processedArticles,
        sortFilterState,
        feedsRepo.isSyncing,
        prefs.categoryFilter.get().map { oneCategory(it) },
        _searchQuery.map { it.trim() }.distinctUntilChanged(),
    ) { feed, sfm, isSyncing, chosen, typed ->
        // A list built for another category is not shown under this one.
        // Tapping a chip left the previous list on screen, "113 new" and all,
        // until the new query came back: about a second on a slow phone (ADB
        // run 12 December 2026, Szept 745). Until it does, the screen gets
        // what it gets on first launch: nothing yet, and no "Nothing came
        // back".
        //
        // Nor does an empty answer to an earlier search speak for the one
        // being typed: "Nothing matches" waits for its own answer.
        val current = feed.scope.requested == chosen &&
            (feed.articles.isNotEmpty() || feed.focusedSource != null || feed.query == typed)
        ArticleListState(
            articles = if (current) feed.articles else emptyList(),
            isFilterModified = sfm != SortFilterModel(),
            isSyncing = isSyncing,
            focusedSource = feed.focusedSource,
            query = feed.query,
            loaded = current,
            emptyReason = feed.holdings?.emptyReason(feed.scope, isSyncing) ?: FeedEmptyReason.NothingFetched,
        )
    }.stateIn(
        ioScope,
        SharingStarted.Eagerly,
        ArticleListState()
    )

    @OptIn(FlowPreview::class)
    private val processedBookmarks: Flow<BookmarksState> = combine(
        // Debounced in the repository now, on the signal rather than on the
        // list - the same move as the feed above, and left here it would be
        // the one flow still paying to build lists nobody reads.
        articleRepo.getBookmarkedFeedItems().conflate(),
        sortFilterState,
        prefs.removeDuplicates.get(),
        settledQuery,
        _savedCategory,
    ) { articles, sfm, removeDuplicate, query, category ->
        val shown = processArticles(articles, sfm, removeDuplicate, query, category = category)
        BookmarksState(
            bookmarkedArticles = shown,
            query = query,
            category = category,
            filteredOut = shown.isEmpty() && articles.isNotEmpty() && query.isEmpty(),
            allMuted = articles.isNotEmpty() && articles.all { sfm.mutes(it) },
        )
    }.flowOn(Dispatchers.Default)

    val bookmarksState: StateFlow<BookmarksState> = combine(
        processedBookmarks,
        feedsRepo.isSyncing,
        _searchQuery.map { it.trim() }.distinctUntilChanged(),
        _savedCategory,
    ) { saved, isSyncing, typed, chosen ->
        // Nothing found for an earlier search, or in another category, is no
        // answer to this one; see articleListState.
        saved.copy(
            isSyncing = isSyncing,
            loaded = saved.category == chosen && (saved.bookmarkedArticles.isNotEmpty() || saved.query == typed),
        )
    }.stateIn(
        ioScope,
        SharingStarted.Eagerly,
        BookmarksState()
    )

    /** Holds an article at the top of the feed, or lets it go. */
    fun setPinned(id: String, pinned: Boolean) {
        viewModelScope.launch {
            articleRepo.setPinned(id, pinned)
        }
    }

    /**
     * Articles marked read without the reader pressing anything, and still
     * recallable.
     *
     * Opening an article is its own undo - the article is right there. A batch
     * is not: forty marked while scrolling, or a whole feed marked at once, is
     * gone before there is anything to look at. So those two accumulate here
     * and the feed offers them back.
     */
    private val _undoableReads = MutableStateFlow<List<String>>(emptyList())

    /** Which of [undoableReads] came from a bulk Mark as read; see undoReads. */
    private var bulkReads: Set<String> = emptySet()
    val undoableReads: StateFlow<List<String>> = _undoableReads.asStateFlow()

    /** Records that an article was opened, for the unread and read-today counts. */
    fun markRead(id: String) {
        viewModelScope.launch {
            articleRepo.markRead(id)
        }
    }

    /**
     * Records an article being opened, which also marks it read.
     *
     * The tap handlers used to call [markRead], which recorded the same thing
     * for an article somebody chose to open as for forty that scrolled past
     * - and then the ordering learned from the sum of the two as though they
     * meant the same. They do not, and this is the one that is certain.
     */
    fun markOpened(id: String) {
        viewModelScope.launch {
            articleRepo.markOpened(id)
        }
    }

    /** Adds to an article's time on screen. */
    /**
     * Records time spent reading an article, in milliseconds.
     *
     * Used by the browser-trip timer rather than the in-app clock, which
     * reports through ArticleViewModel on the article's own screen.
     */
    fun addReading(id: String, millis: Long) {
        ioScope.launch { articleRepo.addReading(id, millis) }
    }

    fun addDwell(id: String, millis: Long) {
        viewModelScope.launch {
            articleRepo.addDwell(id, millis)
        }
    }

    /**
     * Writes any dwell still held in memory, now.
     *
     * The batching in [ArticleRepository.addDwell] exists to keep a scroll
     * from re-running the feed query once per article, and its timer is right
     * for that. Leaving the feed is the one moment it is wrong for: the reason
     * to hold the increments - more are coming - has just stopped being true,
     * and waiting out the rest of the window would risk losing them to a
     * process the system is now free to kill.
     *
     * On the repository's own scope rather than this view model's, because
     * this is called as the screen goes away and a flush cancelled halfway
     * through is the thing it was written to prevent.
     */
    fun flushDwell() {
        ioScope.launch { articleRepo.flushDwell() }
    }

    /**
     * Records that an article was read by being looked at rather than opened.
     *
     * Kept apart from [markRead] because only this one is worth offering back:
     * a reader who opened an article knows they did.
     */
    fun markReadOnScroll(id: String) {
        viewModelScope.launch {
            articleRepo.markRead(id)
            _undoableReads.value = _undoableReads.value + id
        }
    }

    /**
     * Marks everything unread in [range], offering the whole batch back.
     *
     * [nowMs] is the instant the counts were shown for, so what is marked is
     * what the dialog said would be. [onMarked] hears how many were marked,
     * so the screen that asked can offer them back at once.
     */
    fun markAllRead(
        range: MarkReadRange = MarkReadRange.Everything,
        nowMs: Long = System.currentTimeMillis(),
        onMarked: (Int) -> Unit = {},
    ) {
        viewModelScope.launch {
            val marked = articleRepo.markAllRead(range.before(nowMs))
            // Replaces rather than adds to what scrolling had banked: the offer
            // names this batch's count, so Undo must put back this batch and
            // no more. Anything scrolled past before it was in the range and
            // is read either way.
            if (marked.isNotEmpty()) {
                _undoableReads.value = marked
                bulkReads = marked.toSet()
            }
            onMarked(marked.size)
        }
    }

    /** How many unread articles each choice would mark, at [nowMs]. */
    suspend fun unreadCounts(nowMs: Long): Map<MarkReadRange, Int> =
        MarkReadRange.entries.associateWith { articleRepo.unreadCountBefore(it.before(nowMs)) }

    /** Puts back every article marked since the offer was last dismissed. */
    fun undoReads() {
        viewModelScope.launch {
            val ids = _undoableReads.value
            val bulk = bulkReads
            _undoableReads.value = emptyList()
            bulkReads = emptySet()
            // A bulk mark was never tallied, so its undo takes nothing off
            // the reading count; scroll marks were, and do.
            val (wasBulk, scrolled) = ids.partition { it in bulk }
            if (wasBulk.isNotEmpty()) articleRepo.unmarkRead(wasBulk, tallied = false)
            if (scrolled.isNotEmpty()) articleRepo.unmarkRead(scrolled)
        }
    }

    /** The reader let the offer go. What was marked stays marked. */
    fun forgetUndoableReads() {
        _undoableReads.value = emptyList()
        bulkReads = emptySet()
    }

    fun bookmarkArticle(id: String, boolean: Boolean) {
        viewModelScope.launch {
            articleRepo.bookmarkArticle(id, boolean)
        }
    }

    /**
     * "More like this" / "Less like this", as a running score per source.
     *
     * Nothing ranks on this yet; see FeedPreferences.sourceAffinity for why it
     * is recorded from the day the menu appears rather than when the ranking
     * that reads it arrives.
     */
    fun recordAffinity(sourceId: String, delta: Int) {
        ioScope.launch { adjustSourceAffinity(prefs, sourceId, delta) }
    }

    /**
     * The source hidden most recently, for as long as it can still be undone.
     *
     * Hiding is one tap from a menu reached mid-scroll, with no confirmation
     * step by design - so the way back has to be offered straight away, and
     * the feed the article vanished from is where to offer it.
     */
    private val _recentlyHidden = MutableStateFlow<FeedItem?>(null)
    val recentlyHidden: StateFlow<FeedItem?> = _recentlyHidden.asStateFlow()

    /**
     * Hides a source, which now also stops it fetching.
     *
     * These were two states: a feed switched off, and a feed in a hidden set.
     * Both kept the source's articles out of the feed, and the only thing
     * separating them was whether it carried on syncing in the background -
     * a distinction nobody asked for, expressed as two controls that looked
     * identical and lived on different screens.
     *
     * Hiding something should stop it costing data and battery. So there is
     * one state now, and it is the feed's own `isEnabled` column: hiding
     * turns a source off, the switch on the sources list does the same thing,
     * and either can be undone from either place.
     *
     * Safe to collapse only because saved articles no longer depend on it -
     * until the previous commit, switching a source off took everything the
     * reader had bookmarked from it out of Bookmarks, and merging the two
     * would have made hiding do that too.
     */
    /**
     * Gives a breaking story back its ordinary place in the feed.
     *
     * Not a hide and not a read: the article stays, keeps its position, and
     * loses only the promotion the app gave it without being asked. See
     * `Article.dismissedAt`.
     */
    fun dismissStory(articleId: String) {
        ioScope.launch { articleRepo.dismissStory(articleId) }
    }

    /**
     * Keeps the card's source out of All. It switched the source off, which
     * also stopped it updating and let the clean-up take its unsaved articles;
     * the owner hides a source to stop seeing it in All, where they browse,
     * not to unsubscribe (12 December 2026, Szept 748). It still updates and
     * shows under its categories and in search, as "Show in All" off does.
     */
    fun hideSource(item: FeedItem) {
        ioScope.launch {
            feedsRepo.setShowInAll(listOf(item.feed.id), show = false)
            _recentlyHidden.value = item
        }
    }

    fun undoHideSource() {
        val item = _recentlyHidden.value ?: return
        _recentlyHidden.value = null
        ioScope.launch { feedsRepo.setShowInAll(listOf(item.feed.id), show = true) }
    }

    fun forgetHiddenSource() {
        _recentlyHidden.value = null
    }

    fun unhideSource(feedId: Long) {
        ioScope.launch { feedsRepo.setShowInAll(listOf(feedId), show = true) }
    }

    /** The article turned down most recently, for as long as Undo is offered. */
    private val _recentlyDismissed = MutableStateFlow<FeedItem?>(null)
    val recentlyDismissed: StateFlow<FeedItem?> = _recentlyDismissed.asStateFlow()

    /**
     * "Not interested": a swipe, or the menu. See `Article.hiddenAt`.
     *
     * Never for a saved or pinned article; the reader has already said they
     * want those, and a stray swipe should not undo that. The card offers
     * neither the swipe nor the entry for them, and this checks again.
     *
     * A small "Less like this": every third from one source in a week counts
     * as one. A single dismissal says little about a source; ten say a lot.
     */
    fun notInterested(item: FeedItem) {
        if (item.bookmarked || item.pinned) return
        _recentlyDismissed.value = item
        ioScope.launch {
            val count = articleRepo.hideArticle(item.id, item.feed.id)
            if (count > 0 && count % DISMISSALS_PER_LESS == 0) recordAffinity(item.sourceId, -1)
        }
    }

    fun undoNotInterested() {
        val item = _recentlyDismissed.value ?: return
        _recentlyDismissed.value = null
        bringBack(item)
    }

    fun forgetDismissed() {
        _recentlyDismissed.value = null
    }

    /** Back into the feed, taking back the weighting it added if it added some. */
    fun bringBack(item: FeedItem) {
        ioScope.launch { bringBackDismissed(articleRepo, prefs, item) }
    }

    /**
     * Everything turned down that Whisper still holds, newest first, for the
     * Dismissed list. It was today's only, which left anything from
     * yesterday with no way back (owner, 20 October). The articles age out
     * with the rest, so the list never grows past the sync range.
     */
    val dismissedToday: Flow<List<FeedItem>> = articleRepo.hiddenSince(1L)

    // HELPERS


    private fun processArticles(
        articles: List<FeedItem>,
        sfm: SortFilterModel,
        removeDuplicate: Boolean,
        query: String = "",
        hideRead: Boolean = false,
        /** Read since the last refresh; see ArticleRepository.readHere. */
        inPlace: Set<String> = emptySet(),
        focusedSource: String? = null,
        /** The feed, not Bookmarks: a saved article stays there whatever the server read. */
        isFeed: Boolean = false,
        /** The chip above Read later. The feed's is in its query already. */
        category: Set<String> = emptySet(),
    ): List<FeedItem> {
        val terms = query.trim().takeIf(String::isNotEmpty)
        // One pass rather than four. Each `let` here used to allocate a whole
        // new list, so a feed of a few thousand articles built three throwaway
        // copies before the sort even started - on every emission.
        val chosen = articles.asSequence()
            .filter { item ->
                when {
                    // Matched on the source's id rather than on its name.
                    // Reusing the search for this was the obvious shortcut and
                    // is wrong twice over: `contains` makes "slate" match
                    // "translate" and any article merely mentioning Slate, and
                    // a search widens the query to every article ever stored
                    // instead of the five-hundred-row window.
                    focusedSource != null && item.sourceId != focusedSource -> false

                    category.isNotEmpty() && item.feedTags.none { it in category } -> false

                    terms != null && !item.matchesSearch(terms) -> false
                    sfm.mutes(item) -> false

                    else -> true
                }
            }
            .toList()
        val filtered = (if (removeDuplicate) onceEach(chosen) else chosen).filterNot { item ->
            hiddenAsRead(hideRead && item.id !in inPlace, item.article.readAt, item.pinned, isFeed && item.article.readOnServerFirst) ||
                // Here only as a copy of another; see withPinnedAndCopies.
                (isFeed && item.article.hiddenAt != 0L)
        }

        // Newest first inside one source, whatever the feed is sorted by.
        // The weighting exists to choose between a hundred and nineteen
        // sources; within one there is nothing to weigh against, and an
        // article from Tuesday sitting above one from an hour ago reads as a
        // fault. It is also what every publication's own front page does.
        if (focusedSource != null) {
            return filtered.sortedByDescending { it.timeMillis }
        }

        // A search is ranked, not shown in feed order: what comes from the
        // source looked for, then what has it in the headline, then in the
        // summary, newest first within each. See searchRank.
        if (terms != null) {
            return filtered.sortedWith(
                compareBy<FeedItem> { it.searchRank(terms) }.thenByDescending { it.timeMillis }
            )
        }

        val comparator = when (sfm.sort) {
            // Both ignore case, as an A–Z list is read: a lowercase "gHacks"
            // or "iPhone…" headline sorted after Z (Szept 672).
            SORT_TITLE  -> compareBy(String.CASE_INSENSITIVE_ORDER, FeedItem::contentTitle)
            SORT_SOURCE -> compareBy(SOURCE_ORDER, FeedItem::feedTitle)
            else        -> compareBy(FeedItem::timeMillis)
        }
        val ordered = if (sfm.sortAsc) filtered.sortedWith(comparator)
        else filtered.sortedWith(comparator.reversed())

        // Pinned articles sit above everything, whichever sort is active. A
        // pin means "I am following this, keep it in front of me", and a sort
        // that moved it away would be answering a question the reader did not
        // ask. sortedBy is stable, so the order inside each group is the one
        // the sort just produced.
        val sorted = ordered.sortedByDescending { it.pinned }

        // Sorting by source is a request to see one source's articles
        // together, so spreading them would be undoing what was asked.
        return when (sfm.sort) {
            SORT_SOURCE -> sorted
            // An A-Z list isn't in time order, so there is no gap to keep to.
            SORT_TITLE -> spreadSources(sorted)
            else -> spreadSources(sorted, maxGapMs = SPREAD_MAX_GAP_MS)
        }
    }

    /**
     * Breaks up runs from a single source, without losing any of them.
     *
     * A feed sorted by time gives a source that posts six times in an hour six
     * consecutive slots, and a chronological feed of a busy wire service reads
     * as that wire service's feed. The overflow is displaced further down
     * rather than dropped: those are still six articles the reader subscribed
     * to, they just stop being the whole of the screen.
     *
     * One pass, and stable - the order within a source never changes, so an
     * article can only ever move later, never earlier and never past one of
     * its own.
     */
}

/**
 * How long to wait for a burst of database invalidations to settle before
 * rebuilding the list. Long enough to swallow a whole feed's inserts, short
 * enough that finished sources appear while a sync is still running.
 */
/**
 * Whether "Hide them" takes this article out of the feed.
 *
 * Pinned stays: pinning says "keep this in my feed". Saved used to stay too,
 * on the reasoning that a tidying setting must not throw away what was
 * deliberately kept - but hiding a saved article from the feed throws nothing
 * away, because Bookmarks is where it is kept. With read articles hidden, the
 * saved ones piled up at the bottom of the feed instead, and a reader asked on
 * 17 October 2026 for them to be only in Bookmarks. A saved article not yet
 * read is still unread, so it stays until it is.
 *
 * Read on the sync server before this phone showed it ([readOnServerFirst]),
 * it is out whatever the setting: a FreshRSS filter that marks articles read
 * is how its reader says "not this" (GitHub #33).
 */
internal fun hiddenAsRead(hideRead: Boolean, readAt: Long, pinned: Boolean, readOnServerFirst: Boolean = false): Boolean =
    (hideRead || readOnServerFirst) && readAt != 0L && !pinned

/**
 * Each link once: the pinned copy if there is one, or else the first, which
 * is the newest. An article without a link is nobody's copy; they all counted
 * as one another's, and a feed that sends none showed one article only
 * (Szept 1001).
 *
 * Where one source gives several articles the same link, as podcasts do with
 * the show's page, the headline has to be the same too. Not when the article's
 * id is that address itself, "/story#1" and "/story#2": that is one story sent
 * again, often under a new headline.
 */
internal fun onceEach(articles: List<FeedItem>): List<FeedItem> {
    val headline = HashMap<Pair<String, String>, String>()
    val shared = HashSet<String>()
    articles.forEach {
        if (it.link.isBlank() || sameAddress(it.article.guid.removePrefix(SERVER_GUID_PREFIX), it.link)) return@forEach
        if (headline.getOrPut(it.sourceId to it.link) { it.contentTitle } != it.contentTitle) shared += it.link
    }
    fun key(item: FeedItem) = if (item.link in shared) item.link + '\n' + item.contentTitle else item.link
    val seen = articles.filter { it.pinned }.mapTo(HashSet(), ::key)
    return articles.filter { it.pinned || it.link.isBlank() || seen.add(key(it)) }
}

/** The same page, whatever comes after its path. */
private fun sameAddress(a: String, b: String): Boolean {
    fun page(address: String) = address.substringAfter("://").substringBefore('#').substringBefore('?')
    return page(a) == page(b)
}

/**
 * Whether an article answers a search: its source, headline or summary. See
 * searchRank. The full article body is deliberately not searched: it lives in
 * a file per article rather than in the database, so covering it would mean
 * reading every one of them off disk on every keystroke, or building an
 * index - neither of which is worth it before the shorter fields prove too
 * thin.
 */
internal fun FeedItem.matchesSearch(query: String): Boolean =
    query.isBlank() || searchRank(query) != SEARCH_NO_MATCH

/**
 * Where an article stands in a search: [SEARCH_SOURCE], [SEARCH_HEADLINE],
 * [SEARCH_SUMMARY], or [SEARCH_NO_MATCH]. The first that matches; lower is
 * shown first.
 *
 * Asked for on 19 October 2026: searching "Wired" should put Wired's own
 * articles first, then headlines with the word, then summaries. The source
 * is matched on its name and on its web address too: "arstech" found nothing
 * while the reader showed arstechnica.com under every Ars headline, because
 * the source is named "Ars Technica", with a space. Part of a word matches
 * anywhere, as before.
 */
internal fun FeedItem.searchRank(query: String): Int {
    val q = query.trim()
    if (q.isEmpty()) return SEARCH_NO_MATCH
    val joined = q.replace(" ", "")
    return when {
        feed.answersSearch(q) || siteName(link).contains(joined, ignoreCase = true) -> SEARCH_SOURCE
        contentTitle.contains(q, ignoreCase = true) -> SEARCH_HEADLINE
        article.description.contains(q, ignoreCase = true) -> SEARCH_SUMMARY
        else -> SEARCH_NO_MATCH
    }
}

/** The letters of a search the database looks for; the rest is matched here. */
private const val SEARCH_KEY_LETTERS = 3

/**
 * What to ask the database for a search: its first letters, so that typing on
 * narrows the rows already loaded instead of asking again. Empty for one or
 * two letters, which nearly every article has: all are loaded. Null when nothing is searched for.
 */
internal fun searchKey(query: String): String? = when {
    query.isEmpty() -> null
    query.length < SEARCH_KEY_LETTERS -> ""
    else -> query.take(SEARCH_KEY_LETTERS)
}

/** Whether a source itself is what is searched for, by its name or its site's. */
internal fun Feed.answersSearch(query: String): Boolean =
    title.contains(query, ignoreCase = true) ||
        siteName(url.toString()).contains(query.replace(" ", ""), ignoreCase = true)

internal const val SEARCH_SOURCE = 0
internal const val SEARCH_HEADLINE = 1
internal const val SEARCH_SUMMARY = 2
internal const val SEARCH_NO_MATCH = 3

/**
 * The site's own name in an address: "arstechnica" from
 * https://feeds.arstechnica.com/…, "bbc" from bbc.co.uk. Without "www." or
 * "feeds." in front or ".com" and ".co.uk" behind, which nearly every address
 * shares: "com" would otherwise rank every source first, and typing "co" on
 * the way to "covid" would too. Cut by hand rather than parsed, as this runs
 * for every article on every keystroke.
 */
internal fun siteName(address: String): String {
    val labels = address.substringAfter("://").substringBefore('/').substringBefore('?').substringBefore(':')
        .lowercase().split('.').toMutableList()
    while (labels.size > 1 && labels.first() in HOST_PREFIXES) labels.removeAt(0)
    if (labels.size > 1) labels.removeAt(labels.lastIndex)
    if (labels.size > 1 && labels.last() in SECOND_LEVEL) labels.removeAt(labels.lastIndex)
    return labels.joinToString(".")
}

private val HOST_PREFIXES = setOf("www", "feeds", "feed", "rss", "m")
private val SECOND_LEVEL = setOf("co", "com", "org", "net", "ac", "gov", "edu")

private const val INVALIDATION_DEBOUNCE_MS = 300L

/** How long to let typing settle before rebuilding the list for a search. */
private const val SEARCH_DEBOUNCE_MS = 250L

/** A processed feed and the narrowing it was processed under. */
private data class ProcessedFeed(
    val articles: List<FeedItem>,
    val focusedSource: String?,
    val scope: FeedScope,
    val query: String,
    /** What there is to show, asked when [articles] is empty. */
    val holdings: FeedHoldings? = null,
)

/** The feed query's rows, and what it was asked for. */
private data class ScopedArticles(
    val articles: List<FeedItem>,
    val scope: FeedScope,
    val inPlace: Set<String> = emptySet(),
)

data class ArticleListState(
    val articles: List<FeedItem> = emptyList(),
    val isFilterModified: Boolean = false,
    val isSyncing: Boolean = false,
    /**
     * The one source these articles were narrowed to, or null for all of them.
     *
     * Carried here so the screen can tell a list built *for* the current
     * narrowing from the previous list still on its way out. See focusAnchor.
     */
    val focusedSource: String? = null,
    /** The search these articles answer, empty for the feed. Carried for the same reason. */
    val query: String = "",
    /**
     * False until the first list has come back from the database.
     *
     * The state starts with an empty list, and with twenty thousand articles
     * the first real one can take seconds. Without this the screen could not
     * tell "still loading" from "nothing there" and said "Nothing came back"
     * until the articles arrived (owner, 4 December 2026).
     */
    val loaded: Boolean = false,
    /** What to say while [articles] is empty and nothing is searched for. */
    val emptyReason: FeedEmptyReason = FeedEmptyReason.NothingFetched,
)

data class BookmarksState(
    val bookmarkedArticles: List<FeedItem> = emptyList(),
    val isSyncing: Boolean = false,
    /** The search these articles answer, empty for all that is saved. */
    val query: String = "",
    /** False until the first list has come back; see ArticleListState.loaded. */
    val loaded: Boolean = false,
    /** The category these articles are of, empty for all that is saved. */
    val category: Set<String> = emptySet(),
    /** Something is saved, and the category or the filter leaves none of it. */
    val filteredOut: Boolean = false,
    /** Something is saved, all of it from muted sources or categories. */
    val allMuted: Boolean = false,
)

/**
 * Keeps one source from filling the screen, without dropping anything.
 *
 * Top level and internal rather than a private method, so the guarantee that
 * a pin survives it can be tested directly. It is a pure function over a list
 * and never needed the view model's state.
 */
internal fun spreadSources(articles: List<FeedItem>, maxGapMs: Long = 0): List<FeedItem> {
    if (articles.size < MAX_CONSECUTIVE_FROM_SOURCE + 1) return articles

    val result = ArrayList<FeedItem>(articles.size)
    val deferred = ArrayDeque<FeedItem>()
    // How long the list was when a source first had a card held back.
    val heldFrom = HashMap<String, Int>()
    var lastSource: String? = null
    var run = 0

    fun take(item: FeedItem) {
        if (item.sourceId == lastSource) run++ else { lastSource = item.sourceId; run = 1 }
        result += item
    }

    articles.forEach { item ->
        // A pin is never deferred. This rule exists to stop one source
        // filling the screen, and it has no business overruling an
        // article the reader put at the top on purpose - pin four things
        // from one source and the last of them was being posted to the
        // bottom of the feed, which looks exactly like the pin not
        // working.
        if (item.pinned) {
            take(item)
            return@forEach
        }
        // Held back, but not past an article this much older (or newer, in an
        // oldest-first feed): the spreading moves an article a little, it
        // doesn't bury it. Without this the tail of All, where articles are
        // days apart, had a 3-day-old card below 6-day-old ones (Szept 748).
        if (maxGapMs > 0) {
            while (deferred.isNotEmpty() && abs(deferred.first().timeMillis - item.timeMillis) > maxGapMs) {
                take(deferred.removeFirst())
            }
        }
        // Anything held back that would break the current run goes first:
        // the whole point is to fill the gap rather than to leave one.
        val released = deferred.firstOrNull { it.sourceId != lastSource || run < MAX_CONSECUTIVE_FROM_SOURCE }
        if (released != null && item.sourceId == lastSource && run >= MAX_CONSECUTIVE_FROM_SOURCE) {
            deferred.remove(released)
            take(released)
        }
        if (item.sourceId == lastSource && run >= MAX_CONSECUTIVE_FROM_SOURCE) {
            deferred += item
            heldFrom.getOrPut(item.sourceId) { result.size }
        } else take(item)
    }
    // What is still held back goes on the end, in the order it arrived. More
    // than a run of it would be the very block this exists to prevent, so
    // that is dealt out among the cards it was held back past (Szept 851).
    val place by lazy { articles.withIndex().associate { (i, item) -> item.id to i } }
    deferred.groupBy { it.sourceId }.forEach { (source, left) ->
        if (left.size <= MAX_CONSECUTIVE_FROM_SOURCE) result += left
        else dealOut(result, left, from = heldFrom.getValue(source)) { place.getValue(it.id) }
    }
    return result
}

/**
 * Spreads [left], all from one source, evenly over the cards of [result]
 * after [from], where the first of that source was held back, together with
 * the few already let go there. In their own order, by [place]. With too few
 * other cards the runs are longer than usual, but as short as they can be.
 */
private fun dealOut(result: MutableList<FeedItem>, left: List<FeedItem>, from: Int, place: (FeedItem) -> Int) {
    val source = left.first().sourceId
    val tail = result.subList(from, result.size)
    val (same, others) = tail.partition { it.sourceId == source && !it.pinned }
    val cards = (same + left).sortedBy(place)
    tail.clear()
    if (others.isEmpty()) {
        result += cards
        return
    }
    var dealt = 0
    others.forEachIndexed { i, other ->
        result += other
        val upTo = (i + 1) * cards.size / others.size
        while (dealt < upTo) result += cards[dealt++]
    }
}

/**
 * Sorted by source or by title, each source's newest this many come on top of
 * the 500-row window, so an A–Z list has every source in it (Szept 765). Ten
 * is a screenful per source; with 127 sources it adds at most 1,270 rows.
 */
internal const val NAMED_SORT_PER_SOURCE = 10

/**
 * How far out of time order spreadSources may move an article: six hours.
 * Near the top that is dozens of cards, so the spreading works as before; at
 * the sparse tail it stops a held-back article landing days down the list.
 */
internal const val SPREAD_MAX_GAP_MS = 6 * 60 * 60_000L

/** Dismissals from one source in a week that add up to one "Less like this". */
internal const val DISMISSALS_PER_LESS = 3

/**
 * Which sources the feed's query covers: the chip, a focused source, and the
 * filter sheet's muted sources and categories, decided per source before the
 * 500-row window rather than per article after it.
 */
internal data class FeedScope(
    val chips: Set<String>,
    val searching: Boolean,
    val all: Boolean,
    val focused: String?,
    val muted: Set<String>,
    val mutedTags: Set<String>,
    /**
     * The category chosen on the chip row, even while a search or a focused
     * source sets [chips] aside. Carried with the rows so the screen can tell
     * a list for this chip from the previous one; see articleListState.
     */
    val requested: Set<String> = chips,
    /** Above 0: each source's newest this many as well; see NAMED_SORT_PER_SOURCE. */
    val perSource: Int = 0,
    /** What the database looks for; see [searchKey]. */
    val searchKey: String? = null,
    /** "Hide read articles", and each link shown once; see ArticleRepository.withPinnedAndCopies. */
    val hideRead: Boolean = false,
    val once: Boolean = false,
) {
    /** Anything that picks sources; otherwise one plain query over them all. */
    val narrowsSources: Boolean
        get() = chips.isNotEmpty() || focused != null || muted.isNotEmpty() || mutedTags.isNotEmpty()

    /**
     * Whether rows loaded for this hold what a feed of [source], or a search
     * for [query], is made of. An empty key brought every article.
     */
    fun covers(source: String?, query: String): Boolean {
        val key = searchKey(query)
        return (focused == null || focused == source) &&
            (searchKey == key || (searchKey == "" && key != null))
    }

    fun admits(feed: Feed): Boolean {
        val id = feed.id.toString()
        return when {
            focused != null && id != focused -> false
            id in muted -> false
            feed.tags.any { it in mutedTags } -> false
            chips.isNotEmpty() && feed.tags.none { it in chips } -> false
            all && !feed.showInAll -> false
            else -> true
        }
    }
}

/** Whether the filter sheet's muted sources and categories leave [item] out. */
private fun SortFilterModel.mutes(item: FeedItem): Boolean =
    // "Hide source" is permanent and survives a filter reset; sourcesFilter is
    // the filter sheet's scratchpad.
    item.sourceId in sourcesFilter ||
        // Any of the source's categories being muted hides it. This compared
        // the whole comma-separated tag string against the muted set, so
        // muting a category never hid a feed that had more than one.
        (tagsFilter.isNotEmpty() && item.feedTags.any { it in tagsFilter })

/**
 * An article of [source], for the name and icon above its articles. From Saved
 * when the feed has none: tapped there, on an article that has left the feed.
 */
internal fun cardOf(source: String?, feed: ArticleListState, saved: BookmarksState): FeedItem? =
    feed.articles.firstOrNull { it.sourceId == source }
        ?: saved.bookmarkedArticles.firstOrNull { it.sourceId == source }

/**
 * Why a feed of [scope] shows nothing.
 *
 * It was read off the settings: any sort but the usual one, or any category,
 * and an empty feed was the filter's doing; none of them, and nothing had come
 * back. With everything read and read articles hidden, neither is so, and
 * "Show all" and "Try again" changed nothing (Szept 1002).
 */
internal fun FeedHoldings.emptyReason(scope: FeedScope, isSyncing: Boolean): FeedEmptyReason = when {
    !anySource -> FeedEmptyReason.NoSources
    shown -> FeedEmptyReason.AllRead
    isSyncing && (awaited || !others) -> FeedEmptyReason.Syncing
    !others -> FeedEmptyReason.NothingFetched
    scope.narrowsSources -> FeedEmptyReason.FilteredOut
    else -> FeedEmptyReason.KeptOutOfAll
}
