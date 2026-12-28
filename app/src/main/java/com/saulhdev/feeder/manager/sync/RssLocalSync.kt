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

package com.saulhdev.feeder.manager.sync

import com.saulhdev.feeder.utils.slowestOf
import com.saulhdev.feeder.utils.resumeFrom
import com.saulhdev.feeder.utils.syncIntervalMs
import com.saulhdev.feeder.utils.SyncLog
import com.saulhdev.feeder.utils.usableImageUrl
import com.saulhdev.feeder.utils.SyncResult
import android.content.Context
import android.util.Log
import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.data.db.ID_ALL
import com.saulhdev.feeder.data.db.ID_UNSET
import com.saulhdev.feeder.data.db.models.Article
import com.saulhdev.feeder.data.db.models.Feed
import com.saulhdev.feeder.data.entity.JsonFeed
import com.saulhdev.feeder.data.entity.guid
import com.saulhdev.feeder.manager.sync.greader.serverGuid
import com.saulhdev.feeder.manager.sync.greader.notHereYet
import com.saulhdev.feeder.manager.sync.greader.serverIdsByLink
import com.saulhdev.feeder.manager.sync.greader.SERVER_FULL_TEXT_MIN_CHARS
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.data.repository.SourcesRepository
import com.saulhdev.feeder.viewmodels.STATS_WINDOW_DAYS
import com.saulhdev.feeder.manager.bookmarks.onlyPublicHttps
import com.saulhdev.feeder.manager.models.FeedParser
import com.saulhdev.feeder.manager.models.feedCallLimits
import com.saulhdev.feeder.manager.models.getResponse
import com.saulhdev.feeder.manager.models.scheduleFullTextParse
import com.saulhdev.feeder.utils.HttpIdentity.asFeedReader
import com.saulhdev.feeder.utils.deleteArticleFiles
import com.saulhdev.feeder.utils.ByteCounter
import com.saulhdev.feeder.utils.dueByPace
import com.saulhdev.feeder.utils.FeedFetch
import com.saulhdev.feeder.utils.BlockedWords
import com.saulhdev.feeder.utils.FeedHistory
import com.saulhdev.feeder.utils.newDetail
import com.saulhdev.feeder.utils.FetchKind
import com.saulhdev.feeder.utils.countsAgainstSource
import com.saulhdev.feeder.utils.errorKind
import com.saulhdev.feeder.utils.FEED_MAX_BYTES
import com.saulhdev.feeder.utils.bytesAtMost
import com.saulhdev.feeder.utils.refuseMedia
import com.saulhdev.feeder.utils.whisperHasNetwork
import com.saulhdev.feeder.utils.writeBlob
import com.saulhdev.feeder.utils.writeBlobFull
import com.saulhdev.feeder.utils.blobFile
import com.saulhdev.feeder.utils.getSyncDays
import com.saulhdev.feeder.utils.sloppyLinkToStrictURL
import com.saulhdev.feeder.utils.sloppyLinkToStrictURLNoThrows
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.DateTimePeriod
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.coroutines.flow.first
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import com.saulhdev.feeder.utils.FeedDigest
import com.saulhdev.feeder.utils.IconLookup
import com.saulhdev.feeder.utils.feedDigest
import com.saulhdev.feeder.utils.parseSettingsKey
import org.koin.java.KoinJavaComponent.inject
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import kotlin.system.measureTimeMillis
import kotlin.time.Clock
import kotlin.time.Instant

val syncMutex = Mutex()

/**
 * How many syncs are running in this process, the account's matching and
 * sending included, which [syncMutex] does not cover. See FullTextWorker.
 */
val syncsRunning = AtomicInteger(0)
val prefs: FeedPreferences by inject(FeedPreferences::class.java)
val singleThreadedSync = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
const val TAG = "RssLocalSync"

/**
 * One client for every feed. A fresh OkHttpClient was being built per feed, so a
 * sync of an imported OPML created dozens of connection pools and thread pools
 * that could share nothing - no connection reuse, no keep-alive across feeds.
 */
/**
 * How many feeds are fetched and parsed at the same time.
 *
 * Not a throughput knob: it is what keeps the heap survivable. Each feed being
 * parsed holds its whole payload, its Article objects and their content bodies
 * live at once, so the peak is this number multiplied by the largest feed
 * rather than by the whole subscription list.
 */
private const val MAX_CONCURRENT_FEEDS = 4

/**
 * The feed client, with a disk cache.
 *
 * Every request already asked for revalidation - see getResponse - but the
 * client had no cache, so there was nothing to revalidate and every sync
 * downloaded every feed in full: ten megabytes an hour for a hundred and
 * twenty feeds that had mostly not changed. With a cache, OkHttp sends the
 * feed's ETag or Last-Modified back and a server with nothing new answers
 * 304 with no body. Feeds whose servers send neither still download in full;
 * nothing on this side can help those.
 *
 * Made on first use rather than at load, because the cache lives in the
 * app's cache directory and that needs a Context.
 */
private const val FEED_CACHE_BYTES = 20L * 1024 * 1024

@Volatile
private var feedClient: OkHttpClient? = null
private val feedClientLock = Any()

