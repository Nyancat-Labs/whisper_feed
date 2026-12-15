package com.saulhdev.feeder

import com.saulhdev.feeder.data.entity.SourceEditViewState
import com.saulhdev.feeder.data.entity.keepEdits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * "Keep this source on" + Save needed two tries during a sync (Szept 696,
 * item 5): the source's own row arrived after the switch was flicked and
 * replaced the form whole.
 */
class SourceEditLateLoadTest {

    private val previous = SourceEditViewState(title = "Previous source", url = "https://example.org/a.xml", isEnabled = true)
    private val fresh = SourceEditViewState(title = "This source", url = "https://example.org/b.xml", tag = "News", isEnabled = true, showInAll = false)

    @Test
    fun `a switch flicked before the load lands is kept`() {
        val edited = previous.copy(isEnabled = false)
        val merged = keepEdits(previous, edited, fresh)
        assertEquals(false, merged.isEnabled)
    }

    @Test
    fun `everything not touched comes from this source, not the previous one`() {
        val merged = keepEdits(previous, previous.copy(isEnabled = false), fresh)
        assertEquals("This source", merged.title)
        assertEquals("https://example.org/b.xml", merged.url)
        assertEquals("News", merged.tag)
        assertEquals(false, merged.showInAll)
    }

    @Test
    fun `nothing touched is simply the source`() {
        assertEquals(fresh, keepEdits(previous, previous, fresh))
    }

    @Test
    fun `the page asks after the load, and Save waits for this source`() {
        val page = File("src/main/java/com/saulhdev/feeder/ui/pages/SourceEditPage.kt").readText()
        assertTrue(page.contains("if (hasEdited) keepEdits(started, editState.value, fresh) else fresh"))
        assertTrue(page.contains("enabled = loadedHere || feedId == -1L"))
    }
}
