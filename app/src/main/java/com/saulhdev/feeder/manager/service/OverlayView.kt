package com.saulhdev.feeder.manager.service

import com.saulhdev.feeder.data.content.asState
import com.saulhdev.feeder.utils.TIME_RELATIVE
import com.saulhdev.feeder.ui.overlay.LocalTimeFormat
import android.annotation.SuppressLint
import androidx.compose.runtime.mutableIntStateOf
import com.saulhdev.feeder.utils.SyncLog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.view.ContextThemeWrapper
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnAttach
import com.saulhdev.feeder.launcherpanel.OverlayController
import com.saulhdev.feeder.launcherpanel.PanelState
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.utils.TripOut
import com.saulhdev.feeder.MainActivity
import com.saulhdev.feeder.NeoApp
import com.saulhdev.feeder.R
import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.manager.sync.SyncRestClient
import com.saulhdev.feeder.ui.navigation.Routes
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.saulhdev.feeder.utils.AppLocales
import com.saulhdev.feeder.data.repository.SourcesRepository
import androidx.compose.ui.platform.LocalDensity
import com.saulhdev.feeder.data.db.models.FeedItem
import com.saulhdev.feeder.ui.overlay.FeedScaffold
import com.saulhdev.feeder.ui.overlay.gateLog
import com.saulhdev.feeder.ui.overlay.LocalFeedVisible
import com.saulhdev.feeder.utils.BrowserReadTimer
import com.saulhdev.feeder.utils.FrameWatch
import com.saulhdev.feeder.utils.extensions.openOutside
import com.saulhdev.feeder.utils.extensions.safeShareIntent
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import com.saulhdev.feeder.manager.glance.GlanceState
import com.saulhdev.feeder.manager.glance.GlanceStateHolder
import com.saulhdev.feeder.ui.theme.CardTheme
import com.saulhdev.feeder.ui.theme.OverlayTheme
import com.saulhdev.feeder.ui.theme.fontFamilyFor
import com.saulhdev.feeder.ui.theme.typographyFor
import com.saulhdev.feeder.ui.theme.OverlayThemeHolder
import com.saulhdev.feeder.ui.theme.WhisperMotion
import com.saulhdev.feeder.ui.theme.WhisperShapes
import com.saulhdev.feeder.utils.extensions.safeStartActivity
import com.saulhdev.feeder.utils.extensions.setCustomTheme
import com.saulhdev.feeder.utils.extensions.ownedViewModel
import com.saulhdev.feeder.ui.components.FeedEmptyReason
import com.saulhdev.feeder.viewmodels.ArticleListState
import com.saulhdev.feeder.viewmodels.ArticleListViewModel
import com.saulhdev.feeder.viewmodels.cardOf
import com.saulhdev.feeder.viewmodels.BookmarksState
import kotlinx.coroutines.CoroutineName
import com.saulhdev.feeder.manager.sync.clearStaleSyncNotice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.koin.java.KoinJavaComponent.inject
import kotlinx.coroutines.flow.first
import com.saulhdev.feeder.utils.openedSyncDue