private fun syncHttpClient(context: Context): OkHttpClient =
    feedClient ?: synchronized(feedClientLock) {
        feedClient ?: OkHttpClient.Builder()
            .asFeedReader()
            .onlyPublicHttps()
            .feedCallLimits()
            .cache(Cache(File(context.cacheDir, "feeds"), FEED_CACHE_BYTES))
            .eventListenerFactory(ByteCounter.factory)
            .build()
            .also { feedClient = it }
    }

/**
 * Whether a response is the copy already processed: a 304 from the server,
 * or the cache answering without asking (within getResponse's one-minute
 * window). Both mean the bytes are the ones the last sync parsed.
 */
internal fun servedUnchanged(networkCode: Int?, hadCachedCopy: Boolean): Boolean =
    hadCachedCopy && (networkCode == null || networkCode == 304)

suspend fun syncFeeds(
    context: Context,
    feedId: Long = ID_UNSET,
    feedTag: String = "",
    forceNetwork: Boolean = false,
    minFeedAgeMinutes: Int = 5,
    /** No feed is started after this moment; see the internal syncFeeds. */
    feedDeadlineMs: Long? = null,
    /** See the internal syncFeeds. */
    skipFeeds: Set<Long> = emptySet(),
    /** See the internal syncFeeds. */
    lateFeeds: Set<Long> = emptySet(),
): SyncResult {
    // When this was asked for, before any wait for the lock. A forced sync
    // that had to queue behind another only needs what that one did not
    // fetch after this moment; see freshSince below.
    val requestedAt = Clock.System.now().toEpochMilliseconds()
    return syncMutex.withLock {
        val waited = Clock.System.now().toEpochMilliseconds() - requestedAt > QUEUED_AFTER_MS
        withContext(singleThreadedSync) {
            syncFeeds(
                context = context,
                feedId = feedId,
                feedTag = feedTag,
                maxFeedItemCount = prefs.itemsPerFeed.getValue().toInt(),
                forceNetwork = forceNetwork,
                minFeedAgeMinutes = minFeedAgeMinutes,
                freshSince = if (forceNetwork && waited) requestedAt else null,
                feedDeadlineMs = feedDeadlineMs,
                skipFeeds = skipFeeds,
                lateFeeds = lateFeeds,
            )
        }
    }
}

/**
 * How long past the feeds' deadline a feed already under way may go on
 * before it is cut off; see [feedTimeLeft].
 */
const val FEED_OVERRUN_MS = 60_000L

/**
 * How long a feed started at [nowMs] may take: until a minute after the
 * deadline, or as long as it needs when there is none.
 */
fun feedTimeLeft(feedDeadlineMs: Long?, nowMs: Long): Long =
    feedDeadlineMs?.let { (it + FEED_OVERRUN_MS - nowMs).coerceAtLeast(1L) } ?: Long.MAX_VALUE

/** Longer than this for the lock means another sync was running. */
private const val QUEUED_AFTER_MS = 1_000L

