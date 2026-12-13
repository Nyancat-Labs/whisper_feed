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

import android.app.Application
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performClick
import com.saulhdev.feeder.R
import com.saulhdev.feeder.ui.components.ComposeSwitchView
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Szept 763: switch rows such as "Show in All" reported checkable=false and
 * checked=false whatever their state, so a screen reader could not say
 * whether they were on. The row is now one toggleable control.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SwitchRowAccessibilityTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `a switch row is one toggleable control that reports its state`() {
        var value = false
        compose.setContent {
            ComposeSwitchView(titleId = R.string.pref_breaking_news, onCheckedChange = { value = it })
        }
        compose.onAllNodes(isToggleable()).assertCountEquals(1)
        compose.onAllNodes(isToggleable())[0].assertIsOff().performClick()
        compose.onAllNodes(isToggleable())[0].assertIsOn()
        assertEquals(true, value)
    }

    @Test
    fun `settings switches pass their state to the row`() {
        val pref = File("src/main/java/com/saulhdev/feeder/ui/components/SwitchPreference.kt").readText()
        assertEquals(true, pref.contains("checked = checked,\n"))
    }
}
