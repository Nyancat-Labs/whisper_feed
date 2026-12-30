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
package com.saulhdev.feeder.manager.sync.service

import com.saulhdev.feeder.data.db.models.Article
import com.saulhdev.feeder.utils.SyncResult
import com.saulhdev.feeder.manager.sync.backgroundFeedDeadline
import com.saulhdev.feeder.manager.sync.greader.isCatchAllFolder
import android.content.Context
import android.util.Log
import com.saulhdev.feeder.data.content.SyncAccount
import com.saulhdev.feeder.data.db.models.Feed
import com.saulhdev.feeder.data.db.models.MappedArticle
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.data.repository.SourcesRepository
import com.saulhdev.feeder.manager.sync.greader.GoogleReaderApi
import com.saulhdev.feeder.manager.sync.greader.GoogleReaderIds
import com.saulhdev.feeder.manager.sync.greader.StreamItem
import com.saulhdev.feeder.manager.sync.syncFeeds
import com.saulhdev.feeder.data.db.ID_ALL
import com.saulhdev.feeder.utils.normalizeFeedUrl
import com.saulhdev.feeder.utils.isUnmetered
import com.saulhdev.feeder.manager.sync.greader.AccountTally
import com.saulhdev.feeder.manager.sync.greader.MatchStats
import com.saulhdev.feeder.manager.sync.greader.RECENT_MATCH_WINDOW_MS
import com.saulhdev.feeder.manager.sync.greader.RECENT_MATCH_REASK_MS
import com.saulhdev.feeder.manager.sync.greader.fullMatchNeeded
import com.saulhdev.feeder.manager.sync.greader.planRecentMatch
import com.saulhdev.feeder.utils.formatBytes
import com.saulhdev.feeder.manager.models.FeedParser
import com.saulhdev.feeder.utils.FeedHistory
import com.saulhdev.feeder.utils.IconLookup
import com.saulhdev.feeder.manager.sync.greader.QUIET_AFTER_MS
import com.saulhdev.feeder.manager.sync.greader.QUIET_ASKS_A_SYNC
import com.saulhdev.feeder.manager.sync.greader.QUIET_CHECKS_A_SYNC
import com.saulhdev.feeder.manager.sync.greader.isHomeNetworkHost
import com.saulhdev.feeder.manager.sync.greader.lateFrom
import com.saulhdev.feeder.manager.sync.greader.quietCheckDue
import com.saulhdev.feeder.utils.StepTrace
import com.saulhdev.feeder.manager.sync.greader.AccountTallyStore
import com.saulhdev.feeder.manager.sync.greader.GoogleReaderState
import com.saulhdev.feeder.manager.sync.greader.MissingFeed
import com.saulhdev.feeder.manager.sync.greader.MissingKind
import com.saulhdev.feeder.manager.sync.greader.Refusal
import com.saulhdev.feeder.manager.sync.greader.refusedDueForRetry
import com.saulhdev.feeder.manager.sync.greader.planFolders
import com.saulhdev.feeder.manager.sync.greader.planSubscriptions
import com.saulhdev.feeder.manager.sync.greader.matchFeeds
import com.saulhdev.feeder.manager.sync.greader.Paged
import com.saulhdev.feeder.manager.sync.greader.readChanges
import com.saulhdev.feeder.manager.sync.greader.readThere
import com.saulhdev.feeder.manager.sync.greader.titleKey
import com.saulhdev.feeder.utils.errorKind
import com.saulhdev.feeder.utils.sameFeedByTitle
import com.saulhdev.feeder.utils.sitesOfFeed
import com.saulhdev.feeder.utils.sloppyLinkToStrictURL
import com.saulhdev.feeder.utils.usableImageUrl
import com.saulhdev.feeder.manager.sync.greader.rememberAfter
import com.saulhdev.feeder.manager.sync.greader.savesToKeep
import com.saulhdev.feeder.manager.sync.greader.starsToLookUp
import com.saulhdev.feeder.manager.sync.greader.starsUnplacedAfter
import com.saulhdev.feeder.manager.sync.greader.SaveLookupsAfter
import com.saulhdev.feeder.manager.sync.greader.planSaveLookups
import com.saulhdev.feeder.manager.sync.greader.saveLookupDue
import com.saulhdev.feeder.manager.sync.greader.ServerFill
import com.saulhdev.feeder.manager.sync.greader.planServerFill
import com.saulhdev.feeder.manager.sync.greader.serverFeed
import com.saulhdev.feeder.manager.sync.cleanUpFeeds
import com.saulhdev.feeder.manager.sync.newAt
import com.saulhdev.feeder.manager.sync.prepareServerArticles
import com.saulhdev.feeder.manager.sync.storeServerArticles
import com.saulhdev.feeder.manager.sync.writeServerArticles
import com.saulhdev.feeder.manager.sync.greader.serverIdsByLink
import com.saulhdev.feeder.utils.getSyncDays
import com.saulhdev.feeder.manager.sync.greader.serverReadFrom
import com.saulhdev.feeder.manager.sync.greader.shareOut
import com.saulhdev.feeder.manager.sync.greader.newestFirst
import com.saulhdev.feeder.manager.sync.greader.SERVER_READ_PART
import com.saulhdev.feeder.manager.sync.greader.readReached
import com.saulhdev.feeder.manager.sync.greader.serverReadPage
import com.saulhdev.feeder.manager.sync.greader.takenInSince
import com.saulhdev.feeder.manager.sync.greader.ServerAnswered
import com.saulhdev.feeder.manager.sync.greader.signInRefused
import java.io.IOException
import java.net.URL
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.cancellation.CancellationException
import com.saulhdev.feeder.data.content.FeedPreferences
import org.koin.java.KoinJavaComponent

/**
 * Whisper with a Google Reader account attached.
 *
 * The division of labour is the part worth understanding. This service does
 * **not** fetch articles from the server. It syncs the *subscription list* and
 * the *read and starred state*, and leaves the fetching to the local path that
 * already works.
 *
 * That is a deliberate choice rather than a shortcut:
 *
 * - Whisper's articles carry things the protocol has no field for - the full
 *   text it extracted, the image it picked out, the summary it built. Taking
 *   articles from the server would mean either losing those or fetching twice.
 * - Fetching locally keeps the app's behaviour identical with and without an
 *   account, which is the whole local-first arrangement. An account changes
 *   *which feeds* and *what has been read*, not what an article is.
 * - It works when the server is down. A reader whose FreshRSS box is offline
 *   still gets their news.
 *
 * What the reader gets is what they actually wanted from sync: the same
 * subscriptions and the same read state on every device.
 *
 * One exception since 1.0.9 (Szept 716): a feed the phone cannot fetch at all
 * - plain http only, a scraped page, a login kept on the server - has its
 * articles read from the server, so it isn't a name with nothing under it.
 * Only while the phone's own fetch fails; see fillFromServer.
 */
/** See [GoogleReaderService.sync]: one account sync at a time, app-wide. */
private val accountLock = Mutex()

/**
 * Runs [change] once no account sync is running, for signing in to an account
 * other than the one before: a sync still at work for that one writes down
 * what it knew about its server after the reader has left it.
 *
 * Such a sync stops at its next request (see [stillSignedIn]), so this is a
 * short wait. The one that is long is over fetching feeds, which has nothing
 * to do with either account, so after [waitMs] the change is made regardless.
 */
suspend fun <T> withoutAccountSync(waitMs: Long = 20_000L, change: suspend () -> T): T {
    val until = System.nanoTime() + waitMs * 1_000_000
    var held = accountLock.tryLock()
    while (!held && System.nanoTime() < until) {
        delay(50)
        held = accountLock.tryLock()
    }
    return try {
        change()
    } finally {
        if (held) accountLock.unlock()
    }
}

/** The reader signed out, or in to another account, while a sync for this one ran. */
private class AccountLeft : IOException("The account was left")

/** Throws once [account] is no longer the sign-in it is now. */
private fun stillSignedIn(account: SyncAccount): () -> Unit {
    val token = account.authToken
    return { if (account.authToken != token) throw AccountLeft() }
}