internal suspend fun syncFeeds(
    context: Context,
    feedId: Long = ID_UNSET,
    feedTag: String = "",
    maxFeedItemCount: Int = 100,
    forceNetwork: Boolean = false,
    minFeedAgeMinutes: Int = 5,
    /**
     * For a forced sync that queued behind another: a feed fetched after this
     * moment already counts as fetched for it.
     *
     * A pull to refresh means "everything, now", and it forces a fetch of
     * every feed however recent. Behind a sync that was already running, that
     * meant downloading everything twice in a row - the reader asked at
     * 16:15, the running sync fetched every feed by 16:18, and the pull then
     * fetched them all again. Anything fetched after the pull was asked for
     * is exactly as fresh as the pull wanted.
     */
    freshSince: Long? = null,
    /**
     * For a run in the background: no feed is started after this moment, and
     * the ones not reached are first next time.
     *
     * In the background Android gives Whisper the slow end of the phone, and
     * a night's runs on the charger took 129-235 s over the feeds alone; with
     * the account's matching after them one ran into the eight-minute stop.
     * Feeds started by then have until [FEED_OVERRUN_MS] after it; the rest
     * wait, oldest first, so the account half always has its time.
     */
    feedDeadlineMs: Long? = null,
    /** Feeds the sync server has just served (Szept 837): not fetched here as well. */
    skipFeeds: Set<Long> = emptySet(),
    /**
     * Feeds the server has had nothing from for too long (Szept 1051): asked
     * now, however slow their pace, as when to ask them is already decided.
     */
    lateFeeds: Set<Long> = emptySet(),
): SyncResult {
    var result = SyncResult(due = 0)
    // Feeds not started because the deadline came first.
    val deferredFeeds = AtomicInteger(0)
    // Feeds that threw, counted for the history: a sync that reached 118 of
    // 120 feeds and one that reached none were both just "ok".
    val failedFeeds = AtomicInteger(0)
    // And the ones the server said had not changed, which cost a few hundred
    // bytes instead of the whole feed. See syncHttpClient.
    val unchangedFeeds = AtomicInteger(0)
    val identicalFeeds = AtomicInteger(0)
    // And those Whisper had no network to reach; see countsAgainstSource.
    val offlineFeeds = AtomicInteger(0)
    // And those left for a later sync because they rarely publish.
    var restingFeeds = 0
    // And those a sync cut off just before had already fetched.
    var resumedFeeds = 0
    // Articles past the sync range that the feeds' clean-ups deleted.
    val agedOutArticles = AtomicInteger(0)
    // How long each feed took, title to milliseconds, for the history's
    // slowest few: a sync that takes minutes names what it waited for.
    val feedTimes = java.util.concurrent.ConcurrentLinkedQueue<Pair<String, Long>>()
    val feedsRepo: SourcesRepository by inject(SourcesRepository::class.java)
    val articlesRepo: ArticleRepository by inject(ArticleRepository::class.java)
    val downloadTime = Clock.System.now()
    var needFullTextSync = false
    // Read once: the answer cannot change halfway through a sync, and reading
    // it per feed would hit the DataStore once for every source.
    val fullTextForAll = prefs.fullTextForAllFeeds.getValue()

    // The reading tally, trimmed to what the statistics screen can still show.
    // A generous margin past the window, because the charts are the only
    // reader and a few extra rows cost nothing next to the alternative of
    // discarding a day somebody could still be looking at.
    articlesRepo.pruneTally(
        java.time.LocalDate.now()
            .minusDays(STATS_WINDOW_DAYS.toLong() + 7)
            .toString()
    )
    // Sources switched off for a day lose their articles; they are never
    // fetched, so their own clean-up never runs. See Feed.disabledAt.
    agedOutArticles.addAndGet(purgeSwitchedOff(feedsRepo, articlesRepo, context.filesDir))
    val time = measureTimeMillis {
        try {
            supervisorScope {
                val sRepository: SourcesRepository by inject(SourcesRepository::class.java)
                val staleTime: Long = when {
                    freshSince != null -> freshSince
                    forceNetwork -> Clock.System.now().toEpochMilliseconds()
                    else -> Clock.System.now().minus(minFeedAgeMinutes.toLong(), DateTimeUnit.MINUTE)
                        .toEpochMilliseconds()
                }

                val coroutineContext =
                    Dispatchers.Default + CoroutineExceptionHandler { _, throwable ->
                        Log.e(TAG, "Error during sync", throwable)
                    }

                val candidates = feedsToSync(
                    repository = sRepository,
                    feedId = feedId,
                    tag = feedTag,
                    staleTime = staleTime,
                    // Selection only: a queued forced sync picks by staleness
                    // like any other. The fetch itself is still forced.
                    forceNetwork = forceNetwork && freshSince == null
                ).filter { it.id !in skipFeeds }

                // The feeds the server just served got their new articles
                // before this sync, and aren't in the fetch below, so they
                // ask for full text here (Szept 910). Without this a sync
                // whose feeds all came from the server, the 837 default,
                // never ran full text in the background.
                if (skipFeeds.isNotEmpty() &&
                    servedNeedFullText(sRepository.getAllSources(), skipFeeds, fullTextForAll)
                ) {
                    needFullTextSync = true
                }

                // Slow feeds rest between checks; see recheckAfterMs. Only
                // for the whole-list syncs nobody asked for at that moment:
                // a pull means everything, and a sync of one source is a
                // source that was just added or changed.
                val paced = !forceNetwork && feedId <= 0 && feedTag.isEmpty()
                val pace: Map<Long, Float> = if (paced) articlesRepo.sourcePace().first() else emptyMap()
                val nowMs = Clock.System.now().toEpochMilliseconds()
                val byPace = if (paced) {
                    candidates.filter { it.id in lateFeeds || dueByPace(nowMs, it.lastSync.toEpochMilliseconds(), pace[it.id]) }
                } else {
                    candidates
                }
                restingFeeds = candidates.size - byPace.size

                // Picking up after syncs Android cut off: what they fetched
                // is not fetched again. See resumeFrom.
                val resume = if (paced) {
                    resumeFrom(SyncLog.entries(context), nowMs, syncIntervalMs(prefs.syncFrequency.getValue()))
                } else {
                    null
                }
                val feedsToFetch = (if (resume != null) {
                    byPace.filter { it.id in lateFeeds || it.lastSync.toEpochMilliseconds() < resume }
                } else {
                    byPace
                }).let { feeds ->
                    // Longest waiting first when a deadline may leave some
                    // out, so the ones it leaves are the freshest.
                    if (feedDeadlineMs != null) feeds.sortedBy { it.lastSync } else feeds
                }
                resumedFeeds = byPace.size - feedsToFetch.size

                Log.d(TAG, "Feeds to sync: ${feedsToFetch.size}, resting: $restingFeeds")

                // Every feed at once was the arrangement, and it does not
                // survive a real subscription list. Forty-five feeds launched
                // together each parse their payload and build their articles
                // at the same moment, so every one of those strings is live
                // simultaneously: a device log showed the heap pinned at
                // 244MB of 256MB with five hundred blocking collections, the
                // main thread stalled for over a second at a time, and a feed
                // that could not draw because nothing could get a frame in.
                val gate = Semaphore(MAX_CONCURRENT_FEEDS)
                val jobs = feedsToFetch.map { feed ->
                    needFullTextSync = needFullTextSync ||
                            feed.fetchesFullText(fullTextForAll)
                    launch(coroutineContext) {
                        gate.withPermit {
                            val fetchStarted = System.currentTimeMillis()
                            if (feedDeadlineMs != null && fetchStarted >= feedDeadlineMs) {
                                deferredFeeds.incrementAndGet()
                                return@withPermit
                            }
                            try {
                                // Mark as syncing START
                                feedsRepo.setCurrentlySyncingOn(feedId = feed.id, syncing = true)

                                val counter = ByteCounter()
                                // Held to the deadline too once started: a
                                // feed begun just before it could take its
                                // whole three minutes and run the feeds past
                                // the account's half (Szept 807). Cut off, it
                                // is left for next time, like one not started.
                                val fetched = withTimeoutOrNull(feedTimeLeft(feedDeadlineMs, System.currentTimeMillis())) {
                                    syncFeed(
                                        context = context,
                                        feedsRepo = feedsRepo,
                                        articleRepo = articlesRepo,
                                        feedSql = feed,
                                        filesDir = context.filesDir,
                                        maxFeedItemCount = maxFeedItemCount,
                                        forceNetwork = forceNetwork,
                                        downloadTime = downloadTime,
                                        counter = counter,
                                        agedOut = agedOutArticles,
                                    )
                                }
                                if (fetched == null) {
                                    feedsRepo.setCurrentlySyncingOn(feedId = feed.id, syncing = false)
                                    deferredFeeds.incrementAndGet()
                                    feedTimes.add(feed.title to System.currentTimeMillis() - fetchStarted)
                                    return@withPermit
                                }
                                val at = Clock.System.now().toEpochMilliseconds()
                                // Nothing in it, now or when it was last read:
                                // a site that says "unchanged" about an empty
                                // feed took it off Feeds that stopped working
                                // (Quartz, Szept 1117).
                                val empty = if (fetched is FeedFetchResult.Parsed) fetched.itemsInFeed == 0
                                else FeedHistory.wasEmptyWhenRead(FeedHistory.read(context, feed.id))
                                if (fetched == FeedFetchResult.Unchanged) unchangedFeeds.incrementAndGet()
                                if (fetched == FeedFetchResult.Identical) identicalFeeds.incrementAndGet()
                                FeedHistory.record(
                                    context,
                                    feed.id,
                                    if (empty) FeedFetch(at, FetchKind.Failed, FeedHistory.EMPTY, counter.bytes) else when (fetched) {
                                        FeedFetchResult.Unchanged -> FeedFetch(at, FetchKind.Unchanged, bytes = counter.bytes)
                                        FeedFetchResult.Identical -> FeedFetch(at, FetchKind.Same, bytes = counter.bytes)
                                        // An empty feed is recorded as what it is, so the
                                        // report and Feeds that stopped working can say so
                                        // rather than "new 0" (Quartz, 20 November).
                                        is FeedFetchResult.Parsed ->
                                            FeedFetch(at, FetchKind.New, newDetail(fetched.newArticles, fetched.blocked, fetched.tooOld), counter.bytes)
                                    },
                                )

                                // Successful sync, update lastSync
                                feedsRepo.setCurrentlySyncingOn(
                                    feedId = feed.id,
                                    syncing = false,
                                    lastSync = Clock.System.now(),
                                )
                                // And forget any run of failures: whatever was
                                // wrong is not wrong now. Unless the feed came
                                // back with nothing in it at all: that answers,
                                // but a feed that has moved or been emptied
                                // looks exactly like this, and seven of the
                                // owner's did so for days without being listed
                                // anywhere (sheet 111). Counted as a failure, so
                                // it reaches Feeds that stopped working.
                                if (empty) {
                                    feedsRepo.recordFailure(feed.id)
                                } else {
                                    feedsRepo.clearFailures(feed.id)
                                }
                                feedTimes.add(feed.title to System.currentTimeMillis() - fetchStarted)
                            } catch (e: CancellationException) {
                                // Not a failure, and this catch used to treat
                                // it as one. `Throwable` includes
                                // CancellationException, so closing the
                                // launcher panel mid-sync recorded a failure
                                // against every feed still in flight - three
                                // of those and a publisher appears under
                                // "Feeds that stopped working" for the crime
                                // of the reader having swiped away. A device
                                // log showed five sources newly failing with
                                // "Job was cancelled" as the only reason.
                                //
                                // The clock is not stamped either: nothing was
                                // fetched, so the feed is exactly as stale as
                                // it was, and saying otherwise would hide a
                                // sync that never happened.
                                //
                                // NonCancellable because this coroutine is
                                // already cancelled and a suspending write
                                // would be cancelled with it, leaving the feed
                                // marked as syncing for ever - a spinner that
                                // never stops.
                                withContext(NonCancellable) {
                                    feedsRepo.setCurrentlySyncingOn(
                                        feedId = feed.id,
                                        syncing = false,
                                    )
                                }
                                // Rethrown, because swallowing it breaks the
                                // structured concurrency that cancelled us.
                                throw e
                            } catch (e: Throwable) {
                                // The title, never the address: some feed addresses carry a
                                // private token, and this line ends up in a shared report.
                                Log.e(TAG, "Failed to sync ${feed.title}", e)
                                // Error, clear syncing flag but don't update lastSync
                                feedsRepo.setCurrentlySyncingOn(feedId = feed.id, syncing = false)
                                val code = (e as? ResponseFailure)?.code
                                val at = Clock.System.now().toEpochMilliseconds()
                                // Counted rather than only logged. Without this
                                // a feed that has stopped working is
                                // indistinguishable from one with nothing to
                                // say, and the reader finds out by noticing a
                                // silence months later.
                                //
                                // But only when the feed can be blamed: with no
                                // network every feed fails together, and a
                                // phone that lost signal for an hour used to
                                // put a failure against each of them.
                                if (countsAgainstSource(code, whisperHasNetwork(context))) {
                                    feedsRepo.recordFailure(feed.id)
                                    failedFeeds.incrementAndGet()
                                    FeedHistory.record(
                                        context, feed.id,
                                        FeedFetch(at, FetchKind.Failed, code?.toString() ?: errorKind(e)),
                                    )
                                } else {
                                    offlineFeeds.incrementAndGet()
                                    FeedHistory.record(context, feed.id, FeedFetch(at, FetchKind.NoNetwork))
                                }
                                feedTimes.add(feed.title to System.currentTimeMillis() - fetchStarted)
                            }
                        }
                    }
                }

                jobs.joinAll()
                result = SyncResult(
                    due = feedsToFetch.size - deferredFeeds.get(),
                    deferred = deferredFeeds.get(),
                    failed = failedFeeds.get(),
                    unchanged = unchangedFeeds.get(),
                    identical = identicalFeeds.get(),
                    offline = offlineFeeds.get(),
                    resting = restingFeeds,
                    resumed = resumedFeeds,
                    agedOut = agedOutArticles.get(),
                    slowest = slowestOf(feedTimes),
                )

            }
        } catch (e: CancellationException) {
            // Leaving the feed is not an error to report; see the per-feed
            // catch above.
            throw e
        } catch (e: Throwable) {
            Log.e(TAG, "Outer error", e)
            result = SyncResult.broken(e)
        } finally {
            if (needFullTextSync) {
                scheduleFullTextParse()
            }
        }
    }
    Log.d(TAG, "Completed in $time ms")
    return result
}

