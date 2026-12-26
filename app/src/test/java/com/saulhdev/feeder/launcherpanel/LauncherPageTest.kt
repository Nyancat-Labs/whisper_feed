package com.saulhdev.feeder.launcherpanel

import android.app.Activity
import android.app.Service
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.os.IBinder
import android.os.Looper
import android.os.Process
import android.view.WindowManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import com.saulhdev.feeder.R
import com.saulhdev.feeder.WithFeed
import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.manager.service.OverlayView
import com.saulhdev.feeder.utils.READ_HIDE
import com.saulhdev.feeder.weatherService
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import java.time.Duration

/** The feed as the launcher's own page, opened the way a launcher opens it. */
@OptIn(ExperimentalTestApi::class)
class LauncherPageTest : WithFeed() {
    class PanelService : Service() { override fun onBind(intent: Intent?): IBinder? = null }

    private class Panels(private val service: Service) : OverlaysController(service) {
        lateinit var page: OverlayView
        override fun createController(configuration: Configuration?, version: Int, clientVersion: Int): OverlayController =
            OverlayView(service).also { page = it }
    }

    private lateinit var page: OverlayView

    /** The launcher's end of the line. */
    private lateinit var binder: OverlayControllerBinder

    private fun open() {
        shadowOf(context.packageManager).setPackagesForUid(Process.myUid(), context.packageName)
        val launcher = Robolectric.buildActivity(Activity::class.java).setup().get()
        val panels = Panels(Robolectric.buildService(PanelService::class.java).create().get())
        val caller = Uri.parse("app://${context.packageName}:${Process.myUid()}?v=7&cv=9")
        binder = panels.onBind(Intent("com.android.launcher3.WINDOW_OVERLAY").setData(caller)) as OverlayControllerBinder
        binder.windowAttached(Bundle().apply {
            putParcelable("layout_params", WindowManager.LayoutParams().apply { copyFrom(launcher.window.attributes) })
            putParcelable("configuration", Configuration(context.resources.configuration))
            putInt("client_options", 15)
        }, null)
        shadowOf(Looper.getMainLooper()).idle()
        page = panels.page
        openAgain()
    }

    private fun openAgain() {
        binder.openOverlay(1)
        slide()
        assertTrue("${page.panelState}", isOpen())
    }

