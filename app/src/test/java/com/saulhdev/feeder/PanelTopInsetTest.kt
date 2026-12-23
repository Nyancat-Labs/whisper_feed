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

import com.saulhdev.feeder.manager.service.panelTopInset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The panel's header sat under the clock on an Xperia (1.0.8, 23 December 2026). */
class PanelTopInsetTest {

    @Test
    fun `the window's own report is used, taller or shorter than the platform's bar`() {
        assertEquals(140, panelTopInset(reported = 140, platformBar = 96))
        assertEquals(60, panelTopInset(reported = 60, platformBar = 96))
    }

    @Test
    fun `a report of nothing still leaves room for the bar`() {
        assertEquals(96, panelTopInset(reported = 0, platformBar = 96))
    }

    @Test
    fun `the panel asks it every time, and counts a hidden bar`() {
        val view = File("src/main/java/com/saulhdev/feeder/manager/service/OverlayView.kt").readText()
        assertTrue(view.contains("topInsetPx.intValue = panelTopInset(statusBarTop, getStatusBarHeight())"))
        assertTrue(view.contains("getInsetsIgnoringVisibility(WindowInsetsCompat.Type.statusBars()).top"))
    }
}