/**
 * Whether any feed the sync server served ([served]) fetches full text, so the
 * articles it brought are downloaded in advance like fetched ones (Szept 910).
 */
internal fun servedNeedFullText(feeds: List<Feed>, served: Set<Long>, fullTextForAll: Boolean): Boolean =
    served.isNotEmpty() && feeds.any { it.id in served && it.fetchesFullText(fullTextForAll) }

private suspend fun syncFeed(
    context: Context,
    feedsRepo: SourcesRepository,
    articleRepo: ArticleRepository,
    feedSql: Feed,
    filesDir: File,
    maxFeedItemCount: Int,
    forceNetwork: Boolean = false,
    downloadTime: Instant,
    counter: ByteCounter? = null,
    /** Adds the articles this feed's clean-up deleted; see SyncResult.agedOut. */
    agedOut: AtomicInteger? = null,
): FeedFetchResult {
    Log.d(TAG, "Fetching ${feedSql.title}")
    val settings = parseSettingsKey(maxFeedItemCount, getSyncDays(prefs), prefs.blockedWords.getValue())

    val response: Response =
        syncHttpClient(context).getResponse(url = feedSql.url, forceNetwork = forceNetwork, byteCounter = counter)

    // Everything that reads the response happens inside one `use`, so it is
    // closed whichever way this leaves - including a sync cancelled while
    // the database is being asked below, which is how a response came to be
    // reported as never closed.
    val download = response.use {
        // Nothing new: the parse, the article writes and the icon lookup all
        // redo what the last sync did, and the parse is the part that fills
        // the heap. Only when the source has articles, though - a source
        // whose articles were cleared, or one removed and added back at the
        // same address, would otherwise stay empty until the publisher next
        // posted. And only when all of it was stored, as the settings now
        // are; see FeedDigest.
        if (response.isSuccessful &&
            servedUnchanged(response.networkResponse?.code, response.cacheResponse != null) &&
            articleRepo.countInFeed(feedSql.id) > 0 && FeedDigest.isStored(context, feedSql.id, settings)
        ) {
            null
        } else {
            if (!response.isSuccessful) {
                throw ResponseFailure(response.code, "${response.code} when fetching ${feedSql.title}")
            }
            // Read whole, then fingerprinted: a feed that sends everything
            // every time is most often sending exactly what it sent last
            // time. See FeedDigest. Whole up to a limit, though, and not at
            // all when it is a picture, a sound or a film: a feed address
            // that had become a podcast episode was read to the end, on
            // mobile data too, and then failed to parse.
            val body = response.body
            body.refuseMedia("a feed")
            Triple(body.bytesAtMost(FEED_MAX_BYTES), body.contentType(), response.request.url.toUrl())
        }
    }
    if (download == null) {
        Log.d(TAG, "Unchanged: ${feedSql.title}")
        agedOut?.addAndGet(cleanUpFeed(articleRepo, feedSql, filesDir))
        return FeedFetchResult.Unchanged
    }
    val (body, contentType, finalUrl) = download
    val digest = feedDigest(body, settings)
    // The same condition as the unchanged case above, for the same reason.
    if (digest == FeedDigest.read(context, feedSql.id) && articleRepo.countInFeed(feedSql.id) > 0) {
        Log.d(TAG, "Identical: ${feedSql.title}")
        agedOut?.addAndGet(cleanUpFeed(articleRepo, feedSql, filesDir))
        return FeedFetchResult.Identical
    }
    // Written again below, once its articles are stored.
    FeedDigest.forget(context, listOf(feedSql.id))

    val feedParser = FeedParser()
    val feed: JsonFeed = feedParser.parseFeedResponse(
        url = finalUrl,
        responseBody = body.toResponseBody(contentType),
        // The icon is settled below, from what is stored; see there.
        findIcon = false,
    ).let {
        when {
            it.icon?.startsWith("data") == true -> it.copy(icon = null)
            else                                -> it
        }
    }

    val items = feed.items
    Log.d(TAG, "Parsed ${items?.size ?: 0} items for ${feedSql.title}")
    val days = getSyncDays(prefs)
    val minKeptPubDate = Clock.System.now().minus(
        period = DateTimePeriod(days = days),
        timeZone = TimeZone.currentSystemDefault()
    ).toEpochMilliseconds()
    // Trimmed *before* anything is built. maxFeedItemCount was passed in and
    // then used only for the cleanup afterwards, so a feed offering 135
    // entries had 135 Article objects and 135 content bodies materialised and
    // written, and the setting that was supposed to cap it at 25 capped
    // nothing. Feeds are newest-first by convention, so the newest are taken
    // and then reversed, since insertion goes oldest first.
    val built =
        items?.take(maxFeedItemCount)
            ?.reversed()
            ?.map { item ->
                val itemGuid = item.guid()
                val article = (articleRepo.getArticleByGuid(
                    guid = itemGuid,
                    feedId = feedSql.id
                    // Read from the sync server while this feed couldn't be
                    // fetched here: taken over, not stored twice (Szept 716).
                ) ?: item.url?.let { articleRepo.getArticleByGuid(serverGuid(it), feedSql.id) }
                ?: Article(firstSyncedTime = downloadTime))
                    .updateFromParsedEntry(item, itemGuid, feed, feedSql.id)
                article to (item.content_html ?: item.content_text ?: "")
            } ?: emptyList()
    // Kept in two steps so the history can say what each one dropped. CBS
    // Sports showed "new 0" sync after sync with 36 items in the feed, and
    // nothing on the phone said that a blocked word ("sport", which every
    // cbssports.com link holds) had taken all of them (Szept 743).
    val recent = built.filter { (article, _) ->
        article.pubDate !in 1..<minKeptPubDate
    }
    val articles = recent.filterBlockedWords()

    Log.d(
        TAG,
        "Prepared ${articles.size} of ${items?.size ?: 0} for ${feedSql.title} (cap $maxFeedItemCount)"
    )

    // The source's mark, for the line under each headline. Three places to
    // look, cheapest first: the feed's own <icon>, then whatever is already
    // stored, then - only when both are empty - the site itself. That last
    // step is a network round trip, so it runs once per source rather than on
    // every sync: a feed that declares no icon and whose site offers none
    // keeps looking, but a feed that has one never asks again.
    //
    // "Already stored" is asked of usableImageUrl rather than isNotBlank. A
    // source with no icon stores `https:` - the default URL's fallback,
    // see FeedItem.feedIconUrl - which is not blank, so this step read it as
    // an icon already found and the site was never asked. Sources that
    // declare no icon in their feed therefore kept a monogram for good.
    val storedIcon = usableImageUrl(feedSql.feedImage.toString())
    val declaredIcon = feed.icon?.takeIf { it.isNotBlank() }
    val resolvedIcon = when {
        declaredIcon != null -> declaredIcon
        storedIcon != null -> storedIcon
        // A site that offered nothing is asked again after a week, not on
        // every sync. One source's home page redirected in a loop, twenty
        // requests deep, every time its feed was read.
        !IconLookup.due(context, feedSql.id) -> null
        else -> feed.home_page_url
            ?.let { runCatching { sloppyLinkToStrictURL(it) }.getOrNull() }
            ?.let { site ->
                IconLookup.tried(context, feedSql.id)
                feedParser.findSiteIcon(site)
            }
    }

    // Only the picture, of the whole row: the source may have been renamed,
    // switched off or moved to another category since this fetch began.
    if (!feedsRepo.recordPicture(feedSql, resolvedIcon?.let { sloppyLinkToStrictURLNoThrows(it) })) {
        Log.d(TAG, "Removed while it was fetched: ${feedSql.title}")
        return FeedFetchResult.Parsed(newArticles = 0, itemsInFeed = items?.size ?: 0)
    }

    articleRepo.updateOrInsertArticle(articles) { article, text ->
        withContext(Dispatchers.IO) {
            writeBlob(article.uuid, filesDir, text)
        }
    }

    agedOut?.addAndGet(cleanUpFeed(articleRepo, feedSql, filesDir))
    // Only now, with everything stored: a fingerprint written before a parse
    // that then failed would skip the next download of the same bytes, and
    // the feed would never be read at all.
    FeedDigest.write(context, feedSql.id, digest)
    // New to Whisper, not merely changed: an article seen before keeps the
    // time it was first synced, and only this run's have this one.
    return FeedFetchResult.Parsed(
        articles.count { (article, _) -> article.firstSyncedTime == downloadTime },
        itemsInFeed = items?.size ?: 0,
        tooOld = built.size - recent.size,
        blocked = recent.size - articles.size,
    )
}

