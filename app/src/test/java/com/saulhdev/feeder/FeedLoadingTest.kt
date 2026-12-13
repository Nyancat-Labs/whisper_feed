package com.saulhdev.feeder

import com.saulhdev.feeder.viewmodels.ArticleListState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Coming back from an article showed "Nothing came back" for seconds while
 * the feed reloaded (owner, 4 December 2026). The empty list a screen starts
 * with must not read as an empty feed.
 */
class FeedLoadingTest {

    @Test
    fun `the state a screen starts with is not a loaded feed`() {
        assertFalse(ArticleListState().loaded)
    }

    @Test
    fun `both feeds wait for the load before saying it is empty`() {
        val src = "src/main/java/com/saulhdev/feeder"
        val page = File("$src/ui/pages/ArticleListPage.kt").readText()
        val panel = File("$src/ui/overlay/FeedScaffold.kt").readText()
        val model = File("$src/viewmodels/ArticleListViewModel.kt").readText()
        assertTrue(page.contains("frame.articles.isEmpty() &&\n                                        (!state.loaded || state.articles.isNotEmpty())"))
        assertTrue(panel.contains("frame.articles.isEmpty() && (!isLoaded || articles.isNotEmpty())"))
        // Loaded once the list is the one for the chosen category (Szept 745).
        assertTrue(model.contains("loaded = current,"))
    }
}
