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

import com.saulhdev.feeder.manager.sync.greader.AccountTally
import com.saulhdev.feeder.manager.sync.greader.ServerAnswered
import com.saulhdev.feeder.manager.sync.greader.accountSummary

/**
 * What one sync did: how many feeds were due, how many of those failed, and
 * the error that stopped the whole run, if one did.
 *
 * This was a Boolean, and false meant two unrelated things - the run broke,
 * or no feed was due because every one had been fetched minutes earlier. The
 * history then called a panel sync two minutes after a scheduled one
 * "failed", 0s, when it had simply had nothing to do.
 */
data class SyncResult(
    val due: Int,
    val failed: Int = 0,
    /** The kind of error that ended the run - a class name, never a message. */
    val error: String? = null,
    /**
     * False for an account sync, which says only whether it worked. Its line
     * then reads plain "ok" rather than a feed count made up to fill it.
     */
    val counted: Boolean = true,
    /** Due feeds whose server said nothing had changed (a 304, no body). */
    val unchanged: Int = 0,
    /**
     * Due feeds that sent the whole feed, identical to last time: downloaded,
     * but not read again. See FeedDigest.
     */
    val identical: Int = 0,
    /**
     * What Whisper received over the network while the run lasted, or null
     * where Android does not say. Everything the app received, not the feeds
     * alone - images loading on screen at the same moment count too - which
     * is why it is labelled as data, not as feed size.
     */
    val bytes: Long? = null,
    /**
     * Due feeds that could not be reached because Whisper had no network -
     * not failures of the feeds, and not counted against them.
     */
    val offline: Int = 0,
    /** Feeds left for a later sync because they rarely publish; see dueByPace. */
    val resting: Int = 0,
    /** Feeds skipped because a sync cut off just before had fetched them; see resumeFrom. */
    val resumed: Int = 0,
    /** Articles older than the sync range that this run deleted. */
    val agedOut: Int = 0,
    /** Feeds a background run left for the next one, out of time for them; see BACKGROUND_FEEDS_BUDGET_MS. */
    val deferred: Int = 0,
    /** What an account sync did with the server; see AccountTally. */
    val account: AccountTally? = null,
    /** The feeds that took longest, title to milliseconds; see slowestOf. */
    val slowest: List<Pair<String, Long>> = emptyList(),
    /**
     * The account's server failed, with this kind of error, but the feeds
     * were fetched here all the same (Szept 837). Not [error]: the reader got
     * their news, so the line reads "partial", not "failed" (Szept 916).
     */
    val serverDown: String? = null,
    /**
     * With [serverDown]: the server gave its articles before it failed, so
     * they are here, and not because the phone fetched them (Szept 1052).
     */
    val servedFirst: Boolean = false,
) {
    /** Whether the phone itself got any feed: not when none was due, or all it tried failed. */
    val fetchedHere: Boolean get() = !servedFirst && due > failed + offline

    /** Not broken. Nothing due is fine; some feeds failing is still a sync. */
    val ok: Boolean get() = error == null

    companion object {
        fun broken(error: Throwable): SyncResult = SyncResult(due = 0, error = errorKind(error))

        /** An account sync that worked; see [counted]. */
        val uncounted = SyncResult(due = 0, counted = false)
    }
}

/**
 * The name of what went wrong, safe for a report that is sent to the
 * developer: the class, with no message. A message can carry an address.
 * A refused download says why in words, and so does a timeout, a bad
 * address, a refused or insecure connection and a feed that won't parse,
 * since a release build shortens the app's class names to three letters.
 */
fun errorKind(error: Throwable): String {
    // The causes too: a feed that won't parse arrives wrapped in the
    // parser's own error, whose shortened name ("ah0") told nobody anything
    // (sheet 117).
    val chain = generateSequence(error) { it.cause }.take(8).toList()
    chain.firstNotNullOfOrNull { (it as? DownloadRefused)?.kind }?.let { return it }
    chain.firstNotNullOfOrNull { (it as? ServerAnswered)?.status }?.let { return "HTTP $it" }
    for (e in chain) {
        when (e) {
            is java.net.SocketTimeoutException -> return "timed out"
            is java.net.UnknownHostException -> return "address not found"
            is java.net.ConnectException -> return "connection refused"
            is javax.net.ssl.SSLException -> return "secure connection failed"
            is com.rometools.rome.io.FeedException,
            is org.xml.sax.SAXException,
            -> return "not a readable feed"
        }
    }
    // Java's own classes keep their names in a release build; the app's
    // and its libraries' do not, so those say only what kind of trouble.
    chain.firstOrNull { it.javaClass.name.startsWith("java.") }?.let {
        return it.javaClass.simpleName.ifBlank { "error" }
    }
    return if (chain.any { it is java.io.IOException }) "network error" else "error"
}

/** The server no longer takes the account's sign-in: [SyncResult.serverDown], or [SyncResult.error] with nothing fetched. */
const val SIGNED_OUT = "signed out"