/**
 * Stores a feed's articles as the sync server holds them, for a feed the phone
 * could not fetch this time (Szept 716; see ServerArticles). The same steps as
 * the phone's own fetch above: newest [maxFeedItemCount], none older than the
 * sync range, blocked words, then the clean-up. An article the phone already
 * holds in its own copy is left as it is. The feed's failure count is not
 * touched: the phone still can't fetch it, which is what the list of feeds
 * that stopped working says, with the server's part beside it.
 *
 * Returns how many articles were new to Whisper.
 */
internal suspend fun storeServerArticles(
    articleRepo: ArticleRepository,
    feedSql: Feed,
    feed: JsonFeed,
    filesDir: File,
    maxFeedItemCount: Int,
    downloadTime: Instant,
    /**
     * Adds the articles this feed's clean-up deleted, as the phone's own fetch
     * does. Null: no clean-up here, the caller does it for all its feeds.
     */
    agedOut: AtomicInteger? = null,
    /** The server's id for each article, by address ([serverIdsByLink]). */
    idAt: Map<String, String> = emptyMap(),
): Int {
    val articles = prepareServerArticles(articleRepo, feedSql, feed, filesDir, maxFeedItemCount, downloadTime, idAt)
    writeServerArticles(articleRepo, articles, filesDir)
    agedOut?.addAndGet(cleanUpFeed(articleRepo, feedSql, filesDir))
    return newAt(articles, downloadTime)
}