class GoogleReaderService(
    private val context: Context,
    private val account: SyncAccount,
    private val sources: SourcesRepository,
    private val articles: ArticleRepository,
    private val checkAccount: () -> Unit = stillSignedIn(account),
    private val api: GoogleReaderApi = GoogleReaderApi(account.serverUrl, beforeRequest = checkAccount),
) : RssService() {

    override suspend fun sync(
        forceNetwork: Boolean,
        retryRefused: Boolean,
        trace: StepTrace?,
        background: Boolean,
    ): SyncOutcome {
        val auth = account.authToken
        if (auth.isEmpty()) return SyncOutcome.SignedOut()

        // One account sync at a time, whoever asked. The first night with a
        // live server had the schedule, the panel and Sync now all comparing
        // feed lists at once, each adding what the others were adding, and
        // one feed came out four times. The feed fetching already had a lock
        // of its own; the account half did not.
        return accountLock.withLock { syncLocked(auth, forceNetwork, retryRefused, trace, background) }
    }

    private suspend fun syncLocked(
        auth: String,
        forceNetwork: Boolean,
        retryRefused: Boolean,
        trace: StepTrace?,
        background: Boolean = false,
    ): SyncOutcome {
        val accountStarted = System.currentTimeMillis()
        // What fetching the feeds did, once it has run; until then null, and
        // if something goes wrong first they are fetched after all (see the
        // catch below). Kept either way for the history (Szept 916).
        var fetchedHere: SyncResult? = null
        return try {
            // The order is the design. Feeds first, both ways, so the
            // articles fetched next come from the right list. Then the
            // matching, which says which of those articles the server knows.
            // Then what changed here goes up, before anything comes down: a
            // read made in Whisper and not yet sent would otherwise be undone
            // by the server's older answer, which is what happened to every
            // read in the first version of this.
            // Each step timed, for the history: a sync that takes minutes
            // should say which step they went on.
            val steps = mutableListOf<Pair<String, Long>>()
            suspend fun <T> step(name: String, block: suspend () -> T): T {
                val started = System.currentTimeMillis()
                trace?.started(name)
                return try {
                    block()
                } finally {
                    val ms = System.currentTimeMillis() - started
                    steps += name to ms
                    trace?.finished(name, ms)
                }
            }
            forgetOtherIds()
            val token = step("sign-in") { api.writeToken(auth) }
            // Except what the server can already place: that goes up first.
            // Android cuts a background sync off as Whisper leaves the
            // screen, often while the feeds are still coming in, and one
            // evening twelve reads waited nine hours behind runs that never
            // got as far as sending. Sent before the feeds, a short run still
            // delivers them. The rest waits for the matching, as before.
            val early = step("sending matched") { pushChanges(auth, token, matchedOnly = true) }
            var tally = step("subscriptions") { syncSubscriptions(auth, token, retryRefused) }
            // Or takes it again, after refusing it for a while.
            account.accepted()

            // Articles from the server, when the reader keeps the default
            // (Szept 837): the whole reading list since the last read, shared
            // out by feed. Null when the server couldn't give it; then every
            // feed is fetched here instead.
            val fromServerMode = prefs.articlesFromServer.getValue()
            val read = if (fromServerMode) step("from server") {
                readFromServer(auth, stopAt = System.currentTimeMillis() +
                    if (background) SERVER_READ_BACKGROUND_MS else SERVER_READ_MS)
            } else null

            // The feeds the server didn't serve are fetched here: all of them
            // when articles come from the phone or the read failed; otherwise
            // only those the server doesn't carry, or has had nothing from for
            // too long (Szept 1051). ID_ALL rather than the
            // default, so a feed fetched in the last few minutes is left alone
            // unless the reader forced it, as it is without an account.
            val feeds = step("feeds") {
                syncFeeds(
                    context = context,
                    feedId = ID_ALL,
                    forceNetwork = forceNetwork,
                    feedDeadlineMs = backgroundFeedDeadline(background),
                    skipFeeds = read?.served.orEmpty(),
                    lateFeeds = read?.late.orEmpty(),
                )
            }
            fetchedHere = feeds.copy(servedFirst = read != null)
            if (read != null) step("logos") { findLogos(read.served + read.late) }

            // Fetching here: a feed the phone couldn't fetch is read from the
            // server instead (Szept 716), before the matching so its articles
            // are matched in the same run.
            val fromServer = read?.fill ?: if (!fromServerMode) step("from server") {
                fillFromServer(auth, stopAt = System.currentTimeMillis() +
                    if (background) SERVER_FILL_BACKGROUND_MS else SERVER_FILL_MS)
            } else null

            // What just arrived first, feed by feed, on mobile data too: the
            // articles the reader is about to see. See planRecentMatch.
            val recent = step("matching new") { matchRecent(auth) }
            val match = step("matching") {
                mapRemoteIds(auth, maxPages = if (background) MAP_BACKGROUND_PAGES else MAP_MAX_PAGES,
                    stopAt = if (background) accountStarted + MAP_BACKGROUND_STOP_MS else null)
            }
            requeueSavesOnce()
            val saves = step("saves lookup") { mapPendingSaves(auth) }
            val push = step("sending") { pushChanges(auth, token, saves.keep) }
            tally = tally.copy(
                readSent = early.read + push.read, unreadSent = early.unread + push.unread,
                savedSent = early.saved + push.saved, unsavedSent = early.unsaved + push.unsaved,
                changesKept = push.kept,
                savesNotFound = saves.givenUp.size,
            )
            if (push.ok) {
                val (read, unread) = step("read state") { pullReadState(auth) }
                tally = tally.copy(readHere = read, unreadHere = unread, savedHere = step("stars") { pullStars(auth) })
            } else {
                Log.w(TAG, "Changes not sent; the server's read state waits for the next sync")
            }
            tally = tally.copy(matched = articles.mappedArticles().size, steps = steps, match = match, recent = recent, fromServer = fromServer)

            checkAccount()
            account.lastSync = System.currentTimeMillis()
            AccountTallyStore.write(context, tally, account.lastSync)
            SyncOutcome.Success(feeds = feeds.copy(account = tally))
        } catch (e: CancellationException) {
            // Android stopping the work, or the reader leaving: not a failure.
            // Caught as one, it read "failed: pd2" - the obfuscated name of
            // the cancellation - and was retried at once, eight times over.
            throw e
        } catch (t: Throwable) {
            Log.e(TAG, if (t is AccountLeft) "The account was left; the sync goes on without it" else "Sync failed", t)
            // A 401 from the server itself means the token has been revoked
            // there, which needs the reader rather than a retry. Anything else
            // is worth retrying quietly: a server being down, or an address
            // with those digits in it, is not a reason to log someone out.
            val refused = signInRefused(t)
            if (refused) account.refused(auth)
            // The server failed before the feeds were fetched: fetch them here
            // anyway, so a server that is down, or that ended the sign-in,
            // still leaves the reader with their news (Szept 837, 996). The
            // sync still reports the server's failure.
            if (fetchedHere == null) {
                fetchedHere = runCatching {
                    syncFeeds(context = context, feedId = ID_ALL, forceNetwork = forceNetwork,
                        feedDeadlineMs = backgroundFeedDeadline(background))
                }.onFailure { if (it is CancellationException) throw it }.getOrNull()
            }
            when {
                refused -> SyncOutcome.SignedOut(feeds = fetchedHere)
                // Not a failure: the reader left the account, and what is left
                // of this sync is an ordinary one without it.
                t is AccountLeft -> SyncOutcome.Success(feeds = fetchedHere)
                else -> SyncOutcome.Failed(t, feeds = fetchedHere)
            }
        }
    }

    /**
     * Makes the two subscription lists agree, in both directions.
     *
     * See [planSubscriptions] for how each side's additions and removals are
     * told apart. Removals on the server are still never applied here:
     * deleting somebody's feeds because a server did not mention them is
     * unrecoverable, and a partial response, a server mid-migration or the
     * wrong account are exactly what a first version meets. A feed removed
     * in Whisper is removed from the server, because that is what the reader
     * did, here, on purpose.
     *
     * Folders follow whichever side changed them since the last sync, the
     * phone when both did; see [planFolders].
     */
    private suspend fun syncSubscriptions(auth: String, token: String?, retryRefused: Boolean): AccountTally {
        val remote = api.subscriptions(auth)
        val local = sources.getAllSubscriptions()
        val localByKey = local.associateBy { normalizeFeedUrl(it.url) }
        val remoteByKey = remote.mapNotNull { sub ->
            runCatching { URL(sub.feedUrl) }.getOrNull()?.let { normalizeFeedUrl(it) to sub }
        }.toMap()

        // Which server feed is which of ours, addresses aside; see matchFeeds.
        val oldAliases = GoogleReaderState.aliases(context)
        val lastLocal = GoogleReaderState.lastLocal(context)
        // Only the title could pair these up, so their sites are looked at too.
        val titles = remoteByKey.filterKeys { it !in localByKey && oldAliases[it] !in localByKey }
            .values.mapTo(HashSet()) { titleKey(it.title) }
        val sites = localByKey.filter { (key, feed) -> key !in remoteByKey && titleKey(feed.title) in titles }
            .mapValues { (_, feed) -> sitesOfFeed(feed.url.toString(), articles.newestLinks(feed.id, SITE_LINKS)) }
        val match = matchFeeds(
            local = localByKey.mapValues { it.value.title },
            server = remoteByKey.mapValues { it.value.title },
            aliases = oldAliases,
            removed = lastLocal - localByKey.keys,
            sameSite = { here, there ->
                val sub = remoteByKey.getValue(there)
                sameFeedByTitle(sub.title, sites[here].orEmpty(), sitesOfFeed(sub.feedUrl, listOfNotNull(sub.htmlUrl)))
            },
        )
        // In Whisper's keys from here on: a server feed matched to one of
        // ours goes by our key.
        val remoteAs = match.serverAs.entries
            .associate { (serverKey, localKey) -> localKey to remoteByKey.getValue(serverKey) }
        serverStreams = remoteAs.mapValues { it.value.id }.filterValues { it.isNotBlank() }
        serverSites = remoteAs.mapValues { it.value.htmlUrl.orEmpty() }.filterValues { it.isNotBlank() }
        val localKeys = localByKey.keys
        GoogleReaderState.setAliases(
            context,
            // Kept while either side has the feed: another server may not.
            (oldAliases + match.newAliases).filter { (there, here) -> there in remoteByKey || here in localKeys },
        )

        val everOnServer = GoogleReaderState.everOnServer(context)
        val plan = planSubscriptions(localKeys, remoteAs.keys, lastLocal, everOnServer)

        plan.addLocal.forEach { key ->
            val sub = remoteAs.getValue(key)
            val url = URL(sub.feedUrl)
            sources.insertSource(
                Feed(
                    title = sub.title.ifBlank { url.host },
                    url = url,
                    tag = sub.folders.joinToString(","),
                    isEnabled = true,
                ),
                // This sync fetches it.
                fetch = false,
            )
        }

        // Only with a write token: without one every edit would be refused,
        // and the plan is simply made again next time.
        val subscribed = mutableSetOf<String>()
        val unsubscribed = mutableSetOf<String>()
        // What the server refused before, and what it answered: FreshRSS
        // refuses a feed its server cannot fetch, and says why only in its
        // log. One refused within the week is not offered again unless the
        // reader asks, with Sync now; it keeps updating on the phone.
        val now = System.currentTimeMillis()
        val refusals = GoogleReaderState.refusals(context)
            .filterKeys { it in plan.subscribe }
            .toMutableMap()
        if (token != null) {
            plan.subscribe
                .filter { refusedDueForRetry(refusals[it], now, retryRefused) }
                .forEach { key ->
                    val feed = localByKey.getValue(key)
                    val folder = feed.tags.firstOrNull { it.isNotBlank() }
                    val status = api.editSubscriptionStatus(auth, token, "subscribe", feed.url.toString(), feed.title, folder)
                    if (status in 200..299) {
                        subscribed += key
                        refusals.remove(key)
                    } else {
                        refusals[key] = Refusal(now, status)
                    }
                }
            plan.unsubscribe.forEach { key ->
                // By the server's own id for it, which every server accepts.
                val sub = remoteAs.getValue(key)
                if (api.editSubscription(auth, token, "unsubscribe", sub.id.ifBlank { sub.feedUrl })) {
                    unsubscribed += key
                }
            }
        }
        if (plan.subscribe.isNotEmpty() || plan.unsubscribe.isNotEmpty() || plan.addLocal.isNotEmpty()) {
            Log.i(
                TAG,
                "Feeds: ${subscribed.size} of ${plan.subscribe.size} sent, " +
                    "${unsubscribed.size} of ${plan.unsubscribe.size} removed, ${plan.addLocal.size} added here"
            )
        }

        GoogleReaderState.setRefusals(context, refusals)

        // Ours that the server still lacks, and why: a count alone said four
        // were missing and nothing about which.
        val missing = (localKeys - remoteAs.keys - subscribed).map { key ->
            val feed = localByKey.getValue(key)
            when {
                key !in plan.subscribe -> MissingFeed(feed.title, MissingKind.REMOVED_THERE, feedId = feed.id)
                token == null -> MissingFeed(feed.title, MissingKind.NO_WRITE, feedId = feed.id)
                else -> MissingFeed(feed.title, MissingKind.REFUSED, refusals[key]?.status ?: 0, feedId = feed.id)
            }
        }
        GoogleReaderState.setNotOnServer(context, missing)

        // Feeds both sides have: their folders, whichever side changed them.
        val lastFolders = GoogleReaderState.folders(context)
        val nextFolders = mutableMapOf<String, Set<String>>()
        for ((key, sub) in remoteAs) {
            val existing = localByKey[key] ?: continue
            // Taken as a category by an earlier version; see isCatchAllFolder.
            val mine = existing.tags.filterNot(::isCatchAllFolder)
            val plan = planFolders(mine, sub.folders, lastFolders[key])
            val local = plan.local ?: mine.takeIf { it.size != existing.tags.size }
            if (local != null && !sources.setCategories(existing.id, local, was = existing.tag)) {
                // Changed here since this sync read it: planned again next
                // time, from what it is now, rather than put back.
                lastFolders[key]?.let { nextFolders[key] = it }
                continue
            }
            var sent = true
            if (plan.addOnServer.isNotEmpty() || plan.removeOnServer.isNotEmpty()) {
                // Removals first, then additions, one label a call. FreshRSS
                // keeps one folder per feed: removing one moves the feed to
                // its default folder and adding one moves it there, so the
                // other way round would leave a moved feed in the default.
                val stream = sub.id.ifBlank { sub.feedUrl }
                sent = token != null &&
                    plan.removeOnServer.all { api.editSubscription(auth, token, "edit", stream, removeLabel = it) } &&
                    plan.addOnServer.all { api.editSubscription(auth, token, "edit", stream, addLabel = it) }
            }
            // Not sent: remembered as before, so it is tried again next time
            // rather than the server's old folders being taken for new ones.
            val last = lastFolders[key]
            when {
                sent -> nextFolders[key] = plan.agreed
                last != null -> nextFolders[key] = last
            }
        }
        GoogleReaderState.setFolders(context, nextFolders)

        // What is remembered is what was done, so a subscribe that failed is
        // tried again next time rather than taken for a feed the server dropped.
        val (nextLocal, nextEver) = rememberAfter(
            plan = plan,
            local = localKeys,
            server = remoteAs.keys,
            lastLocal = lastLocal,
            everOnServer = everOnServer,
            subscribed = subscribed,
            unsubscribed = unsubscribed,
        )
        GoogleReaderState.rememberSubscriptions(context, nextLocal, nextEver)
        return AccountTally(
            serverFeeds = (remoteAs.keys + subscribed - unsubscribed).size,
            feedsSent = subscribed.size,
            feedsRefused = missing.count { it.kind == MissingKind.REFUSED },
            feedsRemoved = unsubscribed.size,
            feedsAdded = plan.addLocal.size,
        )
    }

    /**
     * Forgets the ids articles have from another account, once, before
     * anything is made of them.
     *
     * They are that server's own. Kept, the next server's list of unread held
     * none of them, so every article matched before was marked read here, and
     * what the reader did to one went out under a number that meant nothing
     * there, or another article (Szept 997). Matched afresh by address, they
     * get this server's.
     */
    private suspend fun forgetOtherIds() {
        val whose = GoogleReaderState.idsOf(context)
        if (whose == account.mark) return
        // Not noted before 1.0.9: an account that has synced by then is where they came from.
        if (whose != null || account.lastSync == 0L) articles.forgetServerIds()
        GoogleReaderState.setIdsOf(context, account.mark)
    }

    /**
     * Attaches the server's ids to the articles this app already has.
     *
     * The two sides name the same article differently and nothing connected
     * them: a local `uuid` is generated here and means nothing anywhere else,
     * while the server assigns an id of its own. Articles are fetched from the
     * feeds rather than from the server, so the server's id never arrives with
     * them - this is the call that goes and asks.
     *
     * Matched on the article's address, which is the only thing both sides
     * know. Not the guid: that is set by the publisher and has nothing to do
     * with the id the server assigned.
     *
     * Only what arrived since the last match, with an hour's overlap: each
     * item comes with its whole article, and asking for the lot every half
     * hour would download the server's copy of everything, every time.
     *
     * An article newly matched keeps what the reader did here: read in
     * Whisper before the server knew it, it is sent up as read, rather than
     * being marked unread by a server that has simply not heard yet. The same
     * for saved.
     */
    private suspend fun mapRemoteIds(
        auth: String,
        maxPages: Int = MAP_MAX_PAGES,
        /** No page after this moment, the first excepted; see MAP_BACKGROUND_STOP_MS. */
        stopAt: Long? = null,
    ): MatchStats? {
        val startedAt = System.currentTimeMillis()
        // This server's own bytes; see GoogleReaderApi.receivedBytes.
        val receivedBefore = api.receivedBytes
        val last = GoogleReaderState.mappedAt(context)
        // The first match brings the server's copy of every article in the
        // window, which after signing in with a hundred feeds is tens of
        // megabytes. It waits for Wi-Fi; after that each match is the last
        // half hour's worth, and small.
        // Every match waits for Wi-Fi, not only the first. Each brings the
        // server's copy of every article since the last, whole: about 5.5 MB
        // of mobile data for each sync one afternoon, to learn eight hundred
        // links. Changes to articles already matched still go up on mobile
        // data; see the early sending in syncLocked. One read meanwhile on an
        // article not yet matched is sent once a match on Wi-Fi finds it.
        if (!isUnmetered(context)) {
            Log.i(TAG, "Matching articles waits for Wi-Fi")
            return MatchStats(pages = 0, items = 0, bytes = null, finished = false, waitingForWifi = true)
        }
        // Two days back at most, the first time and after a long gap alike:
        // each item arrives with its whole article, and a hundred and forty
        // feeds' week was fifty megabytes. Older articles simply keep their
        // read state to themselves.
        val since = matchSince(last, startedAt)
        // After the targeted match, often nothing here is left without an
        // id, and reading the server's whole list would match nothing; see
        // fullMatchNeeded. Skipped, it counts as finished, so where it got
        // to moves on as if it had run.
        val nothingWaiting = !fullMatchNeeded(
            articles.unmatchedFeedsSince(since), serverStreams.isNotEmpty(), ::serverStreamFor,
        )
        // Oldest first, and where it got to saved after every page. Newest
        // first, with the time saved only at the end, a run Android stopped
        // left nothing behind: one morning three syncs on the charger each
        // spent ten minutes on the same seventeen hours of articles, and
        // were each stopped at the limit having saved none of it.
        var attached = 0
        var seen = 0
        var newly = 0
        var continuation: String? = null
        val pagesSeen = HashSet<String>()
        var pages = 0
        var finished = nothingWaiting
        var serverMs = 0L
        var slowestPageMs = 0L
        var linkMs = 0L
        var queueMs = 0L
        while (pages < maxPages) {
            if (nothingWaiting) break
            if (stopAt != null && pages > 0 && System.currentTimeMillis() >= stopAt) break
            val asked = System.currentTimeMillis()
            val bytesBefore = api.receivedBytes
            val (items, next) = api.contentsPage(
                auth, GoogleReaderIds.STREAM_READING_LIST, MAP_PAGE_SIZE, since, continuation, oldestFirst = true,
            )
            val waited = System.currentTimeMillis() - asked
            serverMs += waited
            slowestPageMs = maxOf(slowestPageMs, waited)
            pages++
            seen += items.size
            val linking = System.currentTimeMillis()
            // The whole page in one commit; see attachRemoteIds.
            val pageMatched = articles.attachRemoteIds(items.mapNotNull { it.mapping() })
            val pageAttached = pageMatched.size
            attached += pageAttached
            val linked = System.currentTimeMillis()
            linkMs += linked - linking
            // What this page matched is queued now, not at the end: an
            // article matched by a run that is then stopped is "already
            // matched" to the next, which would never queue it.
            val pageQueued = queueNewlyMatched(pageMatched)
            newly += pageQueued
            queueMs += System.currentTimeMillis() - linked
            // Counts and times only: no link, title or id reaches the log.
            Log.i(
                TAG,
                "Match page $pages: ${items.size} items, ${formatBytes(api.receivedBytes - bytesBefore)}, " +
                    "server ${waited}ms, linked $pageAttached in ${linked - linking}ms, " +
                    "queued $pageQueued in ${System.currentTimeMillis() - linked}ms",
            )
            val reached = matchProgress(items)
            if (next == null || !pagesSeen.add(next)) {
                finished = true
                break
            }
            reached?.let { GoogleReaderState.setMappedAt(context, it) }
            continuation = next
        }
        // All of it: the next match starts from here. Stopped by the cap
        // instead, it starts from the last page's newest, saved above, and
        // the next sync carries on.
        if (finished) GoogleReaderState.setMappedAt(context, startedAt)
        Log.i(
            TAG,
            if (nothingWaiting) "Full match skipped: every article here since then is matched"
            else "Mapped $attached of $seen server items in $pages pages, $newly newly${if (finished) "" else ", more next time"}",
        )
        return MatchStats(
            pages = pages, items = seen, bytes = api.receivedBytes - receivedBefore, finished = finished,
            nothingWaiting = nothingWaiting,
            serverMs = serverMs, slowestPageMs = slowestPageMs,
            attached = attached, queued = newly, linkMs = linkMs, queueMs = queueMs,
            fromAgoMs = (startedAt - since).coerceAtLeast(0),
        )
    }

    /**
     * Matches the articles that arrived here in the last two days and the
     * server has not matched yet, by asking each of their feeds on the
     * server for its newest items. Runs on mobile data too, within a
     * smaller budget; see planRecentMatch. Null when nothing was asked.
     */
    private val prefs: FeedPreferences by lazy { KoinJavaComponent.get(FeedPreferences::class.java) }

    /** What a read of the reading list gave: the history's counts, and the feeds it served. */
    private class ServerRead(
        val fill: ServerFill,
        val served: Set<Long>,
        /** Carried, but quiet for too long: the phone asks these itself. Not in [served]. */
        val late: Set<Long> = emptySet(),
    )

    /**
     * Articles from the server (Szept 837): the reading list since the last
     * read, oldest page first, each article stored under the feed it came
     * from, as any feed's are (storeServerArticles). Every feed the server
     * carries then counts as fetched, and is not fetched here as well. Saved
     * as it goes, so a read stopped partway carries on next time.
     *
     * Null when the server couldn't give the list: the phone fetches every
     * feed instead, so nobody is left without their news.
     */
    private suspend fun readFromServer(auth: String, stopAt: Long): ServerRead? {
        val feeds = sources.getAllSubscriptions()
        val byStream = feeds.mapNotNull { f -> serverStreamFor(f.url.toString())?.let { it to f } }.toMap()
        val carried = byStream.values.filter { it.isEnabled }.map { it.id }.toSet()
        if (carried.isEmpty()) return null
        val cap = prefs.itemsPerFeed.getValue().toInt()
        val now = System.currentTimeMillis()
        GoogleReaderState.readsKeep(context, getSyncDays(prefs), prefs.blockedWords.getValue())
        val since = serverReadFrom(GoogleReaderState.serverReadSince(context), now, getSyncDays(prefs),
            resume = GoogleReaderState.serverReadResume(context))
        // Small pages on mobile data: with poor reception a big one takes a
        // minute or drops partway, and all of it is lost (Szept 966).
        val pageSize = serverReadPage(isUnmetered(context))
        val downloadTime = kotlin.time.Clock.System.now()
        val gave = mutableSetOf<Long>()
        // Those of them that something came from. A source read whole again
        // is in the ones above even when the server had nothing.
        val came = mutableSetOf<Long>()
        var fresh = 0
        var pages = 0
        var parts = 0
        var seen = 0
        var downloadMs = 0L
        var slowestMs = 0L
        var storeMs = 0L
        var lookMs = 0L
        var filesMs = 0L
        val receivedBefore = api.receivedBytes
        var reached = since
        var stoppedEarly = false
        var continuation: String? = null
        try {
            do {
                if (pages > 0 && System.currentTimeMillis() > stopAt) { stoppedEarly = true; break }
                val asked = System.currentTimeMillis()
                val page = try {
                    onceMore(stopAt) {
                        api.articlesPage(auth, GoogleReaderIds.STREAM_READING_LIST, pageSize,
                            since, continuation, oldestFirst = true)
                    }
                } finally {
                    val waited = System.currentTimeMillis() - asked
                    downloadMs += waited
                    slowestMs = maxOf(slowestMs, waited)
                }
                pages++
                seen += page.items.size
                // Asked oldest first, FreshRSS also sends items taken in
                // before `since` (72 of 200 on the rig, back eleven days):
                // all already here, and each was being stored again (946).
                var cutShort = false
                val storing = System.currentTimeMillis()
                try {
                    // In parts, in the server's order, and how far it got noted
                    // after each: a read stopped by the clock, a lost connection
                    // or Android goes on from there. A whole page at a time, one
                    // stopped partway was read again from its start, run after
                    // run (Szept 966: 3 minutes on mobile data, 0 new).
                    parts@ for (part in page.items.chunked(SERVER_READ_PART)) {
                        // Prepared feed by feed, written once: a commit or
                        // more for each feed of each part was hundreds a
                        // read, minutes of it on a phone (Szept 978).
                        val toWrite = mutableListOf<Pair<Article, String>>()
                        val ids = mutableListOf<Pair<String, String>>()
                        val inPart = mutableListOf<Long>()
                        val looking = System.currentTimeMillis()
                        for ((feed, items) in shareOut(part.takenInSince(since)) { byStream[it] }) {
                            // The limit per feed, not only per part: one page stored
                            // slowly in the background ran a 2-minute read to 5 (946).
                            // The first part is always finished, so every run gets on.
                            // Stopping here leaves the part unwritten, to be read again.
                            if (parts > 0 && System.currentTimeMillis() > stopAt) { cutShort = true; break@parts }
                            val newest = items.newestFirst()
                            val idAt = serverIdsByLink(newest)
                            toWrite += prepareServerArticles(articles, feed,
                                serverFeed(feed.title, feed.url.toString(), newest),
                                context.filesDir, cap, downloadTime, idAt)
                            ids += idAt.toList()
                            inPart += feed.id
                        }
                        lookMs += System.currentTimeMillis() - looking
                        filesMs += writeServerArticles(articles, toWrite, context.filesDir)
                        // Read or saved here before the server had it: that
                        // goes up, or its "unread" would undo it below.
                        queueNewlyMatched(articles.attachRemoteIds(ids))
                        fresh += newAt(toWrite, downloadTime)
                        gave += inPart
                        came += inPart
                        parts++
                        reached = readReached(reached, part)
                        GoogleReaderState.setServerReadResume(context, reached)
                    }
                } finally {
                    storeMs += System.currentTimeMillis() - storing
                }
                if (cutShort) { stoppedEarly = true; break }
                continuation = page.continuation?.takeIf { it.isNotBlank() }
            } while (continuation != null && seen < SERVER_READ_MAX_ITEMS)
            if (continuation != null && !stoppedEarly) stoppedEarly = true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Counts and the kind only: no address reaches the log.
            Log.w(TAG, "From server: reading list failed after $pages pages: ${e.javaClass.simpleName}")
            if (pages == 0) return null
            stoppedEarly = true
        }
        // What was new is not all that these lack: emptied here, or switched
        // on again. Each read whole, as far as the time goes.
        val caughtUp = GoogleReaderState.caughtUp(context)
        val behind = byStream.filterValues { it.id in carried && caughtUp != null && it.id !in caughtUp }.toMutableMap()
        if (!stoppedEarly) for ((stream, feed) in behind.toList()) {
            if (System.currentTimeMillis() > stopAt) break
            val new = readFeed(auth, feed, stream, cap, downloadTime) ?: continue
            fresh += new
            gave += feed.id
            if (new > 0) came += feed.id
            behind -= stream
        }
        val late = behind.values.mapTo(HashSet()) { it.id }
        if (!stoppedEarly) GoogleReaderState.setCaughtUp(context, carried - late)
        // Once for all of them. After each feed of each part, one read looked
        // through the same feeds' articles over and over (Szept 978). And
        // those with nothing new as well: a site gone quiet kept its articles
        // past the sync range for good (Szept 998).
        val cleaning = System.currentTimeMillis()
        val served = if (stoppedEarly) gave else carried
        val agedOut = if (served.isEmpty()) 0 else cleanUpFeeds(articles, served, context.filesDir)
        val cleanMs = System.currentTimeMillis() - cleaning
        storeMs += cleanMs
        // A read that finished means every carried feed is as fresh as the
        // server; a partial one, only those it reached. Either way served.
        if (!stoppedEarly) GoogleReaderState.setServerReadDone(context, now)
        val quiet = if (stoppedEarly) Quiet() else findQuiet(auth, byStream.filterValues { it.id in carried }, came, now, stopAt)
        sources.fetchedByServer(served - quiet.unsure - quiet.late, downloadTime)
        sources.quietOnServer(quiet.unsure, downloadTime)
        Log.i(TAG, "From server: $pages pages, ${gave.size} feeds with articles, $fresh new, ${quiet.late.size} quiet ones to ask here")
        return ServerRead(
            ServerFill(feeds = gave.size, newArticles = fresh, stoppedEarly = stoppedEarly, agedOut = agedOut, whole = true,
                pages = pages, items = seen, bytes = api.receivedBytes - receivedBefore,
                downloadMs = downloadMs, slowestPageMs = slowestMs, storeMs = storeMs,
                lookMs = lookMs, filesMs = filesMs, cleanMs = cleanMs),
            served = carried - quiet.late,
            late = quiet.late,
        )
    }

    /**
     * Carried feeds the server had nothing new from that nobody can vouch for:
     * [late] are asked by the phone in this sync, [unsure] are late too but
     * asked a while ago, or not looked into yet.
     */
    private class Quiet(val late: Set<Long> = emptySet(), val unsure: Set<Long> = emptySet())

    /**
     * Which carried feeds have been quiet for longer than they usually are;
     * see [lateFrom]. The server is asked about each once, and what it said
     * stands until something comes from it again.
     */
    private suspend fun findQuiet(auth: String, carried: Map<String, Feed>, came: Set<Long>, now: Long, stopAt: Long): Quiet {
        val arrivals = articles.lastArrivals()
        // The phone can't reach a feed at home, so its failing says nothing.
        val silent = carried.filterValues {
            it.id !in came && now - (arrivals[it.id] ?: 0L) >= QUIET_AFTER_MS && !isHomeNetworkHost(it.url.host)
        }
        val lateFrom = GoogleReaderState.lateFrom(context).filterKeys { it in silent }.toMutableMap()
        // In any order, so that some the server can't answer for don't hold
        // up the rest at every sync.
        for (stream in (silent.keys - lateFrom.keys).shuffled().take(QUIET_ASKS_A_SYNC)) {
            if (System.currentTimeMillis() > stopAt) break
            try {
                lateFrom[stream] = lateFrom(api.takenIn(auth, stream, now) ?: continue)
            } catch (e: Exception) {
                if (e is CancellationException || e is AccountLeft || signInRefused(e)) throw e
                Log.w(TAG, "Quiet feeds: one not told: ${e.javaClass.simpleName}")
                // An answer, only not a useful one: the next may be. No answer
                // at all, and the rest wait for the next sync.
                if (e is IOException && e !is ServerAnswered) break
            }
        }
        GoogleReaderState.setLateFrom(context, lateFrom)
        val unsure = silent.filterKeys { (lateFrom[it] ?: 0L) <= now }.values
        val late = unsure.filter { lateFrom[serverStreamFor(it.url.toString())] != null }
            .map { it to FeedHistory.read(context, it.id) }
            .filter { (feed, fetches) -> quietCheckDue(now, fetches, feed.consecutiveFailures) }
            .sortedBy { (_, fetches) -> fetches.firstOrNull()?.at ?: 0L }
            .take(QUIET_CHECKS_A_SYNC).mapTo(HashSet()) { (feed, _) -> feed.id }
        return Quiet(late, unsure.mapTo(HashSet()) { it.id } - late)
    }

    /**
     * [ask], and once more after a moment when the connection dropped, as it
     * does with poor reception (Szept 966). Not when the server answered with
     * an error, and not past [stopAt].
     */
    private suspend fun <T> onceMore(stopAt: Long, ask: suspend () -> T): T = try {
        ask()
    } catch (e: IOException) {
        if (e is ServerAnswered || e is AccountLeft || System.currentTimeMillis() > stopAt) throw e
        Log.w(TAG, "From server: page dropped (${e.javaClass.simpleName}), asking once more")
        delay(SERVER_READ_RETRY_MS)
        ask()
    }

    /**
     * Reads from the server the feeds whose fetch failed here; see
     * planServerFill and storeServerArticles. Each feed on its own: one the
     * server can't answer for is skipped, not the rest. Its articles carry
     * the server's ids, so they are matched as they are stored. Which feeds
     * came from the server is kept for the list of feeds that stopped
     * working, which says so beside them.
     */
    private suspend fun fillFromServer(auth: String, stopAt: Long): ServerFill? {
        val asks = planServerFill(sources.getAllSubscriptions(), ::serverStreamFor)
        if (asks.isEmpty()) {
            GoogleReaderState.setServerFilled(context, emptySet())
            return null
        }
        val cap = prefs.itemsPerFeed.getValue().toInt()
        val downloadTime = kotlin.time.Clock.System.now()
        val filled = mutableSetOf<Long>()
        val agedOut = java.util.concurrent.atomic.AtomicInteger()
        var fresh = 0
        var failed = 0
        var stoppedEarly = false
        for (ask in asks) {
            if (System.currentTimeMillis() > stopAt) { stoppedEarly = true; break }
            val new = readFeed(auth, ask.feed, ask.stream, cap, downloadTime, agedOut)
            if (new == null) { failed++; continue }
            fresh += new
            filled += ask.feed.id
        }
        GoogleReaderState.setServerFilled(context, filled)
        // Counts only: no address, title or id reaches the log.
        Log.i(TAG, "From server: ${asks.size} feeds failing here, ${filled.size} read, $fresh new, $failed failed")
        return ServerFill(feeds = filled.size, newArticles = fresh, failed = failed, stoppedEarly = stoppedEarly, agedOut = agedOut.get())
    }

    /**
     * One feed's newest articles within the sync range from the server, stored
     * as any feed's are. Returns how many were new, or null when the server
     * didn't give them.
     */
    private suspend fun readFeed(
        auth: String, feed: Feed, stream: String, cap: Int, downloadTime: kotlin.time.Instant,
        agedOut: java.util.concurrent.atomic.AtomicInteger? = null,
    ): Int? {
        val since = System.currentTimeMillis() - getSyncDays(prefs) * DAY_MS
        val items = try {
            api.feedArticles(auth, stream, cap, since)
        } catch (e: Exception) {
            if (e is CancellationException || e is AccountLeft) throw e
            Log.w(TAG, "From server: one feed failed: ${e.javaClass.simpleName}")
            return null
        }
        val idAt = serverIdsByLink(items)
        val fresh = storeServerArticles(articles, feed, serverFeed(feed.title, feed.url.toString(), items),
            context.filesDir, cap, downloadTime, agedOut, idAt)
        queueNewlyMatched(articles.attachRemoteIds(idAt.toList()))
        return fresh
    }

    /**
     * Looks for the logos of sources the server serves, a few at a time.
     *
     * Only the phone's own fetch of a feed did, which these never get: a
     * reader with a server saw initials beside every source it had brought
     * (Szept 998). The site is asked for its own, once, and again after a week
     * when it had none; see IconLookup.
     */
    private suspend fun findLogos(served: Set<Long>) {
        val without = sources.getAllSubscriptions().filter {
            it.id in served && usableImageUrl(it.feedImage.toString()) == null && IconLookup.due(context, it.id)
        }.take(if (isUnmetered(context)) LOGOS_A_SYNC else LOGOS_ON_MOBILE_DATA)
        if (without.isEmpty()) return
        val stopAt = System.currentTimeMillis() + LOGOS_MS
        val atOnce = Semaphore(LOGOS_AT_ONCE)
        val parser = FeedParser(callTimeoutS = LOGO_TIMEOUT_S)
        val found = java.util.concurrent.atomic.AtomicInteger()
        coroutineScope {
            for (feed in without) launch(Dispatchers.IO) {
                atOnce.withPermit {
                    if (System.currentTimeMillis() > stopAt) return@withPermit
                    val key = runCatching { normalizeFeedUrl(feed.url) }.getOrNull()
                    val site = webAddress(serverSites[key] ?: articles.newestLinks(feed.id, limit = 1).firstOrNull())
                        ?: return@withPermit
                    IconLookup.tried(context, feed.id)
                    val logo = webAddress(parser.findSiteIcon(site)) ?: return@withPermit
                    if (sources.recordLogo(feed.id, logo) > 0) found.incrementAndGet()
                }
            }
        }
        Log.i(TAG, "Logos: looked for ${without.size}, found ${found.get()}")
    }

    private fun webAddress(link: String?): URL? =
        link?.let { runCatching { sloppyLinkToStrictURL(it) }.getOrNull() }?.takeIf { it.host.isNotEmpty() }

    private suspend fun matchRecent(auth: String): MatchStats? {
        val startedAt = System.currentTimeMillis()
        val unmatched = articles.unmatchedFeedsSince(startedAt - RECENT_MATCH_WINDOW_MS)
        // Only what is still recent: older entries could not hold a feed back.
        val askedAt = GoogleReaderState.recentAsks(context)
            .filterValues { startedAt - it in 0 until RECENT_MATCH_REASK_MS }
            .toMutableMap()
        val asks = planRecentMatch(
            unmatched,
            streamFor = ::serverStreamFor,
            metered = !isUnmetered(context),
            now = startedAt,
            askedAt = askedAt,
        )
        if (asks.isEmpty()) {
            GoogleReaderState.setRecentAsks(context, askedAt)
            return null
        }
        val receivedBefore = api.receivedBytes
        var seen = 0
        var attached = 0
        var queued = 0
        var serverMs = 0L
        var slowestMs = 0L
        var linkMs = 0L
        var queueMs = 0L
        var asked = 0
        for (ask in asks) {
            val t0 = System.currentTimeMillis()
            // One feed that fails is skipped, not the whole match.
            val items = runCatching { api.contentsPage(auth, ask.stream, ask.limit, ask.since, null).first }
                .onFailure { if (it is CancellationException) throw it; Log.w(TAG, "Recent match: one feed failed: ${it.javaClass.simpleName}") }
                .getOrNull() ?: continue
            val waited = System.currentTimeMillis() - t0
            asked++
            // Saved as it goes, so a run stopped partway hands on what it asked.
            askedAt[ask.stream] = t0
            GoogleReaderState.setRecentAsks(context, askedAt)
            serverMs += waited
            slowestMs = maxOf(slowestMs, waited)
            seen += items.size
            val linking = System.currentTimeMillis()
            val matched = articles.attachRemoteIds(items.mapNotNull { it.mapping() })
            attached += matched.size
            val linked = System.currentTimeMillis()
            linkMs += linked - linking
            queued += queueNewlyMatched(matched)
            queueMs += System.currentTimeMillis() - linked
        }
        // Counts only: no link, title, feed or id reaches the log.
        Log.i(TAG, "Recent match: ${unmatched.size} feeds waiting, asked $asked, $attached of $seen items matched, $queued queued")
        return MatchStats(
            pages = asked, items = seen, bytes = api.receivedBytes - receivedBefore, finished = true,
            serverMs = serverMs, slowestPageMs = slowestMs,
            attached = attached, queued = queued, linkMs = linkMs, queueMs = queueMs,
            fromAgoMs = (startedAt - asks.minOf { it.since }).coerceAtLeast(0),
        )
    }

    /**
     * Queues what the reader did here to articles a page has just matched.
     * Read in Whisper before the server knew it, an article is sent up as
     * read rather than marked unread by a server that has simply not heard
     * yet. The same for saved.
     *
     * Given the page's matches rather than reading every matched article
     * back to find them: see ArticleRepository.attachRemoteIds.
     */
    private fun queueNewlyMatched(newlyMapped: List<MappedArticle>): Int {
        if (newlyMapped.isEmpty()) return 0
        // What is actually going up, not how many were newly matched: the
        // history said "1172 matched (1172 to send)" while 14 were waiting.
        var queued = 0
        GoogleReaderState.updateOutbox(context) { outbox ->
            val read = newlyMapped.filter { it.readAt != 0L && it.uuid !in outbox.unread }.map { it.uuid }
            val starred = newlyMapped.filter { it.bookmarked && it.uuid !in outbox.unstar }
            queued = (read + starred.map { it.uuid }).toSet().size
            outbox
                .withRead(read, true)
                .let { o -> starred.fold(o) { acc, a -> acc.withStar(a.uuid, true) } }
        }
        return queued
    }

    /**
     * Sends what the reader changed here: reads, unreads, saves, unsaves.
     *
     * By the server's id, so only for articles it has claimed. An article it
     * has not claimed by now has nothing to be sent to - its feed is not on
     * the server - and is let go rather than kept for ever.
     *
     * False if anything failed, and then nothing is let go: it all waits for
     * the next sync, and the server's read state is not applied this time,
     * because it would be older than what is still waiting to go.
     */
    /** Each of our feeds' stream on the server, by our key; set by syncSubscriptions. */
    private var serverStreams: Map<String, String> = emptyMap()

    /** And the site each is of, as the server knows it. */
    private var serverSites: Map<String, String> = emptyMap()

    /** The server's stream for a feed address here, or null if it doesn't carry it. */
    private fun serverStreamFor(url: String): String? =
        runCatching { normalizeFeedUrl(URL(url)) }.getOrNull()?.let { serverStreams[it] }

    /** See GoogleReaderState.savesRequeued. */
    private suspend fun requeueSavesOnce() {
        if (GoogleReaderState.savesRequeued(context)) return
        val saved = articles.savedIds()
        GoogleReaderState.updateOutbox(context) { outbox ->
            saved.filter { it !in outbox.unstar }.fold(outbox) { acc, id -> acc.withStar(id, true) }
        }
        GoogleReaderState.setSavesRequeued(context)
        Log.i(TAG, "Queued ${saved.size} saves for the server once")
    }

    /**
     * Finds the server's id for saves waiting to go whose article it has not
     * matched, by looking in that article's own feed on the server.
     *
     * Matching reads the reading list from a little before the last sync, so
     * an older article is never matched there, and a save of one used to be
     * let go unsent - the saves on one phone were simply never seen by the
     * others. A feed's own stream reaches back as far as the server keeps it.
     *
     * Returns the saves to hold for the next sync: still not found, but from
     * a feed the server carries (see savesToKeep), and not yet looked for as
     * often as a save gets (see planSaveLookups); and the ones let go.
     */
    private suspend fun mapPendingSaves(auth: String): SaveLookupsAfter {
        val outbox = GoogleReaderState.outbox(context)
        val saves = outbox.star + outbox.unstar
        val none = SaveLookupsAfter(keep = emptySet(), records = emptyMap(), givenUp = emptySet())
        val mappedBefore = if (saves.isEmpty()) emptySet() else articles.mappedArticles().mapTo(HashSet()) { it.uuid }
        val missing = saves.filter { it !in mappedBefore }
        if (missing.isEmpty()) {
            GoogleReaderState.setSaveLookups(context, emptyMap())
            return none
        }
        val streamOf = articles.feedUrlsOf(missing).mapNotNull { (uuid, url) ->
            val key = runCatching { normalizeFeedUrl(URL(url)) }.getOrNull() ?: return@mapNotNull null
            serverStreams[key]?.let { uuid to it }
        }.toMap()
        // Only the ones due another look. Each costs up to a thousand items
        // of its feed, and one the server has purged is never found.
        val now = System.currentTimeMillis()
        val before = GoogleReaderState.saveLookups(context)
        val due = streamOf.filterKeys { saveLookupDue(before[it], now) }
        var attached = 0
        due.entries.groupBy({ it.value }, { it.key }).forEach { (stream, ids) ->
            var continuation: String? = null
            val seen = HashSet<String>()
            var pages = 0
            while (pages < SAVE_LOOKUP_PAGES) {
                val (items, next) = api.contentsPage(auth, stream, MAP_PAGE_SIZE, null, continuation)
                pages++
                items.forEach { item ->
                    val (link, remoteId) = item.mapping() ?: return@forEach
                    attached += articles.attachRemoteId(link, remoteId)
                }
                if (ids.all { articles.remoteIdFor(it) != null }) break
                if (next == null || !seen.add(next)) break
                continuation = next
            }
        }
        val mapped = articles.mappedArticles().mapTo(HashSet()) { it.uuid }
        val held = savesToKeep(outbox, mapped, streamOf.keys)
        val after = planSaveLookups(held, looked = due.keys, before = before, now = now)
        GoogleReaderState.setSaveLookups(context, after.records)
        Log.i(
            TAG,
            "Saves: ${missing.size} unmatched, $attached matched in their feeds, " +
                "${after.keep.size} held, ${after.givenUp.size} let go",
        )
        return after
    }

    /**
     * Sends what is waiting in the outbox.
     *
     * With [matchedOnly], only the changes to articles the server has already
     * matched, and only those leave the outbox: one it has not matched yet
     * may be by the matching that follows, and has to still be there then.
     */
    private suspend fun pushChanges(
        auth: String,
        token: String?,
        keepSaves: Set<String> = emptySet(),
        matchedOnly: Boolean = false,
    ): PushResult {
        val waiting = GoogleReaderState.outbox(context)
        if (waiting.isEmpty) return PushResult(ok = true)
        if (token == null) return PushResult(ok = false, kept = waiting.pending.size)
        val remoteIds = articles.mappedArticles().associate { it.uuid to it.remoteId }
        val outbox = if (matchedOnly) waiting.only(remoteIds.keys) else waiting
        if (outbox.isEmpty) return PushResult(ok = true)
        val batches = listOf(
            Triple(outbox.read, GoogleReaderIds.TAG_READ, true),
            Triple(outbox.unread, GoogleReaderIds.TAG_READ, false),
            Triple(outbox.star, GoogleReaderIds.TAG_STARRED, true),
            Triple(outbox.unstar, GoogleReaderIds.TAG_STARRED, false),
        )
        var ok = true
        val accepted = IntArray(batches.size)
        batches.forEachIndexed { i, (ids, tag, add) ->
            ids.mapNotNull(remoteIds::get).chunked(EDIT_BATCH).forEach { chunk ->
                val done = api.editTag(
                    auth = auth,
                    token = token,
                    itemIds = chunk,
                    addTag = if (add) tag else null,
                    removeTag = if (add) null else tag,
                )
                if (done) accepted[i] += chunk.size else ok = false
            }
        }
        if (ok) {
            // Everything in the outbox as it was read above is done with:
            // sent, or never sendable - except the saves still waiting for
            // the server to know their article, which go round again.
            // Anything the reader did during the sending is still there.
            val done = outbox.copy(star = outbox.star - keepSaves, unstar = outbox.unstar - keepSaves)
            GoogleReaderState.updateOutbox(context) { it.without(done) }
        }
        Log.i(TAG, "Sent ${outbox.pending.count { it in remoteIds }} changes; ${if (ok) "all accepted" else "some refused, kept"}")
        return PushResult(
            ok = ok,
            read = accepted[0], unread = accepted[1], saved = accepted[2], unsaved = accepted[3],
            kept = if (ok) 0 else outbox.pending.size - accepted.sum(),
        )
    }

    /** What went up, by kind, and what the server did not take. */
    private data class PushResult(
        val ok: Boolean,
        val read: Int = 0,
        val unread: Int = 0,
        val saved: Int = 0,
        val unsaved: Int = 0,
        val kept: Int = 0,
    )

    /**
     * Brings read state down from the server and applies it.
     *
     * **Only articles the server has claimed are touched.** An article with
     * no `remoteId` is one the server has never mentioned, so its absence from
     * a list of unread ids means nothing about whether it has been read.
     *
     * The unread list is read page by page, and only a *complete* one is
     * allowed to mark anything read: "not in the list" means read only when
     * the list is all of it. An incomplete one still marks unread what it
     * does name. What is missing from it is then looked for in the server's
     * list of read articles, since it may also have been thrown away there;
     * see readThere.
     *
     * Nothing still waiting in the outbox is touched: what the reader did
     * here is newer than anything the server can say.
     */
    private suspend fun pullReadState(auth: String): Pair<Int, Int> {
        val page = api.allItemIds(
            auth = auth,
            stream = GoogleReaderIds.STREAM_READING_LIST,
            excludeTag = GoogleReaderIds.TAG_READ,
        )
        val unread = page.items.toHashSet()
        val mapped = articles.mappedArticles()
        val gone = GoogleReaderState.gone(context)
        val change = readChanges(mapped, unread, page.complete, GoogleReaderState.outbox(context).pending, gone)
        val listed = if (change.missing.isEmpty()) null else listedRead(auth, change.missing)
        val readThere = readThere(change.missing, listed?.items?.toHashSet(), unread.isEmpty())
        val nowGone = if (listed?.complete == true) change.missing - readThere.toSet() else emptyList()
        // Only while unread here and still not on the server's list.
        val unreadHere = mapped.filter { it.readAt == 0L }.mapTo(HashSet()) { it.remoteId }
        GoogleReaderState.setGone(
            context,
            (gone + nowGone.map { it.remoteId }).filterTo(HashSet()) { it in unreadHere && it !in unread },
        )
        // As it is now: the reader may have done something meanwhile.
        val waiting = GoogleReaderState.outbox(context).pending
        val toRead = readThere.map { it.uuid }.filter { it !in waiting }
        val toUnread = change.toUnread.filter { it !in waiting }
        // When the feed was last left: what arrived after it hasn't been seen.
        val seenAt = runCatching { KoinJavaComponent.get<FeedPreferences>(FeedPreferences::class.java).feedSeenAt.getValue() }
            .getOrDefault(Long.MAX_VALUE)
        val cleared = GoogleReaderState.readHere(context)
        val back = if (cleared.isEmpty()) emptyList() else readThere.filter { it.remoteId in cleared && it.uuid !in waiting }
        articles.applyServerRead(read = toRead, unread = toUnread, seenAt = seenAt, readHere = back.mapTo(HashSet()) { it.uuid })
        if (back.isNotEmpty()) GoogleReaderState.removeReadHere(context, back.mapTo(HashSet()) { it.remoteId })
        Log.i(
            TAG,
            "Read state applied: ${toRead.size} read, ${toUnread.size} unread, " +
                "${unread.size} unread on the server${if (page.complete) "" else " (partial)"}, " +
                "${nowGone.size} no longer there"
        )
        return toRead.size to toUnread.size
    }

    /** The ids the server has as read, from the time of the oldest of [missing] on; null when it can't say. */
    private suspend fun listedRead(auth: String, missing: List<MappedArticle>): Paged<String>? {
        val day = 24 * 60 * 60_000L
        val oldest = articles.oldestOf(missing.map { it.uuid })?.takeIf { it > 0L }
            ?: (System.currentTimeMillis() - getSyncDays(prefs) * day)
        val page = try {
            api.allItemIds(auth, stream = GoogleReaderIds.STREAM_READ, since = oldest - day)
        } catch (e: Exception) {
            if (e is CancellationException || e is AccountLeft) throw e
            Log.w(TAG, "The server gave no list of read articles: ${errorKind(e)}")
            return null
        }
        if (page.items.isNotEmpty()) GoogleReaderState.setListsRead(context)
        return page.takeIf { GoogleReaderState.listsRead(context) }
    }

    /**
     * Stars from the server, as saves here. Additions only: an empty or
     * partial list must not unsave anything, and a save is the one thing the
     * reader would least forgive losing. Unsaving here does reach the server.
     */
    private suspend fun pullStars(auth: String): Int {
        // The saved list as ids: a few kilobytes. It was read with contents,
        // eight pages of 250 on every sync, and an id written for each, to
        // learn what the ids alone say for every article already matched.
        val starred = api.allItemIds(auth, stream = GoogleReaderIds.STREAM_STARRED, pageSize = STAR_IDS_PAGE, maxPages = 2)
            .items.toHashSet()
        val unplacedBefore = GoogleReaderState.starsUnplaced(context)
        if (starred.isEmpty()) {
            if (unplacedBefore.isNotEmpty()) GoogleReaderState.setStarsUnplaced(context, emptySet())
            return 0
        }
        // Contents only for saves this phone cannot place yet: an article
        // saved on another device and older than matching reaches, whose
        // address is the only way to find it here. Each is asked once; one
        // still not found is remembered, and not asked again while it stays
        // saved.
        val known = articles.mappedArticles().mapTo(HashSet()) { it.remoteId }
        val lookUp = starsToLookUp(starred, known, unplacedBefore)
        lookUp.chunked(STAR_CONTENTS_BATCH).forEach { chunk ->
            api.itemsContents(auth, chunk).forEach { item ->
                val (link, remoteId) = item.mapping() ?: return@forEach
                articles.attachRemoteId(link, remoteId)
            }
        }
        val mapped = articles.mappedArticles()
        GoogleReaderState.setStarsUnplaced(
            context,
            starsUnplacedAfter(starred, unplacedBefore, lookUp, mapped.mapTo(HashSet()) { it.remoteId }),
        )
        val waiting = GoogleReaderState.outbox(context).pending
        val toSave = mapped
            .filter { !it.bookmarked && it.remoteId in starred && it.uuid !in waiting }
            .map { it.uuid }
        if (toSave.isNotEmpty()) articles.applyServerStars(toSave)
        Log.i(TAG, "Stars: ${starred.size} on the server, ${lookUp.size} looked up, ${toSave.size} saved here")
        return toSave.size
    }

    override suspend fun setRead(articleId: String, read: Boolean) {
        if (read) articles.markRead(articleId) else articles.unmarkRead(listOf(articleId))

        // And tell the server, if it knows this article. An article with no
        // remoteId is one the server has never seen - there is nothing to tell
        // it, and inventing an id would edit somebody else's article.
        val remoteId = articles.remoteIdFor(articleId) ?: return
        val auth = account.authToken
        if (auth.isEmpty()) return
        val token = api.writeToken(auth) ?: return
        api.editTag(
            auth = auth,
            token = token,
            itemIds = listOf(remoteId),
            addTag = if (read) GoogleReaderIds.TAG_READ else null,
            removeTag = if (read) null else GoogleReaderIds.TAG_READ,
        )
    }

    override suspend fun setStarred(articleId: String, starred: Boolean) {
        articles.bookmarkArticle(articleId, starred)
    }

    override suspend fun subscribe(url: String, title: String?, folder: String?) {
        val auth = account.authToken.ifEmpty { return }
        val token = api.writeToken(auth) ?: return
        api.editSubscription(auth, token, "subscribe", url, title, folder)
    }

    override suspend fun unsubscribe(url: String) {
        val auth = account.authToken.ifEmpty { return }
        val token = api.writeToken(auth) ?: return
        api.editSubscription(auth, token, "unsubscribe", url)
    }

    override suspend fun editFeed(url: String, title: String?, folder: String?) {
        val auth = account.authToken.ifEmpty { return }
        val token = api.writeToken(auth) ?: return
        api.editSubscription(auth, token, "edit", url, title, folder)
    }

    private companion object {
        const val TAG = "GoogleReaderSync"

        /** Items per edit-tag call; the protocol repeats a parameter per item. */
        const val EDIT_BATCH = 100

        /** Items per page, and pages per match: at most two thousand articles. */
        const val MAP_PAGE_SIZE = 250
        const val MAP_MAX_PAGES = 8

        /**
         * Pages per match in a background run: five hundred articles.
         *
         * Catching up after signing in again, background runs read the full
         * eight pages at the slow end of the phone - 243 s of matching after
         * 235 s of feeds, stopped at eight minutes. Runs begun on screen take
         * the eight pages in seconds, so the catching-up is theirs; the
         * background keeps up with what is new.
         *
         * Four since Szept 808: at two, all five syncs of a night on the
         * charger ended "more next time", never catching up. The matching
         * is cheaper now, and [MAP_BACKGROUND_STOP_MS] keeps the time for
         * sending.
         */
        const val MAP_BACKGROUND_PAGES = 4

        /**
         * In a background run, no page of the full match is started this
         * long after the account's sync began, so the saves and sending
         * after it keep two of the eight minutes.
         */
        const val MAP_BACKGROUND_STOP_MS = 6 * 60_000L

        /** How long reading failing feeds from the server may take, on screen and in the background. */
        const val SERVER_FILL_MS = 2 * 60_000L
        const val SERVER_FILL_BACKGROUND_MS = 60_000L

        /** Reading the whole reading list (Szept 837): time and items per sync, the wait before a dropped page is asked again. */
        const val SERVER_READ_MS = 3 * 60_000L
        const val SERVER_READ_BACKGROUND_MS = 2 * 60_000L
        const val SERVER_READ_MAX_ITEMS = 10_000
        const val SERVER_READ_RETRY_MS = 2_000L

        /** Logos looked for in one sync, and for how long: a home page each, some of them big. See findLogos. */
        const val LOGOS_A_SYNC = 24
        const val LOGOS_ON_MOBILE_DATA = 4
        const val LOGOS_AT_ONCE = 6
        const val LOGOS_MS = 15_000L
        const val LOGO_TIMEOUT_S = 8L

        /** How many of a feed's newest links say which site it is of. See sitesOfFeed. */
        const val SITE_LINKS = 20

        /** How far into one feed's stream a waiting save is looked for: 1,000 items. */
        const val SAVE_LOOKUP_PAGES = 4

        /** The saved list, read in full up to 2,000 saves. */
        /** Ids per page of the saved list; two pages is twenty thousand saves. */
        const val STAR_IDS_PAGE = 10_000

        /** Saved items asked for by id in one request. */
        const val STAR_CONTENTS_BATCH = 100
    }
}

