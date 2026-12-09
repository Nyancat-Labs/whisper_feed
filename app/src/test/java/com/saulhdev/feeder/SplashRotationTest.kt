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

import android.app.Application
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.saulhdev.feeder.ui.pages.SPLASH_TAG
import com.saulhdev.feeder.ui.pages.WhisperSplash
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The owner's test of preview 112631d (9 December 2026): turning the phone
 * played the splash again, both ways. It belongs to starting Whisper only.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SplashRotationTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `the splash shows once, not again after a rotation`() {
        compose.mainClock.autoAdvance = false
        var shown by mutableStateOf(true)
        compose.setContent {
            // Leaving and re-entering a SaveableStateProvider is what a
            // rotation does to this screen: plain remember starts over,
            // rememberSaveable comes back.
            val holder = rememberSaveableStateHolder()
            if (shown) holder.SaveableStateProvider("main") {
                WhisperSplash(ready = true, enabled = true) { Text("feed") }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag(SPLASH_TAG).assertExists()

        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithTag(SPLASH_TAG).assertDoesNotExist()

        // The rotation.
        compose.runOnUiThread { shown = false; Snapshot.sendApplyNotifications() }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("feed").assertDoesNotExist()
        compose.runOnUiThread { shown = true; Snapshot.sendApplyNotifications() }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("feed").assertExists()
        compose.onNodeWithTag(SPLASH_TAG).assertDoesNotExist()
    }
}
