/*
 * This file is part of Neo Feed
 * Copyright (c) 2025   Neo Feed Team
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

package com.saulhdev.feeder.viewmodels

import com.saulhdev.feeder.utils.FeedNameSearch
import com.saulhdev.feeder.data.LibraryFeed
import android.os.Parcelable
import android.util.Log
import androidx.compose.runtime.Immutable
import com.saulhdev.feeder.data.repository.SourcesRepository
import com.saulhdev.feeder.manager.models.FeedParser
import com.saulhdev.feeder.utils.candidateFeedUrls
import com.saulhdev.feeder.utils.extensions.NeoViewModel
import com.saulhdev.feeder.utils.normalizeFeedUrl
import com.saulhdev.feeder.utils.sloppyLinkToStrictURL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.parcelize.Parcelize
import java.net.URL

class SearchFeedViewModel(
    private val sourcesRepo: SourcesRepository,
) : NeoViewModel() {
    /** Replaced in tests, like [clock]. */
    internal var feedParser: FeedParser = FeedParser(SEARCH_CALL_TIMEOUT_S)
    internal var clock: () -> Long = { android.os.SystemClock.elapsedRealtime() }

    /**
     * Turns whatever the user typed into feeds they can subscribe to.
     *
     * Three stages, and the order is the point. Whatever was typed is tried
     * first, because most of the time it is already a feed. Then the site's own
     * `<link rel="alternate">` declarations, which are the site telling us the
     * answer. Only then the conventional paths - `/feed`, `/rss.xml` and the
     * rest - because that stage is guessing, and on a site that advertises its
     * feed properly a guess can land on something worse: a `/feed` that
     * redirects to the homepage, or a partial feed where the declared one is
     * complete.
     *
     * Probing stops as soon as a stage finds anything, so pasting a working
     * feed URL costs one request and `howtogeek.com` costs two. Only a site
     * with no feed declaration at all pays for the path probing, and even then
     * it stops at the first path that parses.
     *
     * Results are emitted as they are found rather than collected at the end,
     * so the first feed appears while the rest are still being checked.
     *
     * Somebody is watching a spinner, so it ends: each address gets
     * [SEARCH_CALL_TIMEOUT_S], and after [SEARCH_LIMIT_MS] no other is tried.
     * With a sync's three minutes for each of up to sixteen guesses, a site
     * that answered slowly spun for the better part of an hour (GitHub #40).
     */
    fun searchForFeeds(url: URL): Flow<SearchResult> = searchForFeeds(url, clock() + SEARCH_LIMIT_MS)

    private fun searchForFeeds(url: URL, stopAt: Long): Flow<SearchResult> = flow {
        val seen = mutableSetOf<String>()
        var unreachable = false
        // A feed the site refused to hand over (403): the address typed or
        // one the page declares. Not the guessed paths, which a site may
        // refuse for reasons of its own (sheet 117).
        var refused: URL? = null

        suspend fun tryUrl(candidate: URL, mayBeRefused: Boolean = true): SearchResult? {
            if (!seen.add(normalizeFeedUrl(candidate))) return null
            unreachable = false
            return try {
                // Without its icon, which is not shown here: a feed already
                // found waited for its site's home page to load (GitHub #40).
                feedParser.parseFeedUrl(candidate, findIcon = false)?.let { feed ->
                    SearchResult(
                        title = feed.title.orEmpty(),
                        url = feed.feed_url ?: candidate.toString(),
                        description = feed.description.orEmpty(),
                        isError = false,
                        alreadyAdded = sourcesRepo.findSourceByUrl(candidate) != null,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                unreachable = isNetworkFailure(t)
                if (mayBeRefused && refused == null && refusesApps(t)) refused = candidate
                null
            }
        }

        // 1. What was typed.
        val direct = tryUrl(url)
        if (direct != null) {
            emit(direct)
            return@flow
        }
        // The site itself did not answer: no connection, a dropped one, or an
        // address that does not exist. Every other stage asks the same site,
        // so they would only fail the same way and end in "No feed found",
        // which blames the site for the network.
        if (unreachable) {
            Log.d(TAG, "Site did not answer")
            emit(
                SearchResult(
                    title = FAILED_TO_PARSE_PLACEHOLDER,
                    url = url.toString(),
                    description = "",
                    isError = true,
                    failure = SearchFailure.Unreachable,
                )
            )
            return@flow
        }

        // 2. What the page declares.
        var found = false
        for ((link, _) in feedParser.getAlternateFeedLinksAtUrl(url)) {
            if (clock() >= stopAt) break
            tryUrl(sloppyLinkToStrictURL(link))?.let {
                found = true
                emit(it)
            }
        }
        if (found) return@flow

        // 3. Where feeds conventionally live.
        for (candidate in candidateFeedUrls(url)) {
            if (clock() >= stopAt) break
            tryUrl(candidate, mayBeRefused = false)?.let {
                found = true
                emit(it)
            }
            if (found) return@flow
            // It answered before and has stopped: the other guesses are the same site.
            if (unreachable) break
        }

        // Nothing anywhere. One failure for the address the user gave, rather
        // than one per candidate - a wall of errors for paths they never typed
        // says nothing useful.
        refused?.let {
            Log.d(TAG, "The site refused the feed")
            emit(
                SearchResult(
                    title = FAILED_TO_PARSE_PLACEHOLDER,
                    url = it.toString(),
                    description = "",
                    isError = true,
                    failure = SearchFailure.BlocksApps,
                )
            )
            return@flow
        }
        Log.d(TAG, "No feed found at or under the address given")
        emit(
            SearchResult(
                title = FAILED_TO_PARSE_PLACEHOLDER,
                url = url.toString(),
                description = "",
                isError = true,
            )
        )
    }.flowOn(Dispatchers.IO)

    /**
     * Feeds for a name rather than an address; see FeedNameSearch.
     *
     * The built-in library first, searched on the phone, then each address
     * the name most likely has, checked as a typed one is. Results arrive as
     * found. One failure at the end if nothing turned up, named for what was
     * typed rather than for the guesses the reader never saw.
     */
    fun searchByName(
        name: String,
        country: String,
        library: List<LibraryFeed>,
    ): Flow<SearchResult> = flow {
        val seen = mutableSetOf<String>()
        val stopAt = clock() + SEARCH_LIMIT_MS
        library.filter { FeedNameSearch.matches(name, it.title, it.url) }
            .take(LIBRARY_MATCHES)
            .forEach { feed ->
                val url = runCatching { sloppyLinkToStrictURL(feed.url) }.getOrNull() ?: return@forEach
                if (!seen.add(normalizeFeedUrl(url))) return@forEach
                emit(
                    SearchResult(
                        title = feed.title,
                        url = feed.url,
                        description = feed.category,
                        isError = false,
                        alreadyAdded = sourcesRepo.findSourceByUrl(url) != null,
                    )
                )
            }
        for (host in FeedNameSearch.candidateHosts(name, country)) {
            if (clock() >= stopAt) break
            val url = runCatching { URL("https://$host") }.getOrNull() ?: continue
            searchForFeeds(url, stopAt).collect { result ->
                if (result.isError) return@collect
                val found = runCatching { sloppyLinkToStrictURL(result.url) }.getOrNull() ?: return@collect
                if (seen.add(normalizeFeedUrl(found))) emit(result)
            }
        }
        if (seen.isEmpty()) {
            emit(SearchResult(FAILED_TO_PARSE_PLACEHOLDER, name.trim(), "", isError = true))
        }
    }.flowOn(Dispatchers.IO)

    companion object {
        /** Library entries shown for one name, at most. */
        const val LIBRARY_MATCHES = 10

        /** The longest one address may take while somebody waits for the answer. */
        const val SEARCH_CALL_TIMEOUT_S = 30L

        /** After this long no further address is tried. */
        const val SEARCH_LIMIT_MS = 60_000L
        const val FAILED_TO_PARSE_PLACEHOLDER = "failed_to_parse"
        private const val TAG = "SearchFeedViewModel"
    }
}

@Immutable
@Parcelize
data class SearchResult(
    val title: String,
    val url: String,
    val description: String,
    val isError: Boolean,
    val alreadyAdded: Boolean = false,
    val failure: SearchFailure = SearchFailure.NotFound,
) : Parcelable

/** Why a search came back empty, so the reader is told the right thing. */
enum class SearchFailure { NotFound, NotAnAddress, Unreachable, Offline, BlocksApps }

/**
 * Whether [t] is a site refusing to serve the feed to an app (403), which
 * browsers it lets in. Whisper says so and never poses as a browser to get
 * round it (owner, 19 November; sheet 117).
 */
internal fun refusesApps(t: Throwable): Boolean =
    generateSequence(t) { it.cause }.take(8).any {
        (it as? com.saulhdev.feeder.utils.HttpStatusException)?.code == 403
    }

/**
 * Whether [t] means no answer came back at all, rather than an answer that
 * was not a feed. Looks down the cause chain: the parser wraps what it
 * catches. An HTTP error status is an answer, so it is not one of these.
 */
internal fun isNetworkFailure(t: Throwable): Boolean =
    generateSequence(t) { it.cause }.take(8).any {
        it is java.net.UnknownHostException ||
            it is java.net.ConnectException ||
            it is java.net.NoRouteToHostException ||
            it is java.io.InterruptedIOException ||
            it is java.net.SocketException
    }