class OverlayView(val context: Context) :
    OverlayController(context, R.style.AppTheme, R.style.WindowTheme),
    KoinComponent, OverlayBridge.OverlayBridgeCallback {
    private lateinit var themeHolder: OverlayThemeHolder
    private val syncScope = CoroutineScope(Dispatchers.IO) + CoroutineName("NeoFeedSync")
    private val mainScope = CoroutineScope(Dispatchers.Main)

    /**
     * What the panel watches: the view model's lists and the preferences that
     * restyle it. Ended with the panel, unlike [syncScope], whose syncs are left
     * to finish. These used to run in syncScope and so outlived every panel,
     * each still holding its view model (Szept 671).
     *
     * On the main thread, the one that draws: a value that comes in on another
     * while a list is being laid out can stay undrawn (Szept 1038).
     */
    private val panelScope = CoroutineScope(Dispatchers.Main) + CoroutineName("NeoFeedPanel")
    private var frameWatch: Job? = null
    // Kept in the panel's own store and cleared with it; see ownedViewModel.
    private val viewModel: ArticleListViewModel by lazy { composeHost.ownedViewModel() }
    private val articles: SyncRestClient by inject(SyncRestClient::class.java)
    val prefs: FeedPreferences by inject()
    private val sourcesRepo: SourcesRepository by inject()
    private val articleRepo: ArticleRepository by inject()
    private val composeHost = OverlayComposeHost()

    /**
     * The Material 3 scheme the overlay is currently drawn with.
     *
     * Compose content and the legacy View code both derive from this one value,
     * so they cannot disagree. It replaces an earlier stopgap that tracked only
     * whether the background was dark; see OverlayTheme.
     */
    private val overlayScheme = mutableStateOf(
        OverlayTheme.schemeFor(context, "auto_system", dynamic = true)
    )

    private var feedAdded = false

    /**
     * Whether the panel is in front of the user, for [LocalFeedVisible].
     *
     * The Compose host cannot answer this - see OverlayComposeHost, whose
     * lifecycle is RESUMED for the overlay's whole lifetime because upstream
     * gives us no pause to hook. [setState] does report it, so that is where
     * this comes from.
     *
     * Anything other than CLOSED counts as visible, rather than only the two
     * open states: a drag that the launcher never resolves into an open would
     * otherwise leave the panel on screen and this stuck false, silently
     * switching off everything that depends on it.
     */
    private val panelVisible = mutableStateOf(false)

    /** Whether the panel has been all the way open since it last closed. */
    private var wasOpened = false

    /**
     * The feed and Saved, mirrored from the view model into Compose state.
     *
     * Each kept whole. The articles, and the source and the search they were
     * made for, have to change together, and this is written off the main
     * thread: one by one, the page could be drawn between two of them. See
     * FocusAnchor.
     */
    private val feedState = mutableStateOf(ArticleListState())
    private val savedState = mutableStateOf(BookmarksState())
    /** Whisper's language now; checked on resume and on opening. See AppLocales. */
    private val locales = mutableStateOf(AppLocales.current(context))

    /** Typeface preference, mirrored so the overlay matches the app. */
    private val overlayFont = mutableStateOf(prefs.appFont.getValue())

    /**
     * Overlay background transparency, mirrored from preferences.
     *
     * onScroll runs on every frame of the launcher's swipe, and reading this
     * from DataStore there blocked each frame on a disk read.
     */
    @Volatile
    private var overlayAlpha = prefs.overlayTransparency.getValue()

    /**
     * Whether to write the debug trace, asked each time rather than kept.
     *
     * This was read once, at construction. The overlay is created when the
     * launcher binds and lives until it unbinds, so turning Debugging on in
     * settings had no effect on an overlay that already existed - which is
     * every overlay, since the launcher binds long before anybody goes
     * looking for a setting. A trace that only works if you enabled it before
     * the thing you want to trace started is not a trace.
     *
     * `peek` reads the in-memory cache and never touches the disk, so this
     * keeps the property the original caching was there for: onClientMessage
     * runs on the main thread while the panel is being dragged, and a
     * blocking DataStore read there was stalling the one frame that must not
     * stall.
     */
    private val debugLogging: Boolean
        get() = prefs.debugging.peekOrDefault()

    /** Last colour handed to the window, so repeat frames do no work. */
    private var lastBackgroundColor: Int? = null

    /** Weather, sunset and counts for the strip above the categories. */
    private val glanceHolder: GlanceStateHolder by inject()
    private val glanceState = mutableStateOf(GlanceState())
    private val showBookmarks = mutableStateOf(false)

    /** The source hidden most recently, so the feed can offer the way back. */
    private val hiddenSourceState = mutableStateOf<FeedItem?>(null)
    private val dismissedState = mutableStateOf<FeedItem?>(null)

    /** Mirrored from the view model, which owns the query the feed is filtered by. */
    private val searchQuery = mutableStateOf("")

    /**
     * Whether the sort-and-filter sheet is showing.
     *
     * Held here rather than inside the composition so that the hardware back
     * gesture can close the sheet instead of the whole panel - the sheet is
     * drawn in this window's own Compose tree, so nothing else knows it is up.
     */
    private val filterSheetOpen = mutableStateOf(false)

    /** Whether the header has been swapped for the search field. */
    private val searching = mutableStateOf(false)

    /**
     * The one source the panel is narrowed to, or null for all of them.
     *
     * The panel resolves its own ArticleListViewModel, so this is independent
     * of whatever the app is showing - confirmed rather than assumed, since a
     * shared one would let a filter set in the app quietly narrow somebody's
     * home screen. See ViewModelSharingTest.
     */
    private val focusedSource = mutableStateOf<String?>(null)

    /** The article a source was tapped on, to open its articles at. */
    private val focusAnchor = mutableStateOf<String?>(null)

    /**
     * System bar insets, in pixels, as reported to the overlay's root view.
     *
     * Passed into Compose rather than read there via WindowInsets: this window
     * is created against the launcher's token with an unusual flag set, and the
     * overlay's own inset listener is the value already known to be right.
     */
    private val topInsetPx = mutableIntStateOf(0)
    private val bottomInsetPx = mutableIntStateOf(0)
    private val leftInsetPx = mutableIntStateOf(0)
    private val rightInsetPx = mutableIntStateOf(0)

    private var pendingCloseOnResume = false

    /**
     * Set while an activity this overlay started is in front of the launcher.
     *
     * Tapping an article showed the home screen wallpaper and then the
     * browser, and backing out of the browser landed on the home screen rather
     * than on the feed: the launcher says when it is paused, stopped, started
     * and resumed, and the panel closes on each; see [onLauncherState]. All
     * four are consequences of us starting the activity, so while this is set
     * they are ignored. It cannot be a short time window: the user is in the
     * browser for as long as they like, and the resume arrives at the end of
     * that.
     *
     * Only those. A close that is asked for, by Home, by Back on the page or
     * by the launcher itself, is one: ignoring them all left the page open
     * after Home was pressed in an article (Szept 1008).
     */
    private var keepingPanelForOurLaunch = false

    /** Whether the launcher is on the screen itself, as far as it says: not all of them do. */
    private var launcherInFront = true
    private var launchCheck: Job? = null

    /** See [TripOut]. */
    private val trip = TripOut()

    /** Closed behind something the page opened: what was read goes when the page opens again. */
    private var tidyWhenOpened = false

    /**
     * Starts an activity and leaves the panel open behind it.
     *
     * Every launch from the overlay goes through here, not only opening an
     * article: a share sheet or the settings screen appearing over the feed
     * has the same reason to leave the feed underneath it.
     */
    private inline fun launchKeepingPanel(block: () -> Unit) {
        keepingPanelForOurLaunch = true
        trip.begins()
        block()
        // With no app to open the link, the launcher never leaves, and there
        // is nothing to come back from.
        launchCheck?.cancel()
        launchCheck = mainScope.launch {
            delay(LAUNCH_SHOWS_MS)
            if (launcherInFront) keepingPanelForOurLaunch = false
        }
    }

    private lateinit var rootView: View

    // Deprecated for apps to send since Android 12; the system still sends it
    // when something else takes the screen, which is the case wanted here.
    @Suppress("DEPRECATION")
    private val closeSystemDialogsReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, intent: Intent?) {
            if (intent?.action != Intent.ACTION_CLOSE_SYSTEM_DIALOGS) return
            // Something else taking the screen is worth closing for. Us taking
            // it is not - see keepingPanelForOurLaunch - until Home is pressed.
            if (keepingPanelForOurLaunch && intent.getStringExtra("reason") != "homekey") return
            closePanelIfNeeded(1)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Owners must exist before any Compose content is added on window attach.
        // slidingPanelLayout is the load-bearing one: it is what Compose resolves
        // as the window's content child, and owners placed below it are not found.
        // Both it and the container are assigned before this runs. See
        // OverlayComposeHost.attachTo for why the node matters.
        composeHost.onCreate()
        composeHost.attachTo(this.slidingPanelLayout, this.container)

        rootView = View.inflate(
            ContextThemeWrapper(this, R.style.AppTheme),
            R.layout.overlay_layout,
            this.container
        )
        val mainContainer = rootView.findViewById<ViewGroup>(R.id.overlay_root)

        themeHolder = OverlayThemeHolder(this)

        val bgColor = themeHolder.currentTheme.get(CardTheme.Colors.OVERLAY_BG.ordinal)
        getWindow().setBackgroundDrawable((bgColor and 0x00ffffff).toDrawable())

        initInsets()
        // Compose content can only go in once the window exists, and the attach
        // itself is the reliable signal for that - unlike onResume. post() keeps
        // the insertion out of the attach traversal, where mutating the hierarchy
        // is unsafe.
        rootView.doOnAttach { it.post { initFeed() } }
        // Automatic, so it waits for what the scheduled sync waits for; see
        // SyncRestClient.syncAllFeedsWhenAllowed.
        syncWhenAllowed()
        // Frame times for the diagnostics trace, while Debugging is on.
        frameWatch = mainScope.launch { FrameWatch.watch(getWindow(), prefs.debugging.get()) }

        panelScope.launch {
            viewModel.articleListState.collect { feedState.value = it }
        }
        panelScope.launch {
            viewModel.bookmarksState.collect { savedState.value = it }
        }
        panelScope.launch {
            viewModel.recentlyHidden.collect { hiddenSourceState.value = it }
        }
        panelScope.launch {
            viewModel.recentlyDismissed.collect { dismissedState.value = it }
        }
        panelScope.launch {
            viewModel.searchQuery.collect { searchQuery.value = it }
        }
        panelScope.launch {
            viewModel.focusedSource.collect { focusedSource.value = it }
        }
        panelScope.launch {
            viewModel.focusAnchor.collect { focusAnchor.value = it }
        }
        panelScope.launch {
            prefs.appFont.get().collect { overlayFont.value = it }
        }
        panelScope.launch {
            prefs.overlayTransparency.get().collect { overlayAlpha = it }
        }
        panelScope.launch {
            prefs.pureBlack.get().drop(1).collect { updateTheme() }
        }
        panelScope.launch {
            glanceHolder.state.collect { glanceState.value = it }
        }
        // Ready for the first time the page is opened. After that: setState.
        glanceHolder.refreshIfStale()
        panelScope.launch {
            prefs.overlayTheme.get().collect { applyNewTheme(it) }
        }
        // Dynamic colour now feeds the overlay's scheme too, so a change to it
        // has to rebuild the theme exactly as a theme-mode change does.
        panelScope.launch {
            prefs.dynamicColor.get().drop(1).collect { updateTheme() }
        }
        NeoApp.bridge.setCallback(this)

        @Suppress("DEPRECATION")
        val filter = IntentFilter(Intent.ACTION_CLOSE_SYSTEM_DIALOGS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(closeSystemDialogsReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(closeSystemDialogsReceiver, filter)
        }
    }

    override fun onLauncherState(state: Int) {
        launcherInFront = state and 2 != 0
        if (debugLogging) gateLog("launcher state $state, ours in front: $keepingPanelForOurLaunch")
        when {
            !keepingPanelForOurLaunch -> super.closePanelIfNeeded(state and 1)
            // The end of the trip: the panel is left open, and the feed exactly
            // where the article was tapped from.
            launcherInFront -> {
                keepingPanelForOurLaunch = false
                if (trip.ends()) articleRepo.letReadGo()
            }
        }
    }

    override fun closePanelIfNeeded(flags: Int) {
        if (debugLogging) gateLog("asked to close: $flags")
        // At once while what we opened is still in front: sliding out is for a
        // page that can be seen.
        super.closePanelIfNeeded(if (keepingPanelForOurLaunch && !launcherInFront) 0 else flags)
    }

    override fun onBackPressed() {
        // The last one opened first. A search can be started in Saved, and a
        // source tapped among its results, but none of them the other way
        // round: a source's own bar has no search button.
        when {
            filterSheetOpen.value -> filterSheetOpen.value = false
            // Asked of the view model: the copy here follows a moment later,
            // and a second Back in that moment closed the source once more.
            viewModel.focusedSource.value != null -> viewModel.clearFocusedSource()
            searching.value -> {
                searching.value = false
                viewModel.setSearchQuery("")
            }
            showBookmarks.value -> showSaved(false)
            else -> super.onBackPressed()
        }
    }

    /** Read later or the feed. The chip chosen in Read later ends with it; see savedCategory. */
    private fun showSaved(on: Boolean) {
        showBookmarks.value = on
        if (!on) viewModel.setSavedCategory(emptySet())
    }

    override fun onResume() {
        super.onResume()
        locales.value = AppLocales.current(context)
        // Backstop only. onResume is not guaranteed here: upstream fires it from
        // updateActivityState(), i.e. when the launcher signals a resume, which a
        // swipe into the overlay does not necessarily do. The attach hook set up
        // in onCreate is what actually drives this; both are idempotent.
        if (rootView.isAttachedToWindow) initFeed()
        if (panelVisible.value) glanceHolder.refreshIfStale()
        // The launcher signalling a resume is the closest thing this surface
        // has to "the reader is back", and coming back from a browser is
        // exactly that. setState covers the case where the panel was closed
        // during the trip; this covers the case where it was left open.
        settleBrowserRead()
        if (pendingCloseOnResume) {
            pendingCloseOnResume = false
            closePanelIfNeeded(1)
        }
    }

    private fun updateTheme(force: String? = null) {
        // The feed reads overlayScheme directly, so setting the scheme is the
        // whole update; there are no View widgets left here to re-tint.
        setTheme(force)
    }

    private fun setTheme(force: String?) {
        val scheme = OverlayTheme.schemeFor(
            context = context,
            mode = force ?: prefs.overlayTheme.getValue(),
            // Previously ignored on this surface: the overlay always read the
            // dynamic system colours regardless of what the user had chosen.
            dynamic = prefs.dynamicColor.getValue(),
            pureBlack = prefs.pureBlack.getValue(),
        )
        overlayScheme.value = scheme
        themeHolder.setTheme(
            with(OverlayTheme) { scheme.toCardColors(OverlayTheme.isLight(scheme)) }
        )
        setCustomTheme()
    }

    // The platform's private bar sizes, read by name: only the stand-in for a
    // window that has not reported its insets. See windowReportedBottom.
    @SuppressLint("InternalInsetResource", "DiscouragedApi")
    private fun getStatusBarHeight(): Int {
        val resourceId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resourceId > 0) context.resources.getDimensionPixelSize(resourceId) else 0
    }

    @SuppressLint("InternalInsetResource", "DiscouragedApi")
    private fun getNavigationBarHeight(): Int {
        val resourceId =
            context.resources.getIdentifier("navigation_bar_height", "dimen", "android")
        return if (resourceId > 0) context.resources.getDimensionPixelSize(resourceId) else 0
    }

    /**
     * Whether this window has reported its bottom edge yet.
     *
     * The platform's own bar sizes are not an API, only a stand-in for a
     * window that says nothing, which some launchers' overlay windows do.
     * They were the floor for every edge, always, so with gesture navigation
     * the bottom kept the old 48 dp button bar's room above a bar a third of
     * that. Now an edge the window has reported is taken from the window, and
     * the stand-in holds only until it has. The top is different: see
     * [panelTopInset].
     */
    private var windowReportedBottom = false

    private fun applyInsets(statusBarTop: Int, navBarBottom: Int, left: Int = 0, right: Int = 0) {
        if (navBarBottom > 0) windowReportedBottom = true
        topInsetPx.intValue = panelTopInset(statusBarTop, getStatusBarHeight())
        bottomInsetPx.intValue = if (windowReportedBottom) navBarBottom else getNavigationBarHeight()
        // The sides, which were measured and then dropped: in landscape the
        // navigation bar and a cutout sit there.
        leftInsetPx.intValue = left
        rightInsetPx.intValue = right
    }

    private fun initInsets() {
        applyInsets(getStatusBarHeight(), getNavigationBarHeight())

        ViewCompat.setOnApplyWindowInsetsListener(rootView) { _, windowInsets ->
            val insets = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            // The status bar's place even while it is hidden, behind a
            // full-screen video say: it comes back over the feed.
            val barTop = windowInsets.getInsetsIgnoringVisibility(WindowInsetsCompat.Type.statusBars()).top
            applyInsets(maxOf(insets.top, barTop), insets.bottom, insets.left, insets.right)
            windowInsets
        }

        rootView.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                ViewCompat.requestApplyInsets(v)
            }

            override fun onViewDetachedFromWindow(v: View) {}
        })
    }


    /**
     * Adds the Compose feed, once, after the overlay's window exists.
     *
     * Deliberately not done in [onCreate]: composition is created when a
     * ComposeView attaches to a window, and during onCreate the overlay's window
     * has not been added yet, so the attach - and any failure in it - would
     * happen inside upstream's Java setup where it cannot be caught. Adding the
     * view to an already-attached parent makes the attach synchronous, so a
     * failure is catchable here.
     */
    private fun initFeed() {
        if (feedAdded) return
        val host = rootView.findViewById<ViewGroup>(R.id.feed_host) ?: return
        feedAdded = true

        try {
            host.addView(ComposeView(host.context).apply { setFeedContent() })
        } catch (t: Throwable) {
            Log.e("OverlayView", "Feed failed to compose", t)
            host.removeAllViews()
        }
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    private fun ComposeView.setFeedContent() {
        setContent {
            // The language as it is now, not as it was when the launcher
            // connected: see AppLocales.
            val base = LocalContext.current
            val localized = remember(locales.value) { AppLocales.localized(base, locales.value) }
            CompositionLocalProvider(
                LocalContext provides localized,
                LocalConfiguration provides localized.resources.configuration,
            ) {
            MaterialExpressiveTheme(
                colorScheme = overlayScheme.value,
                motionScheme = WhisperMotion,
                typography = typographyFor(fontFamilyFor(overlayFont.value)),
                shapes = WhisperShapes,
            ) {
                val density = LocalDensity.current
                val categories by sourcesRepo.sharedTags.collectAsState()
                val selected by prefs.categoryFilter.asState()
                val savedCategory by viewModel.savedCategory.collectAsState()
                val layout by prefs.feedLayout.asState()
                val timeFormat by prefs.timeFormat.get()
                    .collectAsState(initial = TIME_RELATIVE)
                val feed = feedState.value
                val bookmarked = savedState.value
                // A source tapped in Saved takes its place, but not before its
                // articles are here.
                val saved = showBookmarks.value &&
                    (focusedSource.value == null || focusedSource.value != feed.focusedSource)

                CompositionLocalProvider(
                    LocalFeedVisible provides panelVisible.value,
                    LocalTimeFormat provides timeFormat,
                ) {
                    FeedScaffold(
                        articles = if (saved) bookmarked.bookmarkedArticles else feed.articles,
                        isSaved = saved,
                        query = if (saved) bookmarked.query else feed.query,
                        savedCategory = if (saved) bookmarked.category else emptySet(),
                        appliedFocus = feed.focusedSource.takeUnless { saved },
                        isLoaded = if (saved) bookmarked.loaded else feed.loaded,
                        emptyReason = when {
                            !saved -> feed.emptyReason
                            bookmarked.filteredOut -> FeedEmptyReason.FilteredOut
                            else -> null
                        },
                        onShowAll = if (saved) viewModel::showAllSaved else null,
                        categories = categories,
                        selectedCategories = if (saved) savedCategory else selected,
                        isRefreshing = feed.isSyncing,
                        isFilterActive = feed.isFilterModified,
                        isShowingBookmarks = showBookmarks.value,
                        glanceState = glanceState.value,
                        topInset = with(density) { topInsetPx.intValue.toDp() },
                        bottomInset = with(density) { bottomInsetPx.intValue.toDp() },
                        // Left and right as the window has them, whatever the
                        // language's direction.
                        leftInset = with(density) { leftInsetPx.intValue.toDp() },
                        rightInset = with(density) { rightInsetPx.intValue.toDp() },
                        // setValue blocks on the datastore write, so keep it off the
                        // main thread; the feed updates through the existing flow.
                        onCategoriesChange = {
                            if (saved) viewModel.setSavedCategory(it)
                            else syncScope.launch { prefs.categoryFilter.setValue(it) }
                        },
                        // Asked for, so it goes now whatever the switches say.
                        onRefresh = { syncNow() },
                        onArticleClick = { openArticle(it) },
                        onBookmark = { item, on -> viewModel.bookmarkArticle(item.id, on) },
                        onShare = {
                            launchKeepingPanel {
                                context.safeShareIntent(it.link, it.contentTitle)
                            }
                        },
                        onArticleSeen = { viewModel.markReadOnScroll(it.id) },
                        onArticleDwell = viewModel::addDwell,
                        onDwellFlush = viewModel::flushDwell,
                        onPin = { item, pinned -> viewModel.setPinned(item.id, pinned) },
                        onMoreLikeThis = { viewModel.recordAffinity(it.sourceId, 1) },
                        onLessLikeThis = { viewModel.recordAffinity(it.sourceId, -1) },
                        onHideSource = { viewModel.hideSource(it) },
                        onDismissStory = { viewModel.dismissStory(it.id) },
                        hiddenSource = hiddenSourceState.value,
                        onUndoHideSource = { viewModel.undoHideSource() },
                        onDismissHideSource = { viewModel.forgetHiddenSource() },
                        onNotInterested = { viewModel.notInterested(it) },
                        dismissed = dismissedState.value,
                        onUndoNotInterested = { viewModel.undoNotInterested() },
                        onForgetDismissed = { viewModel.forgetDismissed() },
                        dismissedToday = viewModel.dismissedToday,
                        onBringBack = { viewModel.bringBack(it) },
                        layout = layout,
                        isFilterSheetOpen = filterSheetOpen.value,
                        onFilterSheetOpenChange = { filterSheetOpen.value = it },
                        searchQuery = searchQuery.value,
                        onSearchQueryChange = {
                            // Here at once: the view model's comes back a moment
                            // later, and a field drawn in between with the old
                            // text puts the cursor back to where that ends, so
                            // letters from a keyboard with keys changed places
                            // (Szept 1072).
                            searchQuery.value = it
                            viewModel.setSearchQuery(it)
                        },
                        isSearching = searching.value,
                        focusedSource = focusedSource.value,
                        focusedCard = remember(focusedSource.value, feed.articles, bookmarked.bookmarkedArticles) {
                            cardOf(focusedSource.value, feed, bookmarked)
                        },
                        focusAnchor = focusAnchor.value,
                        onFocusSource = viewModel::focusSource,
                        onClearFocusedSource = viewModel::clearFocusedSource,
                        onSearchingChange = {
                            searching.value = it
                            if (!it) viewModel.setSearchQuery("")
                        },
                        // Replaces a click handler that started a new collector on the
                        // view model every press without ever cancelling the previous
                        // one; both lists are now collected once and simply chosen
                        // between here.
                        onBookmarksClick = { showSaved(!showBookmarks.value) },
                        onSettings = {
                            launchKeepingPanel {
                                context.safeStartActivity(
                                    MainActivity.navigateIntent(context, Routes.SETTINGS)
                                )
                            }
                        },
                        onSetLocation = {
                            launchKeepingPanel {
                                context.safeStartActivity(
                                    MainActivity.navigateIntent(context, Routes.GLANCE_LOCATION)
                                )
                            }
                        },
                        onAccount = {
                            launchKeepingPanel {
                                context.safeStartActivity(
                                    MainActivity.navigateIntent(context, Routes.ACCOUNT)
                                )
                            }
                        },
                    )
                }
            }
            }
        }
    }

    private fun openArticle(item: FeedItem) {
        // Counts on the glance row have to reflect reading done here too, not
        // only in the app - this is the surface most articles are opened from.
        // Tapping a second article is itself proof the reader came back from
        // the first. Cheap, and it catches the trip that neither resume nor a
        // panel-state change happened to report.
        settleBrowserRead()
        syncScope.launch { viewModel.markOpened(item.id) }
        // No place recorded for the tap: where the reader stopped scrolling
        // already is one, card and pixel, and recording the tapped article at
        // the top moved the feed by up to a card on the way back (Szept 483).
        launchKeepingPanel {
            val mode = FeedPreferences.openModeFor(item.feed.openMode, prefs.articleOpenMode.getValue())
            if (FeedPreferences.opensOutside(mode, item.link)) {
                // No lifecycle to tick against once the browser is in front,
                // so the trip away is the measurement. See BrowserReadTimer.
                BrowserReadTimer.left(item.id)
                // With Whisper's feed beneath, started in the same go, so
                // closing the tab or the browser lands on the feed rather than
                // on Lawnchair, which has gone to the home screen by then
                // (Szept 474). In one go rather than the app first, so the
                // feed is only built when it is shown and does not flash up
                // on the way in (Szept 477).
                context.openOutside(item.link, mode, beneath = MainActivity.underTabIntent(context))
            } else {
                context.safeStartActivity(
                    MainActivity.navigateIntent(context, "${Routes.ARTICLE_VIEW}/${item.id}")
                )
            }
        }
    }

    override fun onDestroy() {
        frameWatch?.cancel()
        isPageOpen = false
        try {
            context.unregisterReceiver(closeSystemDialogsReceiver)
        } catch (_: Exception) {
        }
        panelScope.cancel()
        composeHost.onDestroy()
        super.onDestroy()
        NeoApp.bridge.setCallback(null)
    }

    override fun setState(newState: PanelState) {
        val was = panelState
        super.setState(newState)
        panelVisible.value = newState != PanelState.CLOSED
        if (panelVisible.value) locales.value = AppLocales.current(context)
        // Coming back to the launcher from a browser reopens the panel, and on
        // this surface there is no Activity whose resume could notice. Settling
        // is idempotent, so the app's own hook firing as well costs nothing.
        if (panelVisible.value) settleBrowserRead()
        // Opening the panel is "the reader is back" on this surface, as the
        // app's resume is in MainActivity: a left-over "Syncing" notice comes
        // down. See clearStaleSyncNotice.
        isPageOpen = panelVisible.value
        if (was == PanelState.CLOSED && panelVisible.value) {
            if (tidyWhenOpened) articleRepo.letReadGo()
            tidyWhenOpened = false
            syncScope.launch { runCatching { clearStaleSyncNotice(context.applicationContext) } }
            // The page is made once, when the launcher connects, and that was
            // the only time the weather and the day were looked at (Szept 1007).
            glanceHolder.refreshIfStale()
        }
        if (isOpen) wasOpened = true
        if (newState == PanelState.CLOSED) {
            // With "Hide", what was read goes as the reader leaves (GitHub #41).
            // Not behind an article: Whisper's own feed may be the way back.
            if (wasOpened) {
                if (keepingPanelForOurLaunch) tidyWhenOpened = true else articleRepo.letReadGo()
            }
            trip.ends()
            keepingPanelForOurLaunch = false
            // Closing the panel is the reader leaving the feed: what arrives
            // from now on is "new" next time. See newSinceSeen. A swipe that
            // only touched its edge has seen nothing.
            if (wasOpened) prefs.feedSeenAt.set(System.currentTimeMillis())
            wasOpened = false
        }
        // The other half of the read-on-scroll gate, under the same tag as
        // ReadOnScroll's own trace. If a launcher never calls this, that gate
        // is stuck shut and the tracker silently does nothing - which a
        // diagnostics report with no panel lines in it says plainly.
        if (debugLogging) gateLog("panel $was -> $newState")
    }

    /**
     * Records a read that happened in an external browser, if one did.
     *
     * Everything uncertain - no trip outstanding, one longer than the limit,
     * one already settled by the other hook - comes back null from the timer
     * and writes nothing.
     */
    private fun settleBrowserRead() {
        val (id, millis) = BrowserReadTimer.settle() ?: return
        syncScope.launch { viewModel.addReading(id, millis) }
    }

    override fun onScroll(f: Float) {
        super.onScroll(f)

        val bgColor = themeHolder.currentTheme.get(CardTheme.Colors.OVERLAY_BG.ordinal)
        val alpha = if (f <= 0f) 0f else overlayAlpha
        val color = (alpha * 255.0f).toInt() shl 24 or (bgColor and 0x00ffffff)
        if (color == lastBackgroundColor) return
        lastBackgroundColor = color
        getWindow().setBackgroundDrawable(color.toDrawable())
    }

    override fun onClientMessage(action: String) {
        // Read once at construction, not per message. Every preference read
        // goes through runBlocking on a DataStore, so this was a disk read on
        // the main thread each time the launcher said anything - including the
        // message that arrives as the panel is being swiped open, which is the
        // one frame that must not stall. Whether debug logging is on is not
        // something that needs to be true within one panel open.
        if (debugLogging) {
            Log.d("OverlayView", "New message by OverlayBridge: $action")
        }
        if (action == "openContentView" && !keepingPanelForOurLaunch) {
            pendingCloseOnResume = true
        }
    }

    override fun applyNewTheme(value: String) {
        updateTheme(value)
    }

    override fun applyNewTransparency(value: Float) {
        // A blocking write on the main thread, driven by a message from the
        // launcher while the panel is being dragged.
        themeHolder.prefs.overlayTransparency.set(value)
    }

    override fun applyCompactCard(value: Boolean) {
        // Upstream swapped the RecyclerView's adapter here to switch card
        // density. There is no adapter now, and "compact" is really one of the
        // layout modes the design calls for (Cards, Magazine, List, Mosaic),
        // so it belongs with those rather than as a lone boolean. The callback
        // stays wired and refreshes; the density itself does nothing until the
        // layout modes land. It is not currently reachable from settings.
        // A launcher callback, not a request from the reader.
        syncWhenAllowed()
    }

    /**
     * Only when the feed is stale, by the rule the app uses when opened
     * (openedSyncDue). The launcher recreates the panel on every cold start,
     * and ten restarts in six minutes made ten server calls (Szept 762).
     */
    private fun syncWhenAllowed() {
        syncScope.launch {
            runCatching {
                val newest = sourcesRepo.newestSync.first()
                if (openedSyncDue(System.currentTimeMillis(), newest, prefs.syncFrequency.getValue())) {
                    articles.syncAllFeedsWhenAllowed()
                }
            }
        }
    }

    /** Pull to refresh: asked for, so it runs whatever the sync switches say. */
    private fun syncNow() {
        syncScope.launch {
            articles.syncAllFeeds(origin = SyncLog.ORIGIN_PULL_PANEL)
        }
    }

    companion object {
        /** The launcher page is open, perhaps behind something it opened. */
        @Volatile
        var isPageOpen = false
            private set
    }
}

/** By now something that was going to open is in front of the launcher. */
private const val LAUNCH_SHOWS_MS = 3_000L

/**
 * The room to leave above the feed in the launcher's panel, in pixels.
 *
 * Never none. The panel lies over the home screen, which has a status bar,
 * yet its window can report a top of 0 after having reported the bar. That
 * was believed, and the header sat under the clock (Szept 974).
 */
internal fun panelTopInset(reported: Int, platformBar: Int): Int =
    if (reported > 0) reported else platformBar
