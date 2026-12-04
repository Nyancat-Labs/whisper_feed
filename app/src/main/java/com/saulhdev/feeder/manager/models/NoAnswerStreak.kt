package com.saulhdev.feeder.manager.models

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** How many different sites in a row must not answer before a run stops. */
internal const val NO_ANSWER_SITES = 5

/**
 * Tells a full-text run apart from the network it is on (Szept 613).
 *
 * A page that fails with no answer at all - no HTTP status, just a timeout,
 * a refused or dropped connection - could be that site, or could be Whisper's
 * own connection. One site cannot tell which. Five different sites in a row
 * can: when none of them answers, the fault is here, not there. The 4
 * December report showed the cost of not knowing: a run that failed all 50
 * pages in under a second, and spent one of each article's three tries on it.
 *
 * So a failure with no answer is held, not written down. It is written
 * ([answered]) as soon as any page in the run gets an answer, fetched or
 * refused: the connection works, so that site really did not answer. When
 * [NO_ANSWER_SITES] different sites have failed that way in a row instead,
 * the held failures are dropped and the run stops; those pages, and all the
 * ones after, keep their tries for the next run.
 *
 * Several pages from one dead site do not add up to a stop: they are one site.
 */
internal class NoAnswerStreak(private val sites: Int = NO_ANSWER_SITES) {
    private val held = mutableListOf<() -> Unit>()
    private val hosts = mutableSetOf<String>()

    /** Held failures, so far: pages whose tries are not yet spent. */
    val holding: Int get() = held.size

    /**
     * A page failed with no answer. [record] writes the failed try down, and
     * runs only if the run later shows the connection works.
     *
     * @return true when the run should stop: the held pages were dropped
     *   and their number is in [dropped].
     */
    fun noAnswer(link: String, record: () -> Unit): Boolean {
        held += record
        hosts += hostOf(link)
        if (hosts.size < sites) return false
        dropped = held.size
        held.clear()
        hosts.clear()
        return true
    }

    /** Pages let off when the run stopped; 0 if it did not. */
    var dropped: Int = 0
        private set

    /**
     * A page got an answer, or the run ended without stopping: every held
     * failure was the site's own, so it is written down.
     *
     * @return how many were written.
     */
    fun answered(): Int {
        val n = held.size
        held.forEach { it() }
        held.clear()
        hosts.clear()
        return n
    }
}

private fun hostOf(link: String): String =
    link.toHttpUrlOrNull()?.host?.removePrefix("www.") ?: link
