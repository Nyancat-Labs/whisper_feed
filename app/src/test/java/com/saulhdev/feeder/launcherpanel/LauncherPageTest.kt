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
import com.saulhdev.feeder.R
import com.saulhdev.feeder.WithFeed
import com.saulhdev.feeder.manager.service.OverlayView
import com.saulhdev.feeder.utils.READ_HIDE
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import java.time.Duration

/** The feed as the launcher's own page, opened the way a launcher opens it. */
class LauncherPageTest : WithFeed() {
    class PanelService : Service() { override fun onBind(intent: Intent?): IBinder? = null }

    private class Panels(private val service: Service) : OverlaysController(service) {
        lateinit var page: OverlayView
        override fun createController(configuration: Configuration?, version: Int, clientVersion: Int): OverlayController =
            OverlayView(service).also { page = it }
    }

    private lateinit var page: OverlayView

    private fun open() {
        shadowOf(context.packageManager).setPackagesForUid(Process.myUid(), context.packageName)
        val launcher = Robolectric.buildActivity(Activity::class.java).setup().get()
        val panels = Panels(Robolectric.buildService(PanelService::class.java).create().get())
        val caller = Uri.parse("app://${context.packageName}:${Process.myUid()}?v=7&cv=9")
        val binder = panels.onBind(Intent("com.android.launcher3.WINDOW_OVERLAY").setData(caller)) as OverlayControllerBinder
        binder.windowAttached(Bundle().apply {
            putParcelable("layout_params", WindowManager.LayoutParams().apply { copyFrom(launcher.window.attributes) })
            putParcelable("configuration", Configuration(context.resources.configuration))
            putInt("client_options", 15)
        }, null)
        shadowOf(Looper.getMainLooper()).idle()
        page = panels.page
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

    private fun look(at: Int) {
        scrollTo(at)
        compose.mainClock.advanceTimeBy(1_500)
        Thread.sleep(700)
        compose.waitForIdle()
    }

    private fun read() = strings("SELECT uuid FROM Article WHERE readAt != 0 ORDER BY uuid")
}
