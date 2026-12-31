package com.saulhdev.feeder

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import androidx.navigation.compose.rememberNavController
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.data.content.FeedPreferences.Companion.prefsModule
import com.saulhdev.feeder.data.db.ID_ALL
import com.saulhdev.feeder.data.db.NeoFeedDb
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.manager.sync.syncFeeds
import com.saulhdev.feeder.ui.navigation.LocalNavController
import com.saulhdev.feeder.ui.theme.AppTheme
import com.saulhdev.feeder.utils.whisperHasNetwork
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.koin.java.KoinJavaComponent
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowNetworkCapabilities
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * The app's own repositories, preferences and view models on an empty
 * database in memory, for tests of what they do together.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w400dp-h1600dp-mdpi")
abstract class WithAppData {
    protected val context: Application = ApplicationProvider.getApplicationContext()
    protected val db: NeoFeedDb =
        Room.inMemoryDatabaseBuilder(context, NeoFeedDb::class.java).allowMainThreadQueries().build()
    protected val prefs: FeedPreferences get() = get()

    @Before
    fun startApp() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
        startKoin {
            androidContext(context)
            modules(
                prefsModule, coreModule, dataModule, modelModule,
                module {
                    single<NeoFeedDb> { db }
                    single<Context> { context }
                },
            )
        }
    }

    @After
    fun stopApp() {
        clear(models)
        // Written up to five seconds later otherwise, into a closed database,
        // which fails whichever test is running by then.
        runBlocking { GlobalContext.getOrNull()?.get<ArticleRepository>()?.flushDwell() }
        db.close()
        stopKoin()
    }

    private val models = ViewModelStore()

    protected inline fun <reified T : Any> get(): T = KoinJavaComponent.get<T>(T::class.java).also(::keep)

    @PublishedApi
    internal fun keep(made: Any) {
        if (made is ViewModel) models.put("${made.hashCode()}", made)
    }

    /**
     * Ends the view models in [store] and waits until they have. They go on
     * watching the database after it is closed otherwise, and the error that
     * gives fails whichever test runs next.
     */
    protected fun clear(store: ViewModelStore) {
        val running = store.keys().mapNotNull { store[it]?.viewModelScope?.coroutineContext?.job }
        store.clear()
        waitFor("the view models to stop") { running.all { it.isCompleted } }
    }

    protected fun sql(statement: String) = db.openHelper.writableDatabase.execSQL(statement)

    /** The first column of every row [query] gives. */
    protected fun strings(query: String): List<String> = db.openHelper.readableDatabase.query(query).use { c ->
        buildList { while (c.moveToNext()) add(c.getString(0) ?: "null") }
    }

    protected fun feed(id: Long, title: String = "Source $id", enabled: Int = 1, url: String = "https://example.org/$id", tag: String = "") = sql(
        "INSERT INTO Feeds (id, title, description, url, feedImage, lastSync, alternateId, fullTextByDefault, tag, currentlySyncing, isEnabled) " +
                "VALUES ($id, '$title', '', '$url', '', 0, 0, 0, '$tag', 0, $enabled)"
    )

    protected fun article(
        uuid: String, title: String = "Title $uuid", feedId: Long = 1, saved: Int = 0, pinned: Int = 0,
        readAt: Long = 0, at: Long = 1000, link: String? = null, snippet: String = "",
    ) = sql(
        "INSERT INTO Article (uuid, guid, title, plainTitle, plainSnippet, description, feedId, firstSyncedTime, primarySortTime, categories, pinned, bookmarked, readAt, pubDateV2, link) " +
                "VALUES ('$uuid', '$uuid', '$title', '$title', '$snippet', '', $feedId, $at, $at, '[]', $pinned, $saved, $readAt, $at, ${link?.let { "'$it'" } ?: "NULL"})"
    )

    /**
     * Gives the phone a connection, or takes it away. It has none to begin
     * with. [online] false is Wi-Fi with no internet behind it.
     */
    protected fun connected(on: Boolean, online: Boolean = on) {
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        val network = ShadowNetworkCapabilities.newInstance()
        if (on) shadowOf(network).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        if (online) shadowOf(network).addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        shadowOf(connectivity).setNetworkCapabilities(connectivity.activeNetwork, network)
        check(whisperHasNetwork(context) == on)
    }

    /** Waits for work on other threads, up to five seconds. */
    protected fun waitFor(what: String, done: () -> Boolean) {
        val until = System.nanoTime() + 5_000_000_000
        while (!done()) {
            check(System.nanoTime() < until) { "Still waiting for: $what" }
            Thread.sleep(20)
            ShadowLooper.idleMainLooper()
        }
    }
}

/**
 * The same, with sites that answer: a sync here fetches from [FakeWeb], one
 * source to an address, 203.0.113.<source id>.
 */
abstract class WithSites : WithAppData() {
    private var web: FakeWeb? = null

