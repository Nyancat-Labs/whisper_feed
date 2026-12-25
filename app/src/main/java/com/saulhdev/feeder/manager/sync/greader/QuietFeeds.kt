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
package com.saulhdev.feeder.manager.sync.greader

import com.saulhdev.feeder.utils.FeedFetch
import com.saulhdev.feeder.utils.FetchKind
import com.saulhdev.feeder.utils.MAX_RECHECK_MS

/*
 * Sources the sync server carries and has had nothing from for longer than
 * usual (Szept 1051).
 *
 * A server doesn't say that it can no longer fetch a feed: its articles just
 * stop. Every source it carries counted as fetched, so one that had died was
 * never listed under "Feeds that stopped working", and nobody was told. The
 * phone now asks the site itself, for the sources that are late by their own
 * rhythm. Only those: one that only the server can read (a login kept there,
 * a scraped page) fails here, and must not be reported for being quiet for a
 * weekend.
 */

/** Something came from a source within this: nothing to look into. */
const val QUIET_AFTER_MS = 24 * 60 * 60_000L

/** Too few times to tell a rhythm by: late after this. */
const val QUIET_UNKNOWN_MS = 14 * QUIET_AFTER_MS

/** However rarely a source publishes, it is looked at after this. */
const val QUIET_AT_MOST_MS = 60 * QUIET_AFTER_MS

/** How many of a source's newest articles its rhythm is told by. */
const val QUIET_RHYTHM_ITEMS = 200

/** How many the server is asked about, and the phone asks itself, in one sync. */
const val QUIET_ASKS_A_SYNC = 20
const val QUIET_CHECKS_A_SYNC = 10

/**
 * From when a source is late, in milliseconds, going by when the server took
 * its articles in ([takenIn], any order): half as long again as the longest
 * it usually goes without. Articles taken in within the same hour count once,
 * so the lot that comes when a source is added isn't taken for a rhythm; and
 * with enough of them the longest gap is left out, as one long silence, or a
 * server that was off, is not a habit. 0, late already, with none at all.
 */
fun lateFrom(takenIn: List<Long>): Long {
    val times = takenIn.sorted().distinctBy { it / HOUR_MS }
    val newest = takenIn.maxOrNull() ?: return 0L
    if (times.size < 3) return newest + QUIET_UNKNOWN_MS
    val gaps = times.zipWithNext { a, b -> b - a }.sortedDescending()
    val usual = if (gaps.size >= 10) gaps[1] else gaps[0]
    return newest + (usual + usual / 2).coerceIn(QUIET_AFTER_MS, QUIET_AT_MOST_MS)
}

/**
 * Whether the phone should ask a late source's site now: once a day while it
 * answers, and as often as the slowest source is otherwise asked while it
 * fails, so a source that is gone is known within a day. Tries with no
 * network say nothing about the site.
 */
fun quietCheckDue(now: Long, fetches: List<FeedFetch>, failures: Int): Boolean {
    val last = fetches.firstOrNull { it.kind != FetchKind.NoNetwork }?.at ?: return true
    return now - last !in 0 until (if (failures > 0) MAX_RECHECK_MS else QUIET_AFTER_MS)
}

private const val HOUR_MS = 60 * 60_000L