/** How many of [articles] this run was the first to see. */
internal fun newAt(articles: List<Pair<Article, String>>, downloadTime: Instant): Int =
    articles.count { (article, _) -> article.firstSyncedTime == downloadTime }

/**
 * The first half of [storeServerArticles]: which of a feed's articles there
 * are to write, and as what. Writes nothing, so a whole server read's part
 * can be prepared feed by feed and written at once (Szept 978).
 */
internal suspend fun prepareServerArticles(
    articleRepo: ArticleRepository,
    feedSql: Feed,
    feed: JsonFeed,
    filesDir: File,
    maxFeedItemCount: Int,
    downloadTime: Instant,
    idAt: Map<String, String>,
): List<Pair<Article, String>> {
    // Not the same story twice: an article already here under another guid,
    // or twice on the page, is left out before the cap (Szept 896).
    val items = feed.items.orEmpty().let { all ->
        val ids = all.mapNotNull { item -> item.url?.let { idAt[it] } }
        all.notHereYet(idAt, articleRepo.guidsByRemoteId(feedSql.id, ids))
    }
    val days = getSyncDays(prefs)
    val minKeptPubDate = Clock.System.now().minus(
        period = DateTimePeriod(days = days),
        timeZone = TimeZone.currentSystemDefault()
    ).toEpochMilliseconds()
    val here = articleRepo.linksFetchedHere(feedSql.id, items.mapNotNull { it.url })
    val built = items.take(maxFeedItemCount)
        .filter { it.url !in here }
        .reversed()
        .mapNotNull { item ->
            val itemGuid = item.guid()
            val stored = articleRepo.getArticleByGuid(guid = itemGuid, feedId = feedSql.id)
            // A new one goes in with the server's id, not a second write after.
            val article = (stored ?: Article(firstSyncedTime = downloadTime, remoteId = item.url?.let { idAt[it] }))
                .updateFromParsedEntry(item, itemGuid, feed, feedSql.id)
            // Already here as the server has it: not written again, row or
            // files. Every read brought back articles stored before, and
            // rewriting each one is what took minutes a page in the
            // background (Szept 946).
            if (unchangedHere(stored, article) { blobFile(it, filesDir).exists() }) return@mapNotNull null
            article to (item.content_html ?: item.content_text ?: "")
        }
    return built
        .filter { (article, _) -> article.pubDate !in 1..<minKeptPubDate }
        .filterBlockedWords()
}

