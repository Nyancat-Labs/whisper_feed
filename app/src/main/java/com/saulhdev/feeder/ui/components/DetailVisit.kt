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

import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.navigation.ThreePaneScaffoldNavigator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow

/**
 * Holds what the detail pane keeps through a turn of the phone, for as long
 * as one thing is open in it. Its content goes in a SaveableStateProvider
 * with the id of what is open.
 *
 * The scaffold keeps one state for the pane, whatever is in it, and gave it
 * to the next thing opened. After one source was renamed, the next one showed
 * that name as its own, and Save would have stored it; an article opened as
 * far down as the one before it had been read (Szept 1041).
 */
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun rememberDetailVisit(navigator: ThreePaneScaffoldNavigator<Any>): SaveableStateHolder {
    val kept = rememberSaveableStateHolder()
    var last by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(navigator) {
        snapshotFlow {
            navigator.currentDestination
                ?.takeIf { it.pane == ListDetailPaneScaffoldRole.Detail }
                ?.contentKey?.toString()
        }.collect { open ->
            // Closed, or another one opened: what was kept goes, so the same
            // one opened again starts afresh as well.
            if (open != last) {
                last?.let(kept::removeState)
                last = open
            }
        }
    }
    return kept
}
