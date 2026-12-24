package com.saulhdev.feeder

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.saulhdev.feeder.data.repository.SourcesRepository
import com.saulhdev.feeder.ui.pages.SortFilterSheet
import com.saulhdev.feeder.viewmodels.SortFilterViewModel
import com.sun.management.ThreadMXBean
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.management.ManagementFactory

/**
 * The filter sheet's chips for the sources and the tags. Google Play listed a
 * crash there for lack of memory, in 1.0.5.
 */
class FilterSheetTest : WithPages() {

    /** The sheet, open at its sources, with [off] switched off. */
    private fun sheet(count: Int, off: Collection<Long>) {
        prefs.tagsFilter.setValue(emptySet())
        prefs.sourcesFilter.setValue(off.map { "$it" }.toSet())
        val model = get<SortFilterViewModel>()
        waitFor("the sources") {
            model.sheetState.value.let { it.activeSources.size == count && it.sortFilter.sourcesFilter.size == off.size }
        }
        show { SortFilterSheet(viewModel = model, onDismiss = {}) }
        compose.onAllNodes(hasScrollToIndexAction()).onFirst()
            .performScrollToNode(hasText(s(R.string.title_sources)))
        compose.waitForIdle()
    }

    /** Every source chip on the screen and whether it is on, in order. */
    private fun chips(): List<Pair<String, Boolean>> =
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Selected)).fetchSemanticsNodes().mapNotNull { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text?.takeIf { it.startsWith("Source ") }
                ?.let { it to node.config[SemanticsProperties.Selected] }
        }

    private fun tap(text: String) {
        compose.onAllNodesWithText(text).onFirst().performClick()
        compose.waitForIdle()
    }

    @Test
    fun `a source that comes in while the sheet is open is on, and the others stay as they are`() {
        feed(1, "Source A")
        feed(2, "Source B", enabled = 0)
        feed(3, "Source C")
        sheet(2, off = listOf(3L))
        assertEquals(listOf("Source A" to true, "Source C" to false), chips())

        runBlocking { get<SourcesRepository>().setEnabled(listOf(2L), true) }
        compose.waitUntil(5_000) { compose.waitForIdle(); chips().size == 3 }
        assertEquals(listOf("Source A" to true, "Source B" to true, "Source C" to false), chips())

        tap("Source B")
        assertEquals(listOf("Source A" to true, "Source B" to false, "Source C" to false), chips())
        tap(s(R.string.action_apply))
        waitFor("the choice to be kept") { prefs.sourcesFilter.getValue() == setOf("2", "3") }
    }

    @Test
    fun `all off, all on, and one by one`() {
        for (id in 1..4L) feed(id, "Source $id")
        sheet(4, off = listOf(2L))
        tap(s(R.string.deselect_all))
        assertEquals(List(4) { false }, chips().map { it.second })
        tap("Source 3")
        assertEquals(listOf(false, false, true, false), chips().map { it.second })
        tap(s(R.string.select_all))
        assertEquals(List(4) { true }, chips().map { it.second })
    }

    /**
     * Each chip kept the whole list of what is off as a text of its own, to
     * tell when it changed: two taps took 17 MB with four hundred sources
     * off, and 5 MB with none.
     */
    @Test
    fun `a tap costs the same however many sources are off`() {
        for (id in 1001..1400L) feed(id, "Source $id")
        sheet(400, off = (1001..1400L).toList())
        val withAllOff = cost()
        tap(s(R.string.select_all))
        val withNoneOff = cost()
        assertTrue("$withAllOff bytes with all off, $withNoneOff with none", withAllOff < withNoneOff * 2)
    }

    /** What two taps on one chip take from memory, off and on again; the first two are for practice. */
    private fun cost(): Long {
        val threads = ManagementFactory.getThreadMXBean() as ThreadMXBean
        repeat(2) { tap("Source 1001") }
        val before = threads.getThreadAllocatedBytes(Thread.currentThread().id)
        repeat(2) { tap("Source 1001") }
        return threads.getThreadAllocatedBytes(Thread.currentThread().id) - before
    }
}
