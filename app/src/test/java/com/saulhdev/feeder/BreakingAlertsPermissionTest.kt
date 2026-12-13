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

import android.Manifest
import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.test.core.app.ApplicationProvider
import com.saulhdev.feeder.R
import com.saulhdev.feeder.data.content.BooleanPref
import com.saulhdev.feeder.ui.components.BreakingAlertsPreference
import com.saulhdev.feeder.ui.icons.Phosphor
import com.saulhdev.feeder.ui.icons.phosphor.Megaphone
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/**
 * Szept 757: breaking-news alerts on, notifications denied, and nothing said
 * that no alert could arrive.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class BreakingAlertsPermissionTest {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val tmp = TemporaryFolder()

    private val app = ApplicationProvider.getApplicationContext<Application>()

    private fun showAlertsSwitchedOn() {
        val pref = BooleanPref(
            titleId = R.string.pref_breaking_alerts,
            icon = Phosphor.Megaphone,
            key = booleanPreferencesKey("alerts"),
            dataStore = PreferenceDataStoreFactory.create { File(tmp.root, "t.preferences_pb") },
            defaultValue = true,
        )
        compose.setContent { BreakingAlertsPreference(pref = pref, index = 0, groupSize = 1) }
    }

    @Test
    fun `alerts on with notifications denied says so`() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        showAlertsSwitchedOn()
        compose.onNodeWithText(app.getString(R.string.notifications_off_title)).assertExists()
        compose.onNodeWithText(app.getString(R.string.notifications_off_action)).assertExists()
    }

    @Test
    fun `alerts on with notifications allowed says nothing more`() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        showAlertsSwitchedOn()
        compose.onNodeWithText(app.getString(R.string.notifications_off_title)).assertDoesNotExist()
    }
}
