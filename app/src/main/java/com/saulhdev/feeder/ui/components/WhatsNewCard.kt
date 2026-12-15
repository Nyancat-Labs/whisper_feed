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

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.saulhdev.feeder.R
import com.saulhdev.feeder.ui.icons.Phosphor
import com.saulhdev.feeder.ui.icons.phosphor.X

/**
 * The release the notes below describe, by version code, and its name.
 *
 * Changed at each release, with [WHATS_NEW_NOTES] and their strings in every
 * language (docs/HANDOVER.md, "README with every release"). A release that forgets leaves this below its own
 * version code, and the card then stays away rather than repeating the last
 * release's news.
 */
const val WHATS_NEW_FOR = 10
const val WHATS_NEW_NAME = "1.0.9"

/** 3-5 short lines for the release; the full list is the changelog. */
val WHATS_NEW_NOTES = listOf(
    R.string.whats_new_1,
    R.string.whats_new_2,
    R.string.whats_new_3,
)

/**
 * Whether the feed shows the card (Szept 404, board 131).
 *
 * After an update only: the welcome has been seen, the notes are this build's
 * own (or, on a preview, the release it is heading for), and the reader has
 * not closed them for that release yet.
 */
fun showWhatsNew(seen: Long, onboardingSeen: Boolean, versionCode: Int, notesFor: Int = WHATS_NEW_FOR): Boolean =
    onboardingSeen && notesFor >= versionCode && seen < notesFor

/**
 * What a fresh install counts as already seen: everything up to now, so the
 * first thing a new reader meets is the welcome, not news of a release they
 * never had the one before.
 */
fun seenOnFreshInstall(versionCode: Int, notesFor: Int = WHATS_NEW_FOR): Long =
    maxOf(versionCode, notesFor).toLong()

/** Installed and never updated since: Android sets both times at install. */
fun isFreshInstall(context: Context): Boolean = try {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    info.firstInstallTime == info.lastUpdateTime
} catch (_: PackageManager.NameNotFoundException) {
    false
}

/**
 * The card itself, at the top of the feed: the release's few lines, a way to
 * the full changelog and an × that puts it away for good.
 */
@Composable
fun WhatsNewCard(
    onAllChanges: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(start = 16.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.whats_new_title, WHATS_NEW_NAME),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f).padding(top = 8.dp),
                )
                IconButton(onClick = onClose) {
                    Icon(Phosphor.X, contentDescription = stringResource(R.string.action_close))
                }
            }
            Column(modifier = Modifier.padding(end = 16.dp)) {
                WHATS_NEW_NOTES.forEach { note ->
                    Text(
                        text = "• " + stringResource(note),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 2.dp),
                    )
                }
            }
            TextButton(onClick = onAllChanges) {
                Text(stringResource(R.string.whats_new_all_changes))
            }
        }
    }
}
