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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saulhdev.feeder.R
import com.saulhdev.feeder.ui.icons.Phosphor
import com.saulhdev.feeder.ui.icons.phosphor.X
import com.saulhdev.feeder.ui.overlay.CARD_MARGIN
import com.saulhdev.feeder.ui.overlay.CARD_PANEL_GAP
import com.saulhdev.feeder.ui.overlay.LIST_PICTURE_SIZE
import com.saulhdev.feeder.ui.overlay.leadPictureHeight
import com.saulhdev.feeder.utils.LAYOUT_LIST
import com.saulhdev.feeder.utils.LAYOUT_LIST_PICTURES
import com.saulhdev.feeder.utils.LAYOUT_MOSAIC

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
    // First: it changes where a FreshRSS reader's articles come from, and
    // says where to change it back: owner, 15 December, Szept 837.
    R.string.whats_new_4,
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

/** Which shape the card takes in a layout (owner, 15 December: a prominent article in every view). */
enum class WhatsNewShape { Lead, Tile, Row, RowWithPicture }

fun whatsNewShape(layout: String): WhatsNewShape = when (layout) {
    LAYOUT_LIST -> WhatsNewShape.Row
    LAYOUT_LIST_PICTURES -> WhatsNewShape.RowWithPicture
    LAYOUT_MOSAIC -> WhatsNewShape.Tile
    // Cards and Magazine: a lead story's card.
    else -> WhatsNewShape.Lead
}

/**
 * The release's news as an article at the top of the feed (Szept 404, 836).
 *
 * Drawn like a story, in the shape a top story takes in the reader's layout:
 * a lead card in Cards and Magazine, a tile across both columns in Mosaic, a
 * row like the others in the two lists. Not an article in the database: one
 * would be marked read on scroll, count in the reading statistics and in what
 * Whisper learns, turn up in search and offer Save and Share, none of which
 * fit news about the app. The picture is drawn here, so nothing is fetched
 * and nothing needs translating. A tap opens the changelog and, like a story
 * read, the card is gone when the reader comes back; the × puts it away
 * without opening anything. Either is for this release.
 */
@Composable
fun WhatsNewItem(
    layout: String,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val openLabel = stringResource(R.string.whats_new_all_changes)
    val open = Modifier.clickable(onClickLabel = openLabel, role = Role.Button, onClick = onOpen)
    val title = stringResource(R.string.whats_new_title, WHATS_NEW_NAME)
    when (whatsNewShape(layout)) {
        WhatsNewShape.Lead -> Column(
            modifier
                .fillMaxWidth()
                .padding(vertical = CARD_PANEL_GAP)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .then(open),
        ) {
            // A lead story's picture, by the stories' own rule, so the two
            // can't drift apart.
            val window = LocalWindowInfo.current.containerSize.height
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val height = with(LocalDensity.current) { leadPictureHeight(constraints.maxWidth, window).toDp() }
                ReleasePicture(Modifier.fillMaxWidth().height(height), onClose = onClose)
            }
            Column(Modifier.padding(horizontal = CARD_MARGIN, vertical = 12.dp)) {
                Headline(title, MaterialTheme.typography.titleMedium)
                Notes(Modifier.padding(top = 2.dp))
                Byline(Modifier.padding(top = 10.dp))
            }
        }

        WhatsNewShape.Tile -> Column(
            modifier
                .fillMaxWidth()
                .padding(6.dp)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .then(open),
        ) {
            // A main story's tile: across both columns, two by one.
            ReleasePicture(Modifier.fillMaxWidth().aspectRatio(2f), onClose = onClose)
            Column(Modifier.padding(10.dp)) {
                Headline(title, MaterialTheme.typography.titleMedium)
                Notes(Modifier.padding(top = 2.dp))
                Byline(Modifier.padding(top = 8.dp))
            }
        }

        WhatsNewShape.Row, WhatsNewShape.RowWithPicture -> Row(
            modifier
                .fillMaxWidth()
                .then(open)
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Headline(title, MaterialTheme.typography.titleSmall, maxLines = 2)
                Spacer(Modifier.height(4.dp))
                Byline()
            }
            if (whatsNewShape(layout) == WhatsNewShape.RowWithPicture) {
                Spacer(Modifier.width(12.dp))
                ReleasePicture(
                    Modifier.size(LIST_PICTURE_SIZE).clip(MaterialTheme.shapes.medium),
                    small = true,
                )
            }
            CloseButton(onClose, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Headline(text: String, style: androidx.compose.ui.text.TextStyle, maxLines: Int = 3) {
    Text(
        text = text,
        style = style,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Every line in full: there are only a few, and they are the point. */
@Composable
private fun Notes(modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        WHATS_NEW_NOTES.forEach { note ->
            Text(
                text = "\u2022 " + stringResource(note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** As a story's: the feed's mark, the category, the name. Whisper's own icon is the mark. */
@Composable
private fun Byline(modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(R.mipmap.ic_launcher_foreground),
            contentDescription = null,
            // The foreground has the launcher's safe-zone margin; drawn larger
            // than a source's mark so the waves come out the same size.
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(R.string.whats_new_category).uppercase() + " · " + stringResource(R.string.app_name),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CloseButton(onClose: () -> Unit, tint: Color) {
    IconButton(onClick = onClose) {
        Icon(Phosphor.X, contentDescription = stringResource(R.string.action_close), tint = tint)
    }
}

/**
 * The release's picture, drawn rather than fetched or made for each release
 * (owner, 15 December): Whisper's waves large in the middle, on the brand's
 * blue, and the version in the bottom right corner. [small] for a list's
 * thumbnail: the waves only.
 */
@Composable
private fun ReleasePicture(modifier: Modifier, small: Boolean = false, onClose: (() -> Unit)? = null) {
    Box(
        modifier.background(Brush.linearGradient(listOf(Color(0xFF2340B8), Color(0xFF101A4A), Color(0xFF0A0F2A)))),
    ) {
        Image(
            painter = painterResource(R.mipmap.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.fillMaxSize().align(Alignment.Center),
        )
        if (!small) {
            Text(
                text = WHATS_NEW_NAME,
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 10.dp),
            )
        }
        if (onClose != null) {
            Box(Modifier.align(Alignment.TopEnd).padding(4.dp)) { CloseButton(onClose, tint = Color.White) }
        }
    }
}
