package com.saulhdev.feeder

import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.saulhdev.feeder.ui.navigation.NavigationManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.koin.core.annotation.KoinInternalApi
import org.koin.core.context.GlobalContext
import org.robolectric.shadows.ShadowLooper

/**
 * Builds every part of the app and opens every page, for real.
 *
 * "Feeds that stopped working" closed the app twice for want of a FeedParser:
 * once because none was declared, and again when its constructor was given a
 * number (Szept 1013). AppModulesTest reads the constructors, and its library
 * passes over a number or a text in one, so only building it shows that.
 */
class EveryPageOpensTest : WithPages() {

    @OptIn(KoinInternalApi::class)
    @Test
    fun `every part of the app can be built`() {
        val parts = GlobalContext.get().instanceRegistry.instances.values
            .map { it.beanDefinition }.distinct()
            // The app itself, which a test has no copy of.
            .filter { it.primaryType != NeoApp::class }
        assertTrue("${parts.size} parts", parts.size > 25)
        val failed = parts.mapNotNull { part ->
            runCatching { GlobalContext.get().get<Any>(part.primaryType, part.qualifier) }
                .onSuccess(::keep)
                .exceptionOrNull()?.let { "${part.primaryType.simpleName}: ${generateSequence(it) { e -> e.cause }.last().message}" }
        }
        assertEquals("can't be built", emptyList<String>(), failed)
    }

    @Test
    fun `every page opens`() {
        feed(1, "One")
        article("a")
        lateinit var controller: NavHostController
        show {
            controller = rememberNavController()
            NavigationManager(controller)
        }
        val pages = buildList { controller.graph.forEach { add(it.route!!) } }
        assertTrue("$pages", pages.size > 20)
        for (page in pages) {
            // Each value it can be given has one to fall back on.
            compose.runOnUiThread { controller.navigate(page.substringBefore('?').substringBefore("/{")) }
            compose.waitForIdle()
            ShadowLooper.idleMainLooper()
            assertEquals(page, controller.currentDestination?.route)
            assertTrue("$page shows something", texts().any { it.isNotBlank() })
            compose.runOnUiThread { controller.popBackStack() }
            compose.waitForIdle()
        }
    }
}