/**
 * The history's outcome for a finished run.
 *
 * "ok" and "failed" still lead, so the lines read as they did; what follows
 * in brackets is what the Boolean could not say. [notes] are the worker's own
 * ("queued", "foreground"), kept at the end.
 */
fun syncOutcome(result: SyncResult, notes: List<String> = emptyList()): String {
    val serverDown = result.serverDown?.takeIf { result.error == null }?.let {
        when {
            it == SIGNED_OUT -> "signed out by the server"
            it.startsWith("HTTP ") -> "server answered $it"
            else -> "server not reached: $it"
        } + when {
            result.servedFirst -> ", after its articles came"
            result.fetchedHere -> ", feeds fetched here"
            else -> ""
        }
    }
    val (head, counts) = when {
        result.error != null -> "failed: ${result.error}" to emptyList()
        !result.counted -> "ok" to emptyList()
        result.due == 0 -> "nothing due" to emptyList()
        else -> "ok" to listOfNotNull(
            if (result.due == 1) "1 feed" else "${result.due} feeds",
            if (result.unchanged > 0) "${result.unchanged} unchanged" else null,
            if (result.identical > 0) "${result.identical} identical" else null,
            if (result.failed > 0) "${result.failed} failed" else null,
            if (result.offline > 0) "${result.offline} without network" else null,
        )
    }
    val data = result.bytes?.let(::formatBytes)
    val resting = if (result.resting > 0 && result.error == null) "${result.resting} not due yet" else null
    val resumed = if (result.resumed > 0 && result.error == null) "${result.resumed} done before the cut-off" else null
    val agedOut = if (result.agedOut > 0 && result.error == null) "${result.agedOut} articles aged out" else null
    val deferred = if (result.deferred > 0 && result.error == null) "${result.deferred} left for the next sync" else null
    val slow = result.slowest.takeIf { it.isNotEmpty() && result.error == null }
        ?.joinToString(", ", prefix = "slowest ") { (title, ms) -> "${title.take(SLOW_TITLE)} ${seconds(ms)}" }
    val details = listOfNotNull(serverDown) + counts
    val all = details + listOfNotNull(resting, resumed, deferred, agedOut, data, slow) + notes
    // "partial" rather than "ok" where the server failed (Szept 916).
    val lead = if (serverDown != null) "partial" else head
    val line = if (all.isEmpty()) lead else "$lead (${all.joinToString(", ")})"
    return result.account?.takeIf { result.error == null }?.let { "$line; ${accountSummary(it)}" } ?: line
}

/** How much of a feed's title the slowest list shows. */
private const val SLOW_TITLE = 24

/** How many of the slowest feeds the history names. */
private const val SLOWEST_SHOWN = 3

/** Below this a feed was not slow, whatever else was slower. */
private const val SLOW_FROM_MS = 3_000L

/**
 * The few feeds a sync waited longest for, slowest first, and only those
 * that took [SLOW_FROM_MS] or more: a sync that took thirty seconds has no
 * culprit worth naming.
 */
fun slowestOf(times: Collection<Pair<String, Long>>): List<Pair<String, Long>> =
    times.filter { it.second >= SLOW_FROM_MS }.sortedByDescending { it.second }.take(SLOWEST_SHOWN)

/** Whole seconds, or tenths below ten: "0.4s", "7.2s", "45s". */
fun seconds(ms: Long): String =
    if (ms < 10_000) String.format(java.util.Locale.US, "%.1fs", ms / 1000.0) else "${ms / 1000}s"

/**
 * A byte count the way Android's own data screen writes it: thousands, not
 * 1024s, so a figure here can be set beside the one in Settings.
 */
fun formatBytes(bytes: Long): String = when {
    bytes < 1_000 -> "<1 KB"
    bytes < 1_000_000 -> "${bytes / 1_000} KB"
    else -> String.format(java.util.Locale.US, "%.1f MB", bytes / 1_000_000.0)
}

/** The history's outcome for a full-article prefetch run. */
fun fullTextOutcome(
    fetched: Int,
    failed: Int,
    bytes: Long?,
    unreached: Int = 0,
    held: Int = 0,
    noAnswer: Int = 0,
): String =
    // Not "ok" when nothing came and something went wrong (Szept 613): the
    // 4 December report read "ok (0 fetched, 50 failed)".
    (if (fetched == 0 && (failed > 0 || noAnswer > 0)) "failed (" else "ok (") + listOfNotNull(
        "$fetched fetched",
        if (failed > 0) "$failed failed" else null,
        if (unreached > 0) "$unreached left for later, no network" else null,
        if (noAnswer > 0) "$noAnswer left for later, no site answering" else null,
        // Not "for the next runs" (Szept 777): that read as a backlog that
        // would all be fetched. Only the last two days' unread are tried
        // again; the older ones age out and come when opened.
        if (held > 0) "$held more waiting (older than 2 days are fetched when opened)" else null,
        bytes?.let(::formatBytes),
    ).joinToString(", ") + ")"