/**
 * The second half: one commit for all of [articles], whichever feeds they are
 * of, then their files. Returns how long the files took, in ms.
 */
internal suspend fun writeServerArticles(
    articleRepo: ArticleRepository,
    articles: List<Pair<Article, String>>,
    filesDir: File,
): Long {
    var filesMs = 0L
    articleRepo.updateOrInsertArticle(articles) { article, text ->
        val started = System.currentTimeMillis()
        withContext(Dispatchers.IO) {
            writeBlob(article.uuid, filesDir, text)
            // The whole article already (FreshRSS's full-content rules, GitHub
            // #23): kept as the full text, so it isn't fetched again here.
            if (article.description.length >= SERVER_FULL_TEXT_MIN_CHARS) {
                writeBlobFull(article.uuid, filesDir, text)
            }
        }
        filesMs += System.currentTimeMillis() - started
    }
    return filesMs
}

/**
 * Whether a server article is already stored exactly as the server now has
 * it, text file included, so storing it again would change nothing
 * (Szept 946). [stored] is the row under its guid, [merged] that row with
 * the server's copy applied; [textOnFile] is asked only when they match.
 */
internal fun unchangedHere(stored: Article?, merged: Article, textOnFile: (String) -> Boolean): Boolean =
    stored != null && stored.uuid.isNotEmpty() && merged == stored && textOnFile(stored.uuid)

