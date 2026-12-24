/*
 * This file is part of Neo Feed
 * Copyright (c) 2022   Neo Feed Team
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

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import coil.annotation.ExperimentalCoilApi
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.saulhdev.feeder.ui.overlay.SourceMark
import com.saulhdev.feeder.utils.extensions.launchView

/** Somebody Whisper is owed to. [photo] is a picture in the app, or null for a letter, as a source without a logo has. */
@ExperimentalCoilApi
@Composable
fun ContributorRow(
    @StringRes nameId: Int,
    @StringRes roleId: Int,
    @DrawableRes photo: Int?,
    url: String,
    index: Int = 0,
    groupSize: Int = 1
) {
    val context = LocalContext.current

    BasePreference(
        titleId = nameId,
        onClick = { context.launchView(url) },
        summaryId = roleId,
        index = index,
        groupSize = groupSize,
        startWidget = {
            if (photo == null) SourceMark(
                iconUrl = null,
                sourceName = stringResource(id = nameId),
                size = 40.dp,
                // The name is read out beside it.
                modifier = Modifier.clearAndSetSemantics { },
            ) else Image(
                painter = rememberAsyncImagePainter(
                    ImageRequest.Builder(LocalContext.current).data(data = photo)
                        .apply(block = fun ImageRequest.Builder.() {
                            crossfade(true)
                        }).build()
                ),
                contentDescription = stringResource(id = nameId),
                modifier = Modifier
                    .clip(CircleShape)
                    // The size of every other row's icon, so the names start
                    // where every other row's text does (review 36).
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12F))
            )
        }
    )
}
