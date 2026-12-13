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
package com.saulhdev.feeder.ui.components

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.saulhdev.feeder.R
import com.saulhdev.feeder.data.content.BooleanPref
import com.saulhdev.feeder.data.content.asState
import com.saulhdev.feeder.manager.sync.BreakingAlert
import com.saulhdev.feeder.ui.icons.Phosphor
import com.saulhdev.feeder.ui.icons.phosphor.GearSix

/**
 * "Notify me of breaking news", which asks to be allowed to notify.
 *
 * On the test phone notifications were denied and the switch was on, and
 * nothing said a single alert could never arrive (Szept 757). Switching it
 * on now asks Android, from 13 on; and while it is on with notifications off,
 * a card says so and opens the page that changes it. Read again on every
 * return to the screen, so coming back with them allowed clears it at once.
 */
@Composable
fun BreakingAlertsPreference(pref: BooleanPref, index: Int, groupSize: Int) {
    val context = LocalContext.current
    val on by pref.asState()
    var allowed by remember { mutableStateOf(BreakingAlert.canNotify(context)) }
    LifecycleResumeEffect(Unit) {
        allowed = BreakingAlert.canNotify(context)
        onPauseOrDispose { }
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        allowed = BreakingAlert.canNotify(context)
    }

    Column {
        SwitchPreference(
            pref = pref,
            index = index,
            groupSize = groupSize,
            onCheckedChange = { checked ->
                if (checked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !BreakingAlert.canNotify(context)
                ) {
                    // After two refusals Android answers no without asking;
                    // the card below is then the way through.
                    ask.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
        )
        if (on && !allowed) {
            Card(modifier = Modifier.padding(top = 8.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.notifications_off_title),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.notifications_off_body),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(12.dp))
                    ActionButton(
                        text = stringResource(R.string.notifications_off_action),
                        icon = Phosphor.GearSix,
                        onClick = { openNotificationSettings(context) },
                    )
                }
            }
        }
    }
}

/** Android's notification page for Whisper, or its app page where that is missing. */
private fun openNotificationSettings(context: Context) {
    try {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        )
    } catch (_: ActivityNotFoundException) {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${context.packageName}"))
        )
    }
}
