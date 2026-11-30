package com.saulhdev.feeder

import com.saulhdev.feeder.data.entity.SORT_CHRONOLOGICAL
import com.saulhdev.feeder.data.entity.SORT_SOURCE
import com.saulhdev.feeder.data.entity.SORT_TITLE
import com.saulhdev.feeder.ui.pages.defaultSortAsc
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Owner, 30 November (Szept 561): picking a sort type kept the direction of
 * the last one, so Date came up "Oldest first" after Title A–Z, and Title
 * came up Z–A after Date. Each type now starts its natural way round.
 */
class SortDefaultDirectionTest {
    @Test
    fun `date starts newest first, title and source start A to Z`() {
        assertFalse("Date: newest first", defaultSortAsc(SORT_CHRONOLOGICAL))
        assertTrue("Title: A–Z", defaultSortAsc(SORT_TITLE))
        assertTrue("Source: A–Z", defaultSortAsc(SORT_SOURCE))
    }

    @Test
    fun `the sheet resets the direction only when the type changes`() {
        val sheet = File("src/main/java/com/saulhdev/feeder/ui/pages/SortFilterSheet.kt").readText()
        assertTrue(sheet.contains("if (it != sortOption) sortAscOption = defaultSortAsc(it)"))
    }
}