/**
 * Overlap with the last match, for items the server took in late. Ten
 * minutes, not the hour it was: on a two-hour schedule the hour made every
 * match read three hours of items, each with its whole article.
 */
internal const val MAP_OVERLAP_MS = 10 * 60_000L

internal const val DAY_MS = 24 * 60 * 60_000L

/** How far back a match looks at most, the first time or after a gap. See mapRemoteIds. */
internal const val MAP_FIRST_WINDOW_MS = 2 * DAY_MS

/**
 * Where a match starts: an hour before where the last one got to, for items
 * the server took in late, and never more than [MAP_FIRST_WINDOW_MS] back.
 * [last] is zero before the first match.
 */
internal fun matchSince(last: Long, now: Long): Long {
    val floor = now - MAP_FIRST_WINDOW_MS
    return if (last > 0) maxOf(last - MAP_OVERLAP_MS, floor) else floor
}

/** How far a page of a match reached: the newest item on it, or null if none says. */
internal fun matchProgress(items: List<StreamItem>): Long? =
    items.mapNotNull { it.crawledAt() }.maxOrNull()

/** The status a refusal came with, when there was one to report. */
internal fun refusalCode(status: Int?): String = when {
    status == null -> ""
    status <= 0 -> " (no answer)"
    else -> " ($status)"
}
