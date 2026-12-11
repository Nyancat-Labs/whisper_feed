/*
 * This file is part of Whisper
 * Copyright (c) 2026   Whisper contributors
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
 */

package com.saulhdev.feeder.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.saulhdev.feeder.data.content.SyncAccount
import com.saulhdev.feeder.manager.sync.greader.GoogleReaderState
import com.saulhdev.feeder.manager.sync.greader.onSyncServer
import org.koin.compose.koinInject
import java.net.URL

/**
 * A check for "this feed is also on the sync server", read once when the
 * page opens. The set changes only when a sync runs, and a page that offers
 * Delete is not open across one for long enough to matter. See onSyncServer.
 */
@Composable
fun rememberOnSyncServer(): (URL) -> Boolean {
    val context = LocalContext.current
    val account: SyncAccount = koinInject()
    val signedIn = account.isSignedIn
    val keys = remember(signedIn) {
        if (signedIn) GoogleReaderState.everOnServer(context) else emptySet()
    }
    return { url -> onSyncServer(url, signedIn, keys) }
}
