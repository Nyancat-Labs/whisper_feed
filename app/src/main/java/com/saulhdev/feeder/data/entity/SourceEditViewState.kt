/*
 * This file is part of Neo Feed
 * Copyright (c) 2025   Neo Feed Team
 *
 *  This program is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as
 *  published by the Free Software Foundation, either version 3 of the
 *  License, or (at your option) any later version.
 *
 *  This program is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 */

package com.saulhdev.feeder.data.entity

import android.os.Parcelable
import androidx.compose.runtime.Immutable
import kotlinx.parcelize.Parcelize

@Immutable
@Parcelize
data class SourceEditViewState(
    val title: String = "",
    val url: String = "",
    val tag: String = "",
    val fullTextByDefault: Boolean = true,
    /** Skips full text even while Settings fetches it for every feed (Szept 463). */
    val fullTextOff: Boolean = false,
    val isEnabled: Boolean = true,
    val showInAll: Boolean = true,
    /** "" follows Settings; otherwise reader or browser (sheet 113). */
    val openMode: String = "",
) : Parcelable

/**
 * The source as just loaded, with the reader's changes kept (Szept 696, item 5).
 *
 * The load lands after the form is drawn, slowly while a sync holds the
 * database. It used to replace the form whole, so a switch flicked in that gap
 * was undone and Save stored the old value: "Keep this source on" needed two
 * tries on the 9 December run. Whatever differs from what the form started
 * with is the reader's; everything else comes from [fresh], which matters
 * because the form can start with the previous source's values.
 */
fun keepEdits(
    started: SourceEditViewState,
    edited: SourceEditViewState,
    fresh: SourceEditViewState,
): SourceEditViewState = SourceEditViewState(
    title = if (edited.title != started.title) edited.title else fresh.title,
    url = if (edited.url != started.url) edited.url else fresh.url,
    tag = if (edited.tag != started.tag) edited.tag else fresh.tag,
    fullTextByDefault = if (edited.fullTextByDefault != started.fullTextByDefault) edited.fullTextByDefault else fresh.fullTextByDefault,
    fullTextOff = if (edited.fullTextOff != started.fullTextOff) edited.fullTextOff else fresh.fullTextOff,
    isEnabled = if (edited.isEnabled != started.isEnabled) edited.isEnabled else fresh.isEnabled,
    showInAll = if (edited.showInAll != started.showInAll) edited.showInAll else fresh.showInAll,
    openMode = if (edited.openMode != started.openMode) edited.openMode else fresh.openMode,
)