    /** The settings a sync reads; kept by the sync's own file for the life of the JVM. */
    protected val syncPrefs: FeedPreferences get() = com.saulhdev.feeder.manager.sync.prefs

    @Before
    fun freshClient() {
        // The sync keeps one client for the life of the app, and each test's
        // sites have their own proxy.
        Class.forName("com.saulhdev.feeder.manager.sync.RssLocalSyncKt").getDeclaredField("feedClient")
            .apply { isAccessible = true }.set(null, null)
        syncPrefs.articlesFromServer.setValue(false)
        syncPrefs.blockedWords.setValue(emptySet())
        syncPrefs.syncRange.setValue("1w")
    }

    @After
    fun closeWeb() {
        web?.close()
    }

    protected fun sites(answer: (Asked) -> Answer): FakeWeb = FakeWeb(answer).also { web = it }

    protected fun siteFeed(id: Long, tag: String = "", enabled: Int = 1, scheme: String = "https") =
        feed(id, url = "$scheme://203.0.113.$id/feed", tag = tag, enabled = enabled)

    protected fun date(daysAgo: Long): String =
        ZonedDateTime.now(ZoneOffset.UTC).minusDays(daysAgo).minusMinutes(5).format(DateTimeFormatter.RFC_1123_DATE_TIME)

    /** An RSS feed of one site, with an article for each of [names] at its own address. */
    protected fun rss(id: Long, vararg names: String, link: Boolean = false, text: String = "Text", daysAgo: Long = 0) =
        Answer(
            200,
            """<?xml version="1.0"?><rss version="2.0"><channel><title>Site $id</title>""" +
                    (if (link) "<link>https://203.0.113.$id/</link>" else "") + "<description>d</description>" +
                    names.joinToString("") {
                        "<item><title>$it</title><link>https://203.0.113.$id/$it</link><guid>https://203.0.113.$id/$it</guid>" +
                                "<pubDate>${date(daysAgo)}</pubDate><description>$text $it</description></item>"
                    } + "</channel></rss>",
            mapOf("Content-Type" to "application/rss+xml"),
        )

    protected fun syncAll() = runBlocking { syncFeeds(context, feedId = ID_ALL, forceNetwork = true) }

    /** The site's source id, from the address it was asked at. */
    protected val Asked.source: Long get() = host.substringAfterLast('.').toLong()
}

/** The same, with the app's pages on a screen. */
abstract class WithPages : WithAppData() {
    /**
     * Pictures neither come nor fail. From the real internet the answer to a
     * made-up address came at any moment, and the reader takes out a picture
     * that will never come: also between two looks of a test. One that is
     * about pictures sets a loader of its own.
     */
    @Before
    fun picturesStayOnTheirWay() = coil.Coil.setImageLoader(
        coil.ImageLoader.Builder(context).components { add(coil.intercept.Interceptor { kotlinx.coroutines.awaitCancellation() }) }.build()
    )

    @After
    fun forgetPictures() = coil.Coil.reset()

    /**
     * Version 2, which hands the page its updates on the main thread, as a
     * phone does. The first version did so on the thread they came from: one
     * that arrived while the page was being drawn was at times never drawn.
     */
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /**
     * As a phone in the hand, from before the screen is there. A test begins
     * as if with a keyboard: what is on the screen takes the focus, and a
     * list keeps the card that has it, wherever it is scrolled to.
     */
    init {
        InstrumentationRegistry.getInstrumentation().setInTouchMode(true)
    }

    @Composable
    protected fun App(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalNavController provides rememberNavController()) {
            AppTheme(mode = "light", dynamicColor = false, pureBlack = false, fontPref = "inter") { content() }
        }
    }

    private var open by mutableStateOf(true)

    private var shown: @Composable () -> Unit = {}

    /** One and the same for [show] and [turn]: Compose finds what was saved by its place in the code. */
    private val screen: @Composable () -> Unit = { App { if (open) shown() } }

    protected fun show(content: @Composable () -> Unit) {
        shown = content
        compose.setContent(screen)
        compose.waitForIdle()
        check(compose.activity.window.decorView.isInTouchMode)
    }

    /** Turns or unfolds the phone: Android builds the screen anew, from what the last one saved. */
    protected fun turn(qualifiers: String) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        compose.activityRule.scenario.recreate()
        compose.runOnUiThread { compose.activity.setContent(null, screen) }
        compose.waitForIdle()
    }

    /** Closes the page while the database is still there: the feed saves what was seen as it closes. */
    @After
    fun closePages() {
        if (!open) return
        open = false
        compose.waitForIdle()
        Thread.sleep(200)
        clear(compose.activity.viewModelStore)
    }

    /** Every text on the screen, top to bottom. */
    protected fun texts(): List<String> =
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .fetchSemanticsNodes().flatMap { node -> node.config[SemanticsProperties.Text].map { it.text } }

    protected fun s(id: Int): String = context.getString(id)

    protected fun waitForText(text: String) = compose.waitUntil(5_000) { compose.waitForIdle(); text in texts() }
}