    /** Lets the page finish sliding in or out. */
    private fun slide() {
        repeat(40) { shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(20)) }
        compose.waitForIdle()
    }

    private fun isOpen() = page.panelState != PanelState.CLOSED

    private fun back() {
        compose.runOnUiThread { page.onBackPressed() }
        slide()
    }

    @After
    fun close() {
        if (::page.isInitialized) compose.runOnUiThread { page.onDestroy() }
        Thread.sleep(200)
    }

    @Test
    fun `Back closes a source, a search and Saved before it closes the page`() {
        sixty()
        open()
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.title_bookmarks)
        wait("Saved") { rows().isNotEmpty() && rows().all { it % 2 == 0 } }
        tapIcon(R.string.action_search)
        type(words[40].substringBefore(' '))
        wait("the saved one") { rows() == listOf(40) }
        tapSourceOf(40)
        wait("the source's, all of them") { rows() == ofSameSource(40) }
        back()
        wait("the search again") { rows() == listOf(40) && searchOpen() }
        assertFalse("the keyboard is back (Szept 1047)", typing())
        back()
        assertFalse(searchOpen())
        wait("Saved again") { rows().size > 2 && rows().all { it % 2 == 0 } }
        back()
        wait("the feed again") { 1 in rows() }
        assertTrue("Back left the page too early", isOpen())
        back()
        assertFalse("Back no longer closes the page", isOpen())
    }

    @Test
    fun `a word typed on a keyboard with keys stays in its order`() {
        sixty()
        open()
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.action_search)
        val field = compose.onNode(hasSetTextAction())
        for (key in listOf(Key.H, Key.A, Key.R, Key.R, Key.Y)) field.performKeyInput { pressKey(key) }
        slide()
        assertEquals("harry", field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
        // Cleared with its own button, and typed in anew.
        tapIcon(R.string.action_clear)
        for (key in listOf(Key.O, Key.N, Key.E)) field.performKeyInput { pressKey(key) }
        slide()
        assertEquals("one", field.fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
    }

    @Test
    fun `the feed, a source and Saved each keep their place`() {
        sixty()
        open()
        wait("the feed") { 1 in rows() }
        scrollTo(40)
        val feed = rows()
        tapIcon(R.string.title_bookmarks)
        wait("Saved, at its newest") { 2 in rows() && rows().all { it % 2 == 0 } }
        scrollTo(20)
        val saved = rows()
        tapSourceOf(saved.last())
        wait("the source's") { rows() == ofSameSource(saved.last()) }
        back()
        wait("Saved, where it was") { rows() == saved }
        tapIcon(R.string.title_bookmarks)
        wait("the feed, where it was") { rows() == feed }
    }

    @Test
    fun `a search in Saved can go on in all articles, and follows the chips above it`() {
        sixty()
        sql("UPDATE Feeds SET tag = 'News'")
        open()
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.title_bookmarks)
        wait("Saved") { rows().isNotEmpty() && rows().all { it % 2 == 0 } }
        tapIcon(R.string.action_search)
        // Not a saved one.
        val word = words[41].substringBefore(' ')
        type(word)
        wait("no match") { s(R.string.search_no_results).format(word) in texts() }
        assertFalse(s(R.string.empty_bookmarks) in texts())
        tap(s(R.string.search_all_articles))
        wait("the one") { rows() == listOf(41) }
        assertTrue("News" in texts())
    }

    /** Above one source, nothing follows a chip (Szept 1012). */
    @Test
    fun `the chips stand above the feed and Saved, not above one source`() {
        sixty()
        sql("UPDATE Feeds SET tag = 'Some category'")
        open()
        wait("the feed and its chips") { 1 in rows() && "Some category" in texts() }
        tapIcon(R.string.title_bookmarks)
        wait("Saved and the chips") { rows().isNotEmpty() && rows().all { it % 2 == 0 } && "Some category" in texts() }
        tapSourceOf(2)
        wait("the source's") { rows() == ofSameSource(2) }
        assertFalse("${texts()}", "Some category" in texts() || all in texts())
        back()
        wait("Saved again, and the chips") { rows().size > 2 && rows().all { it % 2 == 0 } && "Some category" in texts() }
        back()
        wait("the feed again, and its chips") { 1 in rows() && "Some category" in texts() }
        tapSourceOf(1)
        wait("that source's") { rows() == ofSameSource(1) }
        assertFalse("${texts()}", "Some category" in texts())
    }

    /** As in the app: FeedListsTest. */
    @Test
    fun `a chip in Saved chooses among what is saved, for as long as Saved is open`() {
        sixty(); inTwoCategories()
        prefs.categoryFilter.setValue(setOf("News"))
        open()
        wait("the feed's news") { rows().size > 1 && rows().all(::isNews) && chip() == "News" }
        tapIcon(R.string.title_bookmarks)
        wait("all that is saved, whatever the feed shows") { allSaved() }
        tap("Tech")
        wait("the saved ones of it") { rows().size > 1 && rows().none(::isNews) && rows().all { it % 2 == 0 } && chip() == "Tech" }
        scrollTo(8)
        val tech = rows()
        tapSourceOf(tech.last())
        wait("the source's") { rows() == ofSameSource(tech.last()) }
        back()
        wait("the saved ones, where they were") { rows() == tech }
        back()
        wait("the feed as it was") { rows().size > 1 && rows().all(::isNews) && chip() == "News" }
        assertEquals(setOf("News"), prefs.categoryFilter.getValue())
        tapIcon(R.string.title_bookmarks)
        wait("all that is saved, from its top") { allSaved() }
        // Closed with the button this time.
        tap("Tech")
        wait("the saved ones of it") { rows().size > 1 && rows().none(::isNews) }
        tapIcon(R.string.title_bookmarks)
        wait("the feed") { rows().size > 1 && rows().all(::isNews) }
        tapIcon(R.string.title_bookmarks)
        wait("all that is saved") { allSaved() }
    }

    @Test
    fun `a chip in Saved with nothing to show says so, and lets go again`() {
        sixty(); inTwoCategories()
        sql("UPDATE Article SET bookmarked = 0 WHERE feedId > 15")
        open()
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.title_bookmarks)
        wait("Saved") { rows().isNotEmpty() && rows().all { isNews(it) && it % 2 == 0 } }
        tap("Tech")
        message(R.string.empty_filtered)
        tap(s(R.string.sources_show_all))
        wait("the saved ones") { rows().isNotEmpty() && chip() == all }
        tap("Tech")
        message(R.string.empty_filtered)
        tapIcon(R.string.action_search)
        val word = words[40].substringBefore(' ')
        type(word)
        wait("no match") { s(R.string.search_no_results).format(word) in texts() }
        tap(s(R.string.search_all_categories))
        wait("the saved one") { rows() == listOf(40) && chip() == all }
    }

    /** The second one came before the page had heard of the first, and closed the source once more. */
    @Test
    fun `two Backs in a row close two things`() {
        sixty()
        open()
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.title_bookmarks)
        wait("Saved") { rows().isNotEmpty() && rows().all { it % 2 == 0 } }
        tapSourceOf(2)
        wait("the source's") { rows() == ofSameSource(2) }
        compose.runOnUiThread { page.onBackPressed(); page.onBackPressed() }
        slide()
        wait("the feed again") { 1 in rows() }
        assertTrue("Back left the page too early", isOpen())
    }

    @Test
    fun `an empty page says why`() {
        prefs.readVisibility.setValue(READ_HIDE)
        open()
        message(R.string.empty_no_sources)
        // The app's pages can't be opened from here.
        assertFalse(s(R.string.empty_add_source) in texts())
        feed(1)
        article("a", title = "Headline 1", readAt = 1000, at = now)
        db.invalidationTracker.refreshVersionsAsync()
        wait("the article to count") { s(R.string.empty_no_sources) !in texts() }
        message(R.string.empty_all_read)
        tapIcon(R.string.title_bookmarks)
        wait("Saved") { s(R.string.empty_all_read) !in texts() }
        message(R.string.empty_bookmarks)
        tapIcon(R.string.title_bookmarks)
        wait("the feed") { s(R.string.empty_bookmarks) !in texts() }
        tap(s(R.string.show_read_articles))
        wait("the article") { rows() == listOf(1) }
    }

    @Test
    fun `a source tapped in Saved is named, its own articles read and hidden or not`() {
        prefs.readVisibility.setValue(READ_HIDE)
        feed(1); feed(2)
        article("a", title = "Headline 1", at = now)
        article("b", title = "Headline 2", at = now, feedId = 2, saved = 1, readAt = 1000)
        open()
        wait("the feed") { rows() == listOf(1) }
        tapIcon(R.string.title_bookmarks)
        wait("Saved") { rows() == listOf(2) }
        tap("Source 2")
        wait("that source, and why it is empty") { rows().isEmpty() && s(R.string.empty_all_read) in texts() }
        assertTrue("${texts()}", "Source 2" in texts())
    }

    /** They were put there to be read later, and scrolling past marked them read (Szept 1008). */
    @Test
    fun `scrolling through Saved marks nothing read`() {
        prefs.markReadOnScroll.setValue(0.5f)
        sixty()
        open()
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.title_bookmarks)
        wait("Saved") { rows().isNotEmpty() && rows().all { it % 2 == 0 } }
        // What the feed itself showed until now may count.
        val before = read()
        for (at in listOf(8, 16, 24)) look(at)
        assertEquals(before, read())
        tapIcon(R.string.title_bookmarks)
        wait("the feed") { rows().any { it % 2 == 1 } }
        for (at in listOf(8, 16, 24)) look(at)
        wait("the feed's to be marked") { read().size > before.size + 10 }
    }

    /** It turned for five seconds and stopped, with no word of why nothing came (Szept 1010). */
    @Test
    fun `a pull without a connection says what it waits for`() {
        connected(false)
        sixty()
        open()
        wait("the feed") { 1 in rows() }
        pull()
        wait("the reason") { s(R.string.sync_waits_for_network) in texts() }
        compose.mainClock.advanceTimeBy(1_000)
        assertFalse(turns())
    }

    /** It was asked to open to a width of 750 pixels, or of none. */
    @Test
    fun `the page opens all the way, sliding or at once`() {
        open()
        val panel = page.slidingPanelLayout
        assertEquals(panel.measuredWidth, panel.panelOffsetPx)
        back()
        assertFalse(isOpen())
        binder.openOverlay(0)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(isOpen())
        assertEquals(panel.measuredWidth, panel.panelOffsetPx)
    }

    @Test
    fun `closing the page is when its articles were last seen, not opening it`() {
        prefs.feedSeenAt.setValue(1)
        open()
        Thread.sleep(200)
        assertEquals(1L, prefs.feedSeenAt.getValue())
        back()
        waitFor("the time") { prefs.feedSeenAt.getValue() >= now }
    }

    /** It was asked for once, when the launcher connects (Szept 1007). */
    @Test
    fun `the weather is asked for whenever the page opens`() {
        weatherService().use {
            prefs.glanceEnabled.setValue(true)
            open()
            wait("the row") { s(R.string.glance_set_location) in texts() }
            back()
            prefs.glancePlaceName.setValue("Town A")
            prefs.glancePlaceCoords.setValue("11.0,1.0")
            openAgain()
            wait("the weather") { "11°" in texts() }
        }
    }

    // What a launcher says as it leaves the screen and comes back: started is
    // 1, resumed 2, and a hide of its own for Home.
    private val paused: OverlayControllerBinder.() -> Unit = { setActivityState(1) }
    private val stopped: OverlayControllerBinder.() -> Unit = { setActivityState(0) }
    private val started: OverlayControllerBinder.() -> Unit = { setActivityState(1) }
    private val resumed: OverlayControllerBinder.() -> Unit = { setActivityState(3) }
    private val home: OverlayControllerBinder.() -> Unit = { closeOverlay(1) }

    /** Each call heard before the next one or, on a [busy] phone, all in one go. */
    private fun launcher(busy: Boolean, vararg calls: OverlayControllerBinder.() -> Unit) {
        for (call in calls) {
            binder.call()
            if (!busy) slide()
        }
        slide()
    }

    private fun openArticle(busy: Boolean) {
        tap("Headline 1 ${words[1]}")
        launcher(busy, paused, stopped)
        assertTrue("The page closed behind the article. Busy: $busy", isOpen())
    }

    private fun onTheFeed() {
        sixty()
        open()
        launcher(busy = false)
        wait("the feed") { 1 in rows() }
    }

    /** Home had to be pressed twice (Szept 1008). */
    @Test
    fun `Home closes the page behind an article opened from it`() {
        onTheFeed()
        for (busy in listOf(true, false)) {
            openArticle(busy)
            launcher(busy, started, home, resumed)
            assertFalse("Still open. Busy: $busy", isOpen())
            openAgain()
        }
    }

    @Test
    fun `Back from an article finds the page open, and Home then closes it`() {
        onTheFeed()
        for (busy in listOf(true, false)) {
            openArticle(busy)
            launcher(busy, started, resumed)
            assertTrue("Closed on the way back. Busy: $busy", isOpen())
            launcher(busy, paused, home, resumed)
            assertFalse("Still open. Busy: $busy", isOpen())
            openAgain()
        }
    }

    /** Lawnchair asks the Google app which calls it knows, and falls back to the oldest without one. */
    @Test
    fun `the same with the calls of an older launcher`() {
        onTheFeed()
        for (busy in listOf(true, false)) {
            tap("Headline 1 ${words[1]}")
            launcher(busy, { onPause() }, stopped)
            assertTrue("Closed behind the article. Busy: $busy", isOpen())
            launcher(busy, started, { onResume() })
            assertTrue("Closed on the way back. Busy: $busy", isOpen())
            launcher(busy, { onPause() }, home, { onResume() })
            assertFalse("Still open. Busy: $busy", isOpen())
            openAgain()
        }
    }

    @Test
    fun `the Home button closes the page behind an article, the button for recent apps does not`() {
        onTheFeed()
        openArticle(busy = true)
        system("recentapps")
        assertTrue(isOpen())
        system("homekey")
        assertFalse(isOpen())
    }

    private fun system(reason: String) {
        context.sendBroadcast(Intent(Intent.ACTION_CLOSE_SYSTEM_DIALOGS).putExtra("reason", reason))
        slide()
    }

    /** GitHub #41, Szept 1073. */
    @Test
    fun `with Hide, what was read goes as the page closes, not for an article`() {
        prefs.readVisibility.setValue(READ_HIDE)
        onTheFeed()
        openArticle(busy = false)
        launcher(busy = false, started, resumed)
        assertTrue(isOpen())
        waitFor("read") { read() == listOf("a1") }
        slide()
        assertTrue("${rows()}", 1 in rows())
        back()
        assertFalse(isOpen())
        openAgain()
        wait("the unread") { 2 in rows() && 1 !in rows() }
    }

    @Test
    fun `and after Home was pressed in the article, once the page is opened again`() {
        prefs.readVisibility.setValue(READ_HIDE)
        onTheFeed()
        openArticle(busy = false)
        waitFor("read") { read() == listOf("a1") }
        launcher(busy = false, started, home, resumed)
        assertFalse(isOpen())
        openAgain()
        wait("the unread") { 2 in rows() && 1 !in rows() }
    }

    /** With no browser, say: the page went on waiting for the way back. */
    @Test
    fun `a link that nothing opens leaves the page as it was`() {
        onTheFeed()
        tap("Headline 1 ${words[1]}")
        repeat(4) { slide() }
        assertTrue(isOpen())
        // The screen goes off.
        launcher(busy = true, paused, stopped)
        assertFalse(isOpen())
    }

    @Test
    fun `time in the browser counts as soon as the reader is back on the page`() {
        prefs.articleOpenMode.setValue(FeedPreferences.OPEN_MODE_BROWSER)
        onTheFeed()
        openArticle(busy = false)
        launcher(busy = false, started, resumed)
        assertTrue(isOpen())
        waitFor("the time") { strings("SELECT readMs FROM Article WHERE uuid = 'a1'") != listOf("0") }
    }

    private fun look(at: Int) {
        scrollTo(at)
        compose.mainClock.advanceTimeBy(1_500)
        Thread.sleep(700)
        compose.waitForIdle()
    }

    private fun read() = strings("SELECT uuid FROM Article WHERE readAt != 0 ORDER BY uuid")
}
