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
package com.saulhdev.feeder.utils

import android.os.SystemClock

/**
 * Whether the reader is away on something Whisper itself opened: an article
 * in the browser, a link, a share.
 *
 * With "Hide", what was read goes once the reader leaves the feed, but not on
 * such a trip: it ends where it began, and the page has to look the same
 * (GitHub #41, Szept 1073). The app and the launcher page have one each.
 */
class TripOut {
    private var since: Long? = null

    val isOut: Boolean get() = since != null

    fun begins(now: Long = SystemClock.elapsedRealtime()) {
        since = now
    }

    /** The reader is back. True if it took so long that it was leaving after all. */
    fun ends(now: Long = SystemClock.elapsedRealtime()): Boolean {
        val began = since ?: return false
        since = null
        return now - began > TRIP_MAX_MS
    }
}

/** Longer than nearly any article takes, and shorter than a night. */
const val TRIP_MAX_MS = 60L * 60 * 1000
