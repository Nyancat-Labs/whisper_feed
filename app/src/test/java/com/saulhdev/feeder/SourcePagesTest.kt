package com.saulhdev.feeder

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.Lifecycle
import com.saulhdev.feeder.data.repository.SourcesRepository
import com.saulhdev.feeder.ui.pages.FeedLibraryPage
import com.saulhdev.feeder.ui.pages.LauncherPage
import com.saulhdev.feeder.ui.pages.SourceEditPage
import com.saulhdev.feeder.ui.pages.SourceListPage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.shadows.ShadowSettings

/** Edit source, the Library, Undo and the Launcher page (Szept 1005). */
class SourcePagesTest : WithPages() {

    private fun field(text: String): SemanticsNodeInteraction {
        val field = hasSetTextAction() and hasText(text)
        // The form is longer than the screen, and the list of sources beside it scrolls too.
        val lists = compose.onAllNodes(hasScrollToNodeAction())
        for (i in lists.fetchSemanticsNodes().indices.reversed()) {
            if (compose.onAllNodes(field).fetchSemanticsNodes().isNotEmpty()) break
            runCatching { lists[i].performScrollToNode(field) }
        }
        return compose.onNode(field)
    }

    private fun waitForField(text: String) = try {
        compose.waitUntil(5_000) {
            compose.waitForIdle()
            runCatching { field(text).assertExists() }.isSuccess
        }
    } catch (_: Throwable) {
        val fields = compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().map { it.config.getOrNull(SemanticsProperties.EditableText)?.text }
        throw AssertionError("No field with $text. Fields: $fields. On screen: ${texts()}")
    }

    @Test
    fun `what is changed on a source is still there after turning the phone, and is what Save stores`() {
        feed(1)
        var closed = false
        show { SourceEditPage(feedId = 1) { closed = true } }
        waitForField("Source 1")
        field("Source 1").performTextReplacement("New name")
        // A category typed, and not added yet.
        field(s(R.string.sources_add_tag)).performTextInput("Cycling")
        turn("+land")
        waitForField("New name")
        waitForField("Cycling")
        compose.waitUntil(5_000) {
            compose.onNodeWithText(s(R.string.action_save)).performClick()
            compose.waitForIdle()
            closed
        }
        waitFor("the edit") { strings("SELECT title || ' ' || tag FROM Feeds") == listOf("New name Cycling") }
    }

    @Test
    fun `unfolding the phone keeps the source open, with what was typed`() {
        feed(1); feed(2)
        show { SourceListPage() }
        waitForText("Source 1")
        compose.onNodeWithText("Source 1").performClick()
        waitForField("Source 1")
        field("Source 1").performTextReplacement("New name")
        turn("w1200dp-h900dp-land")
        waitForField("New name")
        // Beside the list now. Another source is not given what was typed for this one.
        compose.onNodeWithText("Source 2").performClick()
        waitForField("Source 2")
        assertTrue(compose.onAllNodes(hasSetTextAction() and hasText("New name")).fetchSemanticsNodes().isEmpty())
    }

    /** The page had no total: two phones could only be compared by exporting both (Szept 1055). */
    @Test
    fun `the page says how many sources there are, whatever the list shows`() {
        feed(1); feed(2); feed(3, enabled = 0)
        show { SourceListPage() }
        waitForText("3 sources")
        field(s(R.string.sources_search)).performTextInput("Source 2")
        compose.waitUntil(5_000) { compose.waitForIdle(); "Source 1" !in texts() }
        assertTrue("${texts()}", "3 sources" in texts())
        sql("DELETE FROM Feeds WHERE id > 1")
        db.invalidationTracker.refreshAsync()
        waitForText("1 source")
    }

    /** What was typed and left with Back is gone, and no other source is given it (Szept 1041). */
    @Test
    fun `a source left without saving opens as it is saved`() {
        feed(1); feed(2)
        show { SourceListPage() }
        for (next in listOf("Source 2", "Source 1")) {
            waitForText("Source 1")
            compose.onNodeWithText("Source 1").performClick()
            waitForField("Source 1")
            field("Source 1").performTextReplacement("New name")
            back()
            waitForText(next)
            compose.onNodeWithText(next).performClick()
            waitForField(next)
            assertTrue(compose.onAllNodes(hasSetTextAction() and hasText("New name")).fetchSemanticsNodes().isEmpty())
            back()
        }
    }

