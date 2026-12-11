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

package com.saulhdev.feeder.manager.sync.greader

import com.saulhdev.feeder.utils.normalizeFeedUrl
import java.net.URL

/**
 * Whether a feed is also subscribed on the sync server.
 *
 * Whisper fetches every feed itself, so a feed only the server can read (a
 * scraped page, one behind a login) fails here and lands in "Feeds that
 * stopped working" while it works on the server (Szept 712). Deleting it or
 * changing its address here then changes the server's subscription too, for
 * every app the reader uses with it. Pages that offer those actions use this
 * to say so first.
 *
 * [everOnServer] is [GoogleReaderState.everOnServer]: Whisper's keys for the
 * feeds the server held at the last sync, which is [normalizeFeedUrl] of the
 * feed's address here, whether it was matched by address, alias or title.
 */
fun onSyncServer(feedUrl: URL, signedIn: Boolean, everOnServer: Set<String>): Boolean =
    signedIn && normalizeFeedUrl(feedUrl) in everOnServer
