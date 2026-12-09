package com.saulhdev.feeder

import android.app.Application
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation.ThreePaneScaffoldNavigator
import androidx.compose.material3.adaptive.navigation.rememberListDetailPaneScaffoldNavigator
import androidx.compose.ui.test.junit4.createComposeRule
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Back from an article open beside the feed, in landscape (ADB run
 * 9 December 2026, D4: Back left Whisper instead of closing the article).
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w900dp-h400dp-land")
class LandscapeBackTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `beside the list, only content-change back can close the article`() {
        lateinit var navigator: ThreePaneScaffoldNavigator<Any>
        compose.setContent { navigator = rememberListDetailPaneScaffoldNavigator() }
        compose.runOnIdle { runBlocking { navigator.navigateTo(ListDetailPaneScaffoldRole.Detail, "article-1") } }
        compose.runOnIdle {
            // The cause: both panes are shown before and after, so the default
            // finds no layout change to step back to and declines Back.
            assertFalse(navigator.canNavigateBack(BackNavigationBehavior.PopUntilScaffoldValueChange))
            // What the feed and Sources pages now use.
            assertTrue(navigator.canNavigateBack(BackNavigationBehavior.PopUntilContentChange))
        }
    }

    @Test
    fun `the feed and Sources pages close the open pane on Back`() {
        listOf("ArticleListPage.kt", "SourceListPage.kt").forEach { name ->
            val page = File("src/main/java/com/saulhdev/feeder/ui/pages/$name").readText()
            assertTrue(name, page.contains("defaultBackBehavior = BackNavigationBehavior.PopUntilContentChange"))
            assertFalse(name, page.contains("paneNavigator.navigateBack()"))
        }
    }
}
