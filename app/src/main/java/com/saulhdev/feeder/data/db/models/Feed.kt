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

package com.saulhdev.feeder.data.db.models

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.saulhdev.feeder.data.db.ID_UNSET
import com.saulhdev.feeder.utils.sloppyLinkToStrictURL
import java.net.URL
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * A feed that has never been fetched.
 *
 * Zero rather than a null column: `lastSync` is not null anywhere else and
 * making it nullable would put a `?` on every read for the sake of one case
 * that has a perfectly good value already.
 */
val NEVER_SYNCED: Instant = Instant.fromEpochMilliseconds(0)

@Entity(
    tableName = "Feeds",
    indices = [
        Index(value = ["url"], unique = true),
        Index(value = ["id", "url", "title"], unique = true)
    ]
)
data class Feed(
    @PrimaryKey(autoGenerate = true)
    val id: Long = ID_UNSET,
    val title: String = "",
    val description: String = "",
    val url: URL = sloppyLinkToStrictURL(""),
    val feedImage: URL = sloppyLinkToStrictURL(""),
    /**
     * When Whisper last fetched this feed successfully, or [NEVER_SYNCED].
     *
     * The default used to be `Clock.System.now()`, which is the moment the
     * *row* was built rather than the moment a sync succeeded - so a feed that
     * had never once been fetched was indistinguishable from one fetched the
     * instant it was added. Importing an OPML wrote the same millisecond to
     * every row in the file, and the feeds in it that could not be fetched at
     * all then sat looking perfectly healthy: the "Not updating" badge only
     * appears after three days without a sync, and their clock had been
     * started for them.
     *
     * One import produced six such feeds out of twenty on a test device, and
     * the only reason anybody noticed was six rows carrying an identical
     * timestamp to the millisecond in a diagnostics report. Starting at zero
     * makes the distinction the database was already supposed to be making.
     */
    @ColumnInfo(typeAffinity = ColumnInfo.INTEGER)
    val lastSync: Instant = NEVER_SYNCED,
    val alternateId: Boolean = false,
    val fullTextByDefault: Boolean = false,
    val tag: String = "",
    val currentlySyncing: Boolean = false,
    val isEnabled: Boolean = true,

    /**
     * When the reader removed this source, or 0 while they still have it.
     *
     * A removed source is normally deleted outright. It is kept, marked, and
     * hidden from every listing only when it still holds articles the reader
     * bookmarked or pinned - because the articles carry a foreign key onto
     * this row with `onDelete = CASCADE`, so deleting it is what destroyed
     * them. A bookmark is meant to last until it is taken back, and
     * unsubscribing from a site is not taking it back.
     *
     * The row is reaped as soon as the last saved article from it is
     * un-bookmarked, so this is not a graveyard that fills up. Re-adding the
     * same address resurrects it instead of creating a second one, which also
     * means the reader gets their saved articles back.
     */
    @ColumnInfo(defaultValue = "0")
    val removedAt: Long = 0L,

    /**
     * How many syncs in a row have failed for this feed.
     *
     * A failure used to be logged and forgotten: the syncing flag was cleared,
     * `lastSync` was left alone, and nothing anywhere said the feed had
     * stopped working. A reader could only find out by noticing that a source
     * had gone quiet - which is indistinguishable from a source that has
     * nothing to say.
     *
     * Reset to zero by any success, so one bad afternoon on somebody's server
     * does not accumulate into a claim that their feed is dead.
     */
    @ColumnInfo(defaultValue = "0")
    val consecutiveFailures: Int = 0,

    /** When the run of failures started, so "since Tuesday" can be said. */
    @ColumnInfo(defaultValue = "0")
    val failingSince: Long = 0L,

    /**
     * Whether this source's articles appear in All.
     *
     * Off, the source is still fetched and still shows under its categories,
     * when it is focused, and in search - everywhere a reader goes looking
     * for it by name or by category - just not in the stream of everything.
     * For a source added to read in its own corner, rather than one to hear
     * from all day. Asked for on 17 October 2026.
     */
    @ColumnInfo(defaultValue = "1")
    val showInAll: Boolean = true,
    /**
     * When the reader last told Whisper to forget what it learned about this
     * source alone (sheet 91). Engagement and dismissals from before it are
     * left out of the weighting, the fading and the Learned screen, as the
     * global reset does for every source. 0: never.
     */
    @ColumnInfo(defaultValue = "0")
    val learnedResetAt: Long = 0L,

    /**
     * How this source's articles open: "" follows Settings, otherwise
     * [com.saulhdev.feeder.data.content.FeedPreferences.OPEN_MODE_READER],
     * [com.saulhdev.feeder.data.content.FeedPreferences.OPEN_MODE_TAB] (a
     * browser tab inside Whisper) or
     * [com.saulhdev.feeder.data.content.FeedPreferences.OPEN_MODE_BROWSER].
     * For a paid newsletter that needs the browser where the reader is signed
     * in, with everything else in the reader (asked by a user, 19 November;
     * sheet 113).
     */
    @ColumnInfo(defaultValue = "")
    val openMode: String = "",

    /**
     * This source skips full-article fetching even while Settings turns it on
     * for every feed. Without it the source's switch sat greyed out once the
     * global one was on, so one heavy or paywalled site could not be left
     * out (Szept 463). Only set while it means something: switching a
     * source off with the global switch off clears [fullTextByDefault] and
     * leaves this false, so the two are never both true.
     */
    @ColumnInfo(defaultValue = "0")
    val fullTextOff: Boolean = false,
    /**
     * When the reader switched this source off; 0 while it is on (Szept 614).
     *
     * A switched-off source is not fetched, so the ordinary clean-up, which
     * runs per fetch, never reached it: the 4 December report had 597 articles
     * past the week, the oldest 16 days. Its articles are now purged a day
     * after it goes off - a day, so switching one off by mistake and back on
     * loses nothing. Saved and pinned articles stay, as everywhere.
     *
     * Set when switched off from a list, and otherwise stamped by the next
     * sync, which is also what clears it once the source is back on; see
     * purgeSwitchedOff.
     */
    @ColumnInfo(defaultValue = "0")
    val disabledAt: Long = 0L,
) {
    /** Whether syncing downloads this source's whole articles. */
    fun fetchesFullText(allFeeds: Boolean): Boolean = !fullTextOff && (allFeeds || fullTextByDefault)

    /**
     * This source with its full-text switch turned [on] or off, given whether
     * Settings fetches full text for every feed ([allFeeds]). Off only records
     * an opt-out when the global switch is on, where it changes something.
     */
    fun withFullText(on: Boolean, allFeeds: Boolean): Feed =
        copy(fullTextByDefault = on, fullTextOff = !on && allFeeds)

    /**
     * The feed's categories.
     *
     * `tag` is a comma-separated list, not a single value - the source editor
     * writes one and the tag list splits one. Several places treated it as a
     * single value anyway and quietly failed on any feed with more than one
     * category, so the split lives here now and everything reads it from one
     * place.
     */
    val tags: List<String>
        get() = tag.split(",").map(String::trim).filter(String::isNotEmpty)
}

/**
 * What the reader sets about a source.
 *
 * The rest of the row belongs to the sync: when it last fetched the feed, the
 * picture it found, its failures. Both used to write the whole row back as
 * they had read it, so a source switched off, renamed or moved to another
 * category while it was being fetched came back as it was (Szept 995).
 */
data class FeedEdit(
    val id: Long,
    val title: String,
    val description: String,
    val url: URL,
    val tag: String,
    val fullTextByDefault: Boolean,
    val fullTextOff: Boolean,
    val isEnabled: Boolean,
    val showInAll: Boolean,
    val openMode: String,
) {
    constructor(feed: Feed) : this(
        id = feed.id,
        title = feed.title,
        description = feed.description,
        url = feed.url,
        tag = feed.tag,
        fullTextByDefault = feed.fullTextByDefault,
        fullTextOff = feed.fullTextOff,
        isEnabled = feed.isEnabled,
        showInAll = feed.showInAll,
        openMode = feed.openMode,
    )
}