    /** Every source opened after one was renamed showed the new name as its own, and Save would have stored it. */
    @Test
    fun `renaming a source leaves the next one opened as it is`() {
        feed(1); feed(2)
        show { SourceListPage() }
        waitForText("Source 1")
        compose.onNodeWithText("Source 1").performClick()
        waitForField("Source 1")
        field("Source 1").performTextReplacement("New name")
        compose.waitUntil(5_000) {
            // Off until the source is read.
            compose.onAllNodesWithText(s(R.string.action_save)).fetchSemanticsNodes().isEmpty().also { closed ->
                if (!closed) compose.onNodeWithText(s(R.string.action_save)).performClick()
                compose.waitForIdle()
            }
        }
        waitFor("the new name") { strings("SELECT title FROM Feeds WHERE id = 1") == listOf("New name") }
        waitForText("Source 2")
        compose.onNodeWithText("Source 2").performClick()
        waitForField("Source 2")
        assertTrue(compose.onAllNodes(hasSetTextAction() and hasText("New name")).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `Back closes an open pack before it leaves the Library`() {
        show { FeedLibraryPage() }
        val packs = packs()
        compose.onNodeWithText(packs[0]).performClick()
        waitForText(s(R.string.library_add_none))
        back()
        assertEquals(packs, packs())
        assertFalse(compose.runOnIdle { compose.activity.onBackPressedDispatcher.hasEnabledCallbacks() })
    }

    @Test
    fun `an open pack keeps its ticks when the phone turns`() {
        show { FeedLibraryPage() }
        compose.onNodeWithText(packs()[0]).performClick()
        waitForFeeds()
        compose.onAllNodes(isToggleable()).onFirst().performClick()
        val one = context.resources.getQuantityString(R.plurals.library_add, 1, 1)
        waitForText(one)
        turn("+land")
        waitForText(one)
        back()
        // Opened again, it starts without them.
        compose.onNodeWithText(packs()[0]).performClick()
        waitForFeeds()
        waitForText(s(R.string.library_add_none))
        compose.onAllNodes(isToggleable()).onFirst().assertIsOff()
    }

    @Test
    fun `a pack opens at its top, and the list is where it was after it`() {
        show { FeedLibraryPage() }
        packs()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(20)
        compose.waitForIdle()
        val far = texts()
        // Each row is a name and a number of feeds. Not one of the first, which are under the title.
        compose.onNodeWithText(far[12]).performClick()
        waitForFeeds()
        assertTrue("${texts()}", s(R.string.library_add_none) in texts())
        back()
        assertEquals(far, texts())
    }

    private fun waitForFeeds() = compose.waitUntil(5_000) {
        compose.waitForIdle()
        compose.onAllNodes(isToggleable()).fetchSemanticsNodes().isNotEmpty()
    }

    private fun packs(): List<String> {
        waitForText(s(R.string.library_topics))
        return texts().let { all -> all.drop(all.indexOf(s(R.string.library_topics)) + 1) }
    }

    private fun back() {
        compose.runOnUiThread {
            assertTrue("Back leaves the page", compose.activity.onBackPressedDispatcher.hasEnabledCallbacks())
            compose.activity.onBackPressedDispatcher.onBackPressed()
        }
        compose.waitForIdle()
    }

    @Test
    fun `Undo brings a source back as it was, on or off`() {
        for (id in 1L..4L) feed(id, enabled = if (id % 2 == 0L) 0 else 1)
        // Two with something saved keep their row, two do not.
        article("a", feedId = 1, saved = 1); article("b", feedId = 2, saved = 1)
        val sources = get<SourcesRepository>()
        val before = strings("SELECT title || isEnabled FROM Feeds ORDER BY title")
        for (id in 1L..4L) {
            sources.deleteFeed(id)
            waitFor("source $id to go") { strings("SELECT id FROM Feeds WHERE removedAt = 0 AND title = 'Source $id'").isEmpty() }
            sources.undoDeleteSource()
            waitFor("source $id to be back") { strings("SELECT id FROM Feeds WHERE removedAt = 0 AND title = 'Source $id'").size == 1 }
        }
        assertEquals("one at a time", before, strings("SELECT title || isEnabled FROM Feeds ORDER BY title"))
        runBlocking { sources.deleteSources(strings("SELECT id FROM Feeds").map(String::toLong)) }
        assertEquals(emptyList<String>(), strings("SELECT id FROM Feeds WHERE removedAt = 0"))
        sources.undoDeleteSources()
        waitFor("all four") { strings("SELECT id FROM Feeds WHERE removedAt = 0").size == 4 }
        assertEquals("all together", before, strings("SELECT title || isEnabled FROM Feeds ORDER BY title"))
    }

    @Test
    fun `the Launcher page sees the permission given while it was open`() {
        ShadowSettings.setCanDrawOverlays(false)
        show { LauncherPage() }
        waitForText(s(R.string.launcher_permission_body))
        ShadowSettings.setCanDrawOverlays(true)
        compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        waitForText(s(R.string.launcher_permission_granted))
        assertFalse(s(R.string.launcher_permission_open) in texts())
    }
}
