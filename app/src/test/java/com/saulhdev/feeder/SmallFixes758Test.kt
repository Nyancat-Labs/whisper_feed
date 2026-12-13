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

import com.saulhdev.feeder.ui.overlay.cardSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Small fixes from the test phone's 5c963cb run (Szept 758). */
class SmallFixes758Test {

    @Test
    fun `tabs and line breaks in a summary become single spaces`() {
        assertEquals("Ancient site found near the river", cardSummary("\t\tAncient site\n\tfound  near the river \n"))
    }

    @Test
    fun `the switch-off summary no longer promises the articles stay`() {
        val en = File("src/main/res/values/strings.xml").readText()
        val line = Regex("""<string name="source_enabled_summary">(.*?)</string>""").find(en)!!.groupValues[1]
        assertFalse(line.contains("already collected stay"))
        assertTrue(line.contains("after a day"))
    }

    @Test
    fun `the package name breaks only at its dots`() {
        val about = File("src/main/java/com/saulhdev/feeder/ui/pages/AboutPage.kt").readText()
        assertTrue(about.contains("BuildConfig.APPLICATION_ID.replace(\".\", \".\\u200B\")"))
    }

    @Test
    fun `diagnostics count sources kept out of All on their own`() {
        val diag = File("src/main/java/com/saulhdev/feeder/utils/Diagnostics.kt").readText()
        assertFalse(diag.contains("hidden sources count here"))
        assertTrue(diag.contains("Kept out of All:"))
    }
}
