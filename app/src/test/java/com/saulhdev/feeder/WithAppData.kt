package com.saulhdev.feeder

import android.app.Application
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.navigation.compose.rememberNavController
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.data.content.FeedPreferences.Companion.prefsModule
import com.saulhdev.feeder.data.db.NeoFeedDb
import com.saulhdev.feeder.ui.navigation.LocalNavController
import com.saulhdev.feeder.ui.theme.AppTheme
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.koin.java.KoinJavaComponent
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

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
        db.close()
        stopKoin()
    }

    protected inline fun <reified T : Any> get(): T = KoinJavaComponent.get(T::class.java)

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

/** The same, with the app's pages on a screen. */
abstract class WithPages : WithAppData() {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Composable
    protected fun App(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalNavController provides rememberNavController()) {
            AppTheme(mode = "light", dynamicColor = false, pureBlack = false, fontPref = "inter") { content() }
        }
    }

    protected fun show(content: @Composable () -> Unit) {
        compose.setContent { App(content) }
        compose.waitForIdle()
    }

    /** Every text on the screen, top to bottom. */
    protected fun texts(): List<String> =
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .fetchSemanticsNodes().flatMap { node -> node.config[SemanticsProperties.Text].map { it.text } }

    protected fun s(id: Int): String = context.getString(id)

    protected fun waitForText(text: String) = compose.waitUntil(5_000) { compose.waitForIdle(); text in texts() }
}
