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

import android.app.Application
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.test.core.app.ApplicationProvider
import com.saulhdev.feeder.ui.navigation.NavRoute
import com.saulhdev.feeder.ui.navigation.backToFeed
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Szept 957: closing an article from the launcher panel landed on whatever screen was left open in the app. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class BackToFeedTest {

    private fun controller() = NavHostController(ApplicationProvider.getApplicationContext<Application>()).apply {
        navigatorProvider.addNavigator(ComposeNavigator())
    }

    private fun NavHostController.withScreens() = apply {
        graph = createGraph(startDestination = NavRoute.Main()) {
            composable<NavRoute.Main> { }
            composable<NavRoute.Settings> { }
            composable<NavRoute.About> { }
        }
    }

    private fun NavHostController.onFeed() = currentDestination?.hasRoute<NavRoute.Main>() == true

    @Test
    fun `whatever was open, the feed is on top`() {
        val nav = controller().withScreens()
        nav.navigate(NavRoute.Settings)
        nav.navigate(NavRoute.About)
        assertFalse(nav.onFeed())
        nav.backToFeed()
        assertTrue(nav.onFeed())
        assertNull("and nothing beneath it", nav.previousBackStackEntry)
    }

    @Test
    fun `a page that is the only one gives way to the feed`() {
        val nav = controller().withScreens()
        nav.navigate(NavRoute.About) { popUpTo(nav.graph.id) { inclusive = true } }
        assertNull("nothing beneath it", nav.previousBackStackEntry)
        nav.backToFeed()
        assertTrue(nav.onFeed())
        assertNull("and it is gone", nav.previousBackStackEntry)
    }

    @Test
    fun `on the feed already, it stays`() {
        val nav = controller().withScreens()
        nav.backToFeed()
        assertTrue(nav.onFeed())
    }

    @Test
    fun `before the first screen is up it does nothing`() = controller().backToFeed()

    @Test
    fun `only the panel's request does it`() {
        val main = File("src/main/java/com/saulhdev/feeder/MainActivity.kt").readText()
        assertTrue(main.contains("if (intent.hasExtra(EXTRA_UNDER_TAB)) navController.backToFeed()"))
    }
}
