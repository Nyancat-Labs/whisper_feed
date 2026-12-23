package com.saulhdev.feeder

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Tapping a category chip showed the previous list for about a second, "113
 * new" and all, before the chip's own (ADB run 12 December 2026, Szept 745).
 * The timing needs a slow phone to show, so this pins the parts of the fix.
 */
class ChipSwitchTest {

    private val vm = File("src/main/java/com/saulhdev/feeder/viewmodels/ArticleListViewModel.kt").readText()

    @Test
    fun `the rows carry the category they were asked for`() {
        assertTrue(vm.contains("chips, searching, all, focused, muted, mutedTags, requested = categories,"))
        assertTrue(vm.contains(".map { ScopedArticles(it, scope.requested, scope.searchKey) }"))
        assertTrue(vm.contains("ProcessedFeed(processed, filter.focusedSource, scoped.categories, query)"))
    }

    @Test
    fun `a list for another category is held back as not loaded`() {
        assertTrue(vm.contains("val current = feed.categories == chosen"))
        assertTrue(vm.contains("articles = if (current) feed.articles else emptyList()"))
        assertTrue(vm.contains("loaded = current,"))
    }

    private val page = File("src/main/java/com/saulhdev/feeder/ui/pages/ArticleListPage.kt").readText()

    @Test
    fun `no empty-state message while the rows wait for their frame`() {
        // Szept 759, 760: the rows had arrived, the frame was still empty,
        // and "Nothing matches" (or "first fetch" during a sync) flashed.
        assertTrue(page.contains("(!state.loaded || state.articles.isNotEmpty())"))
        assertTrue(page.contains("frame.articles.isEmpty() && state.articles.isEmpty() && state.loaded"))
    }

    @Test
    fun `a search with no results waits for the chip and keeps the chips`() {
        // Szept 768: switching chips mid-search flashed "Nothing matches",
        // and the message replaced the chip row.
        val panel = File("src/main/java/com/saulhdev/feeder/ui/overlay/FeedScaffold.kt").readText()
        assertTrue(panel.contains("frame.articles.isEmpty() && articles.isEmpty() && isLoaded"))
        for (src in listOf(page, panel)) {
            val at = src.indexOf("SearchEmptyState(")
            assertTrue(src.lastIndexOf("header()", at) > src.lastIndexOf("} else", at))
        }
    }
}