/** How one feed's fetch went. */
internal sealed interface FeedFetchResult {
    /** The server said nothing had changed, and sent nothing. */
    data object Unchanged : FeedFetchResult

    /** The server sent the whole feed, byte for byte what it sent last time. */
    data object Identical : FeedFetchResult

    /** Read and stored; [newArticles] of its articles were new to Whisper. */
    /** [itemsInFeed]: how many entries the feed held at all, new or not. */
    /**
     * [tooOld]: entries older than the sync range; [blocked]: entries a
     * blocked word took. Both dropped before anything was stored.
     */
    data class Parsed(
        val newArticles: Int,
        val itemsInFeed: Int = -1,
        val tooOld: Int = 0,
        val blocked: Int = 0,
    ) : FeedFetchResult
}

/**
 * Drops articles older than the sync range, with their files.
 *
 * Its own step so an unchanged feed still ages out: a publisher that stops
 * posting would otherwise keep last month's articles for ever.
 */
private suspend fun cleanUpFeed(articleRepo: ArticleRepository, feed: Feed, filesDir: File): Int =
    cleanUpFeeds(articleRepo, listOf(feed.id), filesDir)

/** [cleanUpFeed] for several feeds at once: one look and one delete for them all. */
internal suspend fun cleanUpFeeds(articleRepo: ArticleRepository, feedIds: Collection<Long>, filesDir: File): Int {
    val days = getSyncDays(prefs)
    val minKeptPubDate = Clock.System.now().minus(
        period = DateTimePeriod(days = days),
        timeZone = TimeZone.currentSystemDefault()
    ).toEpochMilliseconds()
    val ids = articleRepo.getItemsToBeCleanedFromFeeds(
        feedIds = feedIds,
        minKeptPubDate = minKeptPubDate
    )
    Log.d(TAG, "Cleanup of ${feedIds.size} feeds: days=$days cutoff=$minKeptPubDate deleting=${ids.size}")

    withContext(Dispatchers.IO) {
        for (id in ids) {
            try {
                deleteArticleFiles(itemId = id, filesDir = filesDir)
            } catch (e: IOException) {
                Log.e(TAG, "Failed to delete the files of $id", e)
            }
        }
    }

    articleRepo.deleteArticles(ids)
    return ids.size
}

/** How long a switched-off source keeps its articles (Szept 614). */
internal const val SWITCHED_OFF_GRACE_MS = 24 * 60 * 60_000L

/**
 * Deletes every unsaved article of the sources switched off for a day, with
 * their files. Saved and pinned articles stay; see Feed.disabledAt.
 */
internal suspend fun purgeSwitchedOff(
    feedsRepo: SourcesRepository,
    articleRepo: ArticleRepository,
    filesDir: File,
): Int {
    val feeds = feedsRepo.switchedOffFor(SWITCHED_OFF_GRACE_MS)
    val ids = articleRepo.unsavedIdsInFeeds(feeds)
    if (ids.isEmpty()) return 0
    withContext(Dispatchers.IO) {
        for (id in ids) {
            try {
                deleteArticleFiles(itemId = id, filesDir = filesDir)
            } catch (e: IOException) {
                Log.e(TAG, "Failed to delete the files of $id", e)
            }
        }
    }
    feedsRepo.noteReadHere(feeds)
    // In batches: a source can hold well over a thousand, and SQLite caps
    // how many values one statement can take.
    ids.chunked(500).forEach { articleRepo.deleteArticles(it) }
    feedsRepo.onEmptied?.invoke(feeds)
    Log.i(TAG, "Purged ${ids.size} articles of ${feeds.size} sources switched off for a day")
    return ids.size
}

class ResponseFailure(val code: Int, message: String?) : Exception(message)

fun List<Pair<Article, String>>.filterBlockedWords(): List<Pair<Article, String>> {
    val blocked = BlockedWords(prefs.blockedWords.getValue())
    if (blocked.isEmpty) return this
    // What the reader sees of an article, and nothing else: see BlockedWords.
    return filter { (article, _) ->
        !blocked.blocks(article.plainTitle, article.plainSnippet, article.author)
    }
}

internal suspend fun feedsToSync(
    repository: SourcesRepository,
    feedId: Long,
    tag: String,
    staleTime: Long = -1L,
    forceNetwork: Boolean = false,
): List<Feed> {

    val sources = when {
        feedId > 0 -> {
            if (forceNetwork) {
                repository.loadFeedById(feedId)?.let { listOf(it) } ?: emptyList()
            } else {
                repository.loadFeedIfStale(feedId = feedId, staleTime = staleTime)
            }
        }

        feedId == ID_ALL -> {
            Log.d(TAG, "Checking all feeds  = $forceNetwork")
            if (forceNetwork) {
                repository.getAllSources()

            } else {
                repository.loadFeedIfStale(ID_ALL, staleTime)
            }
        }

        tag.isNotEmpty() -> {
            repository.loadFeedsByTag(tag)
        }

        else -> repository.getAllSources()
    }

    return if (tag.isNotEmpty() && feedId == ID_ALL) {
        Log.d(TAG, "Filtering by tag: $tag")
        sources.filter { it.tag.contains(tag) }
    } else {
        Log.d(TAG, "No tag filtering applied $sources")
        sources
    }
}
