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

import android.content.Intent
import android.os.Bundle
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.toRoute
import com.saulhdev.feeder.ui.navigation.NavRoute
import com.saulhdev.feeder.ui.navigation.Routes
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController

/**
 * Android closes Whisper in the background with an article open. The next tap,
 * in the launcher panel or on a notification, starts it again: with what was
 * open then, and the tap in onNewIntent, before the first screen is drawn. The
 * tap was dropped, and the old article opened instead (owner, 28 December).
 */
class ReopenedByATapTest : WithAppData() {

    /** For its clock: without it, only the first activity of a test process runs its effects. */
    @get:Rule
    val compose = createEmptyComposeRule()

    private fun see(what: String, done: () -> Boolean) = waitFor(what) {
        compose.mainClock.advanceTimeByFrame()
        done()
    }

    @Before
    fun welcomed() = prefs.onboardingSeen.setValue(true)

    private val MainActivity.nav: NavHostController?
        get() = MainActivity::class.java.getDeclaredField("navController").apply { isAccessible = true }
            .get(this) as NavHostController?

    private val MainActivity.reading: String?
        get() = nav?.currentBackStackEntry?.takeIf { it.destination.hasRoute<NavRoute.ArticleView>() }
            ?.toRoute<NavRoute.ArticleView>()?.uuid

    private val MainActivity.onFeed get() = nav?.currentDestination?.hasRoute<NavRoute.Main>() == true

    private fun article(id: String) = MainActivity.navigateIntent(context, "${Routes.ARTICLE_VIEW}/$id")

    /** Whisper with [first] open, closed by Android, and started again by [tap]. */
    private fun reopened(first: Intent, tap: Intent?, before: (MainActivity) -> Boolean): ActivityController<MainActivity> {
        val old = Robolectric.buildActivity(MainActivity::class.java, first).setup()
        see("what was open") { before(old.get()) }
        val kept = Bundle()
        old.pause().stop().saveInstanceState(kept).destroy()
        val again = Robolectric.buildActivity(MainActivity::class.java, first)
            .create(kept).start().restoreInstanceState(kept)
        if (tap != null) again.newIntent(tap)
        return again.postCreate(kept).resume().visible().topActivityResumed(true)
    }

    private fun ActivityController<MainActivity>.close() { pause().stop().destroy() }

    private fun settle() = repeat(20) { compose.mainClock.advanceTimeByFrame() }

    @Test
    fun `the article tapped opens, not the one left open`() {
        val app = reopened(article("old"), article("new")) { it.reading == "old" }
        see("a screen") { app.get().nav?.currentDestination != null }
        settle()
        assertEquals("new", app.get().reading)
        app.close()
    }

    /** As the panel and the notifications send it: the navigation library then starts Whisper afresh on it. */
    @Test
    fun `sent as a new task, Whisper starts afresh on the article tapped`() {
        val tap = article("new").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val app = reopened(article("old"), tap) { it.reading == "old" }
        see("the fresh start") { app.get().isFinishing }
        val next = shadowOf(app.get()).nextStartedActivity
        assertEquals(tap.data, next.data)
        app.close()
        val fresh = Robolectric.buildActivity(MainActivity::class.java, next).setup()
        see("the article") { fresh.get().reading == "new" }
        fresh.close()
    }

    @Test
    fun `started again without a tap, what was open is still there`() {
        val app = reopened(article("old"), null) { it.reading == "old" }
        see("a screen") { app.get().nav?.currentDestination != null }
        settle()
        assertEquals("old", app.get().reading)
        app.close()
    }

    @Test
    fun `the feed beneath a tab is the feed, not what was left open`() {
        val app = reopened(MainActivity.navigateIntent(context, Routes.SETTINGS), MainActivity.underTabIntent(context)) {
            it.nav?.currentDestination?.hasRoute<NavRoute.Settings>() == true
        }
        see("a screen") { app.get().nav?.currentDestination != null }
        settle()
        assertEquals(true, app.get().onFeed)
        app.close()
    }

    /** Szept 1118: it opened the front page of Settings. */
    @Test
    fun `Set location on the launcher page opens the Location page`() {
        val app = Robolectric.buildActivity(MainActivity::class.java, MainActivity.navigateIntent(context, Routes.GLANCE_LOCATION)).setup()
        see("the page") { app.get().nav?.currentDestination?.hasRoute<NavRoute.GlanceLocation>() == true }
        app.close()
    }

    @Test
    fun `with Whisper still running, a second article opens over the first`() {
        val app = Robolectric.buildActivity(MainActivity::class.java, article("old")).setup()
        see("the first") { app.get().reading == "old" }
        app.newIntent(article("new"))
        see("the second") { app.get().reading == "new" }
        app.close()
    }
}
