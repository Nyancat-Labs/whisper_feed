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
import android.content.Intent
import androidx.core.net.toUri
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.composable
import androidx.navigation.createGraph
import androidx.navigation.navDeepLink
import androidx.test.core.app.ApplicationProvider
import com.saulhdev.feeder.ui.navigation.NAV_BASE
import com.saulhdev.feeder.ui.navigation.NavRoute
import com.saulhdev.feeder.ui.navigation.onlyOwnLinks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * No deep link takes an address.
 *
 * MainActivity is exported, as the launcher entry must be, and every intent
 * it receives goes to navigation. So each deep link is something any installed
 * app can call. Opening a fixed screen, or an article by its id, is harmless;
 * an address of the caller's choosing would not be.
 *
 * One way in takes an address on purpose: the Share menu (ShareToWhisperTest).
 * It only opens Add source and looks for feeds there, web addresses only, in
 * plain sight; nothing is added until the reader taps a result.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ExportedLinksTest {

    private val navigation = File("src/main/java/com/saulhdev/feeder/ui/navigation/NavigationManager.kt")

    private fun patterns(): List<String> =
        Regex("""uriPattern\s*=\s*"([^"]*)"""").findAll(navigation.readText())
            .map { it.groupValues[1] }
            .toList()

    @Test
    fun `the deep links are actually being read`() {
        // Settings, broken feeds, main and the article: a path mistake would
        // make the check below pass on nothing.
        assertTrue(patterns().toString(), patterns().size >= 4)
    }

    @Test
    fun `no deep link carries an address`() {
        val carrying = patterns().filter {
            Regex("""\{(url|link|href|address|uri)\}""", RegexOption.IGNORE_CASE).containsMatchIn(it)
        }
        assertEquals("these deep links take an address: $carrying", emptyList<String>(), carrying)
    }

    @Test
    fun `no screen of Whisper's shows a web page`() {
        assertFalse(navigation.readText().contains("WebView"))
    }

    /** Szept 1009: a screen can also be named by its number, with any values for it. */
    @Test
    fun `only Whisper's own links open a screen`() {
        val nav = NavHostController(ApplicationProvider.getApplicationContext<Application>()).apply {
            navigatorProvider.addNavigator(ComposeNavigator())
            graph = createGraph(startDestination = NavRoute.Main()) {
                composable<NavRoute.Main> { }
                composable<NavRoute.License> { }
                composable<NavRoute.Settings>(deepLinks = listOf(navDeepLink { uriPattern = "${NAV_BASE}settings" })) { }
            }
        }
        val licence = nav.graph.first { it.hasRoute<NavRoute.License>() }
        fun byNumber() = Intent(Intent.ACTION_MAIN)
            .putExtra("android-support-nav:controller:deepLinkIds", intArrayOf(nav.graph.id, licence.id))
        assertTrue("the library follows it", nav.handleDeepLink(byNumber()))
        assertFalse(nav.handleDeepLink(byNumber().apply { onlyOwnLinks() }))
        assertTrue(nav.handleDeepLink(Intent(Intent.ACTION_VIEW, "${NAV_BASE}settings".toUri()).apply { onlyOwnLinks() }))
        assertTrue(nav.currentDestination!!.hasRoute<NavRoute.Settings>())
    }

    @Test
    fun `every intent is cleaned before navigation sees it`() {
        val main = File("src/main/java/com/saulhdev/feeder/MainActivity.kt").readText()
        assertTrue(main.indexOf("intent?.onlyOwnLinks()") in 1 until main.indexOf("setContent {"))
        val later = main.substringAfter("override fun onNewIntent(")
        assertTrue(later.indexOf("intent.onlyOwnLinks()") in 1 until later.indexOf("setIntent(intent)"))
    }
}
