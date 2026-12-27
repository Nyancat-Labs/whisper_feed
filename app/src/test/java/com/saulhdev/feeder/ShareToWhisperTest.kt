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

import android.content.ComponentName
import android.content.Intent
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.toRoute
import com.saulhdev.feeder.ui.navigation.NavRoute
import com.saulhdev.feeder.utils.chooserForOthers
import com.saulhdev.feeder.utils.sharedAddress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.shadows.ShadowToast

/** GitHub #40: an address shared from a browser opens Add source with it. */
class ShareToWhisperTest : WithAppData() {

    /** For its clock: without it, only the first activity of a test process runs its effects. */
    @get:Rule
    val compose = createEmptyComposeRule()

    private fun see(what: String, done: () -> Boolean) = waitFor(what) {
        compose.mainClock.advanceTimeByFrame()
        done()
    }

    @Before
    fun welcomed() = prefs.onboardingSeen.setValue(true)

    private fun share(text: String?) = Intent(Intent.ACTION_SEND).setType("text/plain")
        .setClass(context, MainActivity::class.java)
        .apply { if (text != null) putExtra(Intent.EXTRA_TEXT, text) }

    private val MainActivity.nav: NavHostController?
        get() = MainActivity::class.java.getDeclaredField("navController").apply { isAccessible = true }
            .get(this) as NavHostController?

    /** What Add source was opened with, or null when it isn't on top. */
    private val MainActivity.adding: String?
        get() = nav?.currentBackStackEntry?.takeIf { it.destination.hasRoute<NavRoute.SourceAdd>() }
            ?.toRoute<NavRoute.SourceAdd>()?.query

    private val MainActivity.onFeed get() = nav?.currentDestination?.hasRoute<NavRoute.Main>() == true

    @Test
    fun `the address is found in what apps share`() {
        fun finds(address: String?, text: String) = assertEquals(text, address, sharedAddress(text))
        finds("https://example.org/feed", "https://example.org/feed")
        finds("https://example.org/a?b=1&c=2#d", "  A headline\nhttps://example.org/a?b=1&c=2#d\nShared from Browser")
        finds("https://example.org/a", "Look (see https://example.org/a).")
        finds("https://example.org/a_(b)", "https://example.org/a_(b)")
        finds("https://example.org/a", "\"https://example.org/a\"")
        finds("https://one.example.org", "https://one.example.org and https://two.example.org")
        finds("HTTPS://Example.org/x", "HTTPS://Example.org/x")
        finds("http://192.0.2.7:8080/rss", "http://192.0.2.7:8080/rss")
        finds("feed://example.org/rss", "feed://example.org/rss")
        finds("feed:https://example.org/rss", "feed:https://example.org/rss")
        finds("example.org/feed", "example.org/feed")
    }

    @Test
    fun `without one there is none`() {
        listOf(
            "", "  ", "hello", "Built with Node.js today", "name@example.org", "https://", "file:///sdcard/x",
            "content://media/1", "javascript:alert(1)", "nf-navigation://androidx.navigation/settings",
        ).forEach { assertNull(it, sharedAddress(it)) }
        assertNull("not a share", Intent(Intent.ACTION_VIEW).putExtra(Intent.EXTRA_TEXT, "https://example.org").sharedAddress())
        assertEquals("a share with no text", "", share(null).sharedAddress())
        assertEquals("text of another kind", "", share(null).putExtra(Intent.EXTRA_TEXT, 5).sharedAddress())
    }

    @Test
    fun `Android offers Whisper for shared text`() {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").setPackage(context.packageName)
        val offered = context.packageManager.queryIntentActivities(send, 0).map { it.activityInfo.name }
        assertEquals(listOf(MainActivity::class.java.name), offered)
    }

    @Test
    fun `Whisper closed, it opens on Add source with the feed beneath, and only once`() {
        val app = Robolectric.buildActivity(MainActivity::class.java, share("News https://feeds.invalid/rss")).setup()
        see("Add source") { app.get().adding == "https://feeds.invalid/rss" }
        app.get().nav!!.popBackStack()
        see("the feed") { app.get().onFeed }
        app.recreate()
        see("the feed still") { app.get().onFeed }
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        assertNull(app.get().adding)
        app.pause().stop().destroy()
    }

    @Test
    fun `opened again from the recent apps, it doesn't search again`() {
        val old = share("https://feeds.invalid/rss").addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        val app = Robolectric.buildActivity(MainActivity::class.java, old).setup()
        see("the feed") { app.get().onFeed }
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        assertNull(app.get().adding)
        app.pause().stop().destroy()
    }

    @Test
    fun `Whisper open, Add source comes on top, and a second share on top of that`() {
        val app = Robolectric.buildActivity(MainActivity::class.java).setup()
        see("the feed") { app.get().onFeed }
        app.newIntent(share("https://feeds.invalid/one"))
        see("the first") { app.get().adding == "https://feeds.invalid/one" }
        app.newIntent(share("https://feeds.invalid/two"))
        see("the second") { app.get().adding == "https://feeds.invalid/two" }
        assertNotNull(app.get().nav!!.previousBackStackEntry)
        app.pause().stop().destroy()
    }

    @Test
    fun `with no address it says so and stays where it was`() {
        val app = Robolectric.buildActivity(MainActivity::class.java).setup()
        see("the feed") { app.get().onFeed }
        app.newIntent(share("just words"))
        assertEquals(context.getString(R.string.source_address_invalid), ShadowToast.getTextOfLatestToast())
        assertTrue(app.get().onFeed)
        app.pause().stop().destroy()
    }

    @Test
    fun `Whisper's own Share menu leaves Whisper out`() {
        @Suppress("DEPRECATION")
        val out = context.chooserForOthers(share("x"), "Share").getParcelableArrayExtra(Intent.EXTRA_EXCLUDE_COMPONENTS)
        assertEquals(listOf(ComponentName(context, MainActivity::class.java)), out?.toList())
    }
}
