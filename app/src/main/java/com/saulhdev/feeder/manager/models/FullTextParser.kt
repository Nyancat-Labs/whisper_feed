package com.saulhdev.feeder.manager.models

import com.saulhdev.feeder.utils.ReadingTime
import com.saulhdev.feeder.data.db.dao.FeedArticleDao
import org.koin.java.KoinJavaComponent
import com.saulhdev.feeder.utils.KEPT_BOX
import com.saulhdev.feeder.utils.dropRecords
import com.saulhdev.feeder.utils.stripPageChrome
import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.saulhdev.feeder.manager.sync.syncsRunning
import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.data.db.models.ArticleIdWithLink
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.manager.bookmarks.onlyPublicHttps
import com.saulhdev.feeder.utils.HttpIdentity.asArticleReader
import com.saulhdev.feeder.utils.blobFile
import com.saulhdev.feeder.utils.blobFullFile
import com.saulhdev.feeder.utils.blobInputStream
import com.saulhdev.feeder.utils.blobFullInputStream
import com.saulhdev.feeder.utils.SavedImages
import com.saulhdev.feeder.utils.usableImageUrl
import com.saulhdev.feeder.utils.blobFullFailedFile
import com.saulhdev.feeder.utils.FullTextAttempts
import com.saulhdev.feeder.utils.DownloadRefused
import com.saulhdev.feeder.utils.HttpStatusException
import com.saulhdev.feeder.utils.SyncLog
import com.saulhdev.feeder.utils.bytesSince
import com.saulhdev.feeder.utils.fullTextOutcome
import com.saulhdev.feeder.utils.isPermanentHttpFailure
import com.saulhdev.feeder.utils.receivedBytes
import com.saulhdev.feeder.utils.backgroundMobileDataBlocked
import com.saulhdev.feeder.utils.isUnmetered
import com.saulhdev.feeder.utils.countsAgainstSource
import com.saulhdev.feeder.utils.whisperHasNetwork
import com.saulhdev.feeder.utils.shouldPrefetchFullText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import com.saulhdev.feeder.utils.writeBlobFull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import net.dankito.readability4j.extended.processor.ArticleGrabberExtended
import net.dankito.readability4j.extended.processor.PostprocessorExtended
import net.dankito.readability4j.extended.util.RegExUtilExtended
import net.dankito.readability4j.model.ReadabilityOptions
import net.dankito.readability4j.processor.MetadataParser
import net.dankito.readability4j.processor.Preprocessor
import net.dankito.readability4j.extended.Readability4JExtended
import okhttp3.OkHttpClient
import org.koin.java.KoinJavaComponent.inject
import java.io.File
import java.net.URL
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit

/**
 * The advance download after a sync, or when a setting asks for more.
 *
 * It replaced itself, and every sync asks for one, so a pull to refresh or
 * the sync on opening the app stopped a pass partway through. Now it waits
 * behind a running pass instead; see [enqueueUnlessWaiting].
 */
fun scheduleFullTextParse() {
    Log.i("FeederFullText", "Scheduling a full text parse work")
    val workRequest = OneTimeWorkRequestBuilder<FullTextWorker>()
        .addTag("FullTextWorker")
        .setConstraints(fullTextConstraints())
        .setBackoffCriteria(BackoffPolicy.LINEAR, FULL_TEXT_BACKOFF_MS, TimeUnit.MILLISECONDS)
        .keepResultsForAtLeast(1, TimeUnit.MINUTES)
    val workManager: WorkManager by inject(WorkManager::class.java)
    enqueueUnlessWaiting(workManager, FULL_TEXT_WORK, workRequest.build())
}

private const val FULL_TEXT_WORK = "FullTextWorker"

/**
 * Whether another run is worth adding. Not while one is waiting: it has yet
 * to start, and when it does it looks again at everything still missing.
 */
internal fun worthAnotherRun(states: Collection<WorkInfo.State>): Boolean =
    states.none { it == WorkInfo.State.ENQUEUED || it == WorkInfo.State.BLOCKED }

/**
 * Adds [request] to the unique work [name], unless a run is already waiting.
 *
 * Behind a running one, so neither the pass in progress nor the new request
 * is lost; nothing, when one is waiting. At most one running and one waiting,
 * however many saves or syncs ask. Appending every time let the queue grow
 * without limit while the conditions were not met (no Wi-Fi with full
 * articles off on mobile data, a low battery), and all of it ran back to back
 * on the next Wi-Fi.
 *
 * Asked without blocking: this is called from the app's start, on the main
 * thread.
 */
internal fun enqueueUnlessWaiting(workManager: WorkManager, name: String, request: OneTimeWorkRequest) {
    val infos = workManager.getWorkInfosForUniqueWork(name)
    infos.addListener({
        val states = runCatching { infos.get().map { it.state } }.getOrDefault(emptyList())
        if (worthAnotherRun(states)) {
            workManager.enqueueUniqueWork(name, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
        }
    }, Executor { it.run() })
}

/**
 * Downloads the whole of every saved article that does not have it yet, now.
 *
 * Saving is reading later, and reading later has to work offline: the empty
 * Saved screen promises exactly that. Saved articles were already in the
 * advance download whatever their source's setting, but that runs after a
 * sync, so an article saved on the train waited up to an hour - and one
 * saved just before losing signal was not there to read at all.
 *
 * Its own unique work, so it never cancels the after-sync run, and never more
 * than one waiting: each run looks again at what is still missing. Same
 * conditions as every other advance download, the mobile-data one included.
 */
fun scheduleSavedFullText() {
    val request = OneTimeWorkRequestBuilder<FullTextWorker>()
        .addTag("FullTextWorker")
        .setConstraints(fullTextConstraints())
        .setInputData(workDataOf(SAVED_ONLY to true))
        .setBackoffCriteria(BackoffPolicy.LINEAR, FULL_TEXT_BACKOFF_MS, TimeUnit.MILLISECONDS)
        .keepResultsForAtLeast(1, TimeUnit.MINUTES)
        .build()
    val workManager: WorkManager by inject(WorkManager::class.java)
    enqueueUnlessWaiting(workManager, SAVED_WORK, request)
}

private const val SAVED_ONLY = "saved_only"
private const val SAVED_WORK = "FullTextSaved"

// This fetches and parses the body of every article the reader has, which is
// the heaviest thing the app does - and it carried no constraints at all. With
// no network requirement it would start on a phone with no connection, fail
// article by article, and be retried; with no battery requirement it would do
// that on a flat one.
private fun fullTextConstraints(): Constraints {
    val prefs: FeedPreferences by inject(FeedPreferences::class.java)
    return Constraints.Builder()
        .setRequiredNetworkType(
            fullTextNetwork(
                syncOnlyOnWifi = prefs.syncOnlyOnWifi.getValue(),
                fullTextOnMobile = prefs.fullTextOnMobile.getValue(),
            )
        )
        .setRequiresBatteryNotLow(true)
        .build()
}

/**
 * How many pages one after-sync run downloads.
 *
 * A backlog of four hundred went in one run: over three minutes, cut off as
 * Whisper left the screen, started again from the top by the next sync and
 * cut off again, the battery going down by a fifth in an evening. Fifty a run
 * keeps each one short enough to finish, and the backlog goes over the next
 * few syncs, newest first.
 */
internal const val FULL_TEXT_PER_RUN = 50

/** How long after a sync was found running a full-text run looks again, a minute more each time. */
internal const val FULL_TEXT_BACKOFF_MS = 60_000L

/** Whether a full-text run waits: while any sync is running. */
internal fun waitsForSync(syncs: Int): Boolean = syncs > 0

/**
 * How many pages a run under way leaves for later because a sync has
 * started: all of them from [index] on, or none while no sync runs. The
 * check at the start alone let a run that began in the second between two
 * syncs go on inside the next (Pixel, 16 Dec 06:54, Szept 852).
 */
internal fun leftForSync(syncs: Int, index: Int, size: Int): Int =
    if (waitsForSync(syncs)) size - index else 0

/** How long a full-text run goes on before it stops between pages. See SYNC_TIME_BUDGET_MS. */
internal const val FULL_TEXT_TIME_BUDGET_MS = 8 * 60_000L

/** Runs in a row that may end with no site answering before it waits for the next sync. */
internal const val NO_ANSWER_RUNS = 3

/**
 * Whether a run no site answered is tried again in a minute or so, [attempt]
 * being WorkManager's count of tries before this one.
 *
 * The runs start as soon as Android says there is Wi-Fi, which is a moment
 * before anything answers over it: three on 22 December ended within five
 * seconds that way, just after the phone changed networks, and their fifty
 * pages each waited for the next sync (Szept 956).
 */
internal fun retriesNoAnswer(noAnswer: Int, attempt: Int): Boolean =
    noAnswer > 0 && attempt < NO_ANSWER_RUNS - 1

/**
 * How new an unread article has to be for its page to be downloaded ahead.
 * Older ones are fetched when opened, as any article is.
 */
internal const val FULL_TEXT_WINDOW_MS = 2 * 24 * 60 * 60_000L

/**
 * The pages this run downloads, of the [waiting] ones, which come saved first
 * and then newest. All of them for a run of saved articles only: the reader
 * asked for each of those, and they are never many.
 */
internal fun <T> fullTextBatch(waiting: List<T>, savedOnly: Boolean): List<T> =
    if (savedOnly) waiting else waiting.take(FULL_TEXT_PER_RUN)

class FullTextWorker(
    val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    private val okHttpClient: OkHttpClient = fullTextClient
    val repository: ArticleRepository by inject(ArticleRepository::class.java)
    private val prefs: FeedPreferences by inject(FeedPreferences::class.java)

    override suspend fun doWork(): Result {
        Log.i("FeederFullText", "Parsing full texts for articles if missing")
        // Not alongside a sync. Every sync asks for this as its feeds end,
        // while the account's matching still has minutes to go, and the two
        // shared the slow end of the phone on the charger at night (Szept
        // 807). Tried again a minute or so later; see FULL_TEXT_BACKOFF_MS.
        if (waitsForSync(syncsRunning.get())) return Result.retry()
        // Asked again here, not only in the constraint: work enqueued before
        // the switch changed still carries the old one. And off Wi-Fi with
        // Android keeping Whisper off mobile data in the background, a run
        // lasts until Whisper leaves the screen - the report showed seven in
        // a morning stopped with nothing fetched. The next sync enqueues it
        // again, so the pages still come on Wi-Fi.
        if (!isUnmetered(context) &&
            (!prefs.fullTextOnMobile.getValue() || backgroundMobileDataBlocked(context))
        ) {
            return Result.success()
        }
        val now = System.currentTimeMillis()
        val filesDir = context.filesDir
        // Chosen before anything is fetched, so a run with nothing to do
        // leaves no line in the history: it follows every sync, and twenty
        // lines of "nothing to fetch" would push the syncs themselves out.
        val savedOnly = inputData.getBoolean(SAVED_ONLY, false)
        val waiting = withContext(Dispatchers.IO) {
            (if (savedOnly) repository.savedArticleIdLinks()
            else repository.getFeedsItemsWithDefaultFullTextParse(
                allFeeds = prefs.fullTextForAllFeeds.getValue(),
                since = now - FULL_TEXT_WINDOW_MS,
            ).firstOrNull().orEmpty())
                .filter { item ->
                    !blobFullFile(item.uuid, filesDir).isFile &&
                        shouldPrefetchFullText(now, readAttempts(item.uuid, filesDir))
                }
        }
        if (waiting.isEmpty()) {
            if (savedOnly) keepSavedImages(filesDir)
            return Result.success()
        }
        // Saved first, then newest; see fullTextBatch.
        val toFetch = fullTextBatch(waiting, savedOnly)
        val held = waiting.size - toFetch.size

        val run = SyncLog.started(applicationContext, SyncLog.ORIGIN_FULL_TEXT)
        val receivedBefore = receivedBytes()
        var fetched = 0
        var failed = 0
        var unreached = 0
        var noAnswer = 0
        val streak = NoAnswerStreak()
        val minutes = mutableMapOf<String, Int>()
        val runStarted = System.currentTimeMillis()
        var outOfTime = 0
        var forSync = 0
        try {
            for ((i, item) in toFetch.withIndex()) {
                // A sync has started since: step aside, as at the start, and
                // carry on after it. Fetched pages are kept.
                val leftNow = leftForSync(syncsRunning.get(), i, toFetch.size)
                if (leftNow > 0) {
                    forSync = streak.holding + leftNow
                    break
                }
                // Stopped here, between pages, rather than by Android at ten
                // minutes in the middle of one. What is left goes next time.
                if (System.currentTimeMillis() - runStarted >= FULL_TEXT_TIME_BUDGET_MS) {
                    outOfTime = toFetch.size - i
                    break
                }
                if (minutes.size >= MINUTES_AT_ONCE) {
                    saveReadingMinutes(minutes.toMap())
                    minutes.clear()
                }
                when (val result = prefetchFullArticle(context, item, okHttpClient, filesDir, minutes::put)) {
                    Prefetch.Fetched -> {
                        failed += streak.answered()
                        fetched++
                    }
                    is Prefetch.Failed -> if (result.answered) {
                        failed += streak.answered()
                        result.record()
                        failed++
                    } else if (streak.noAnswer(item.link, result.record)) {
                        // Five sites in a row with no answer: the connection,
                        // not the pages. Those five keep their tries, and so
                        // does everything after them. See NoAnswerStreak.
                        noAnswer = streak.dropped + toFetch.size - i - 1
                        break
                    }
                    // The network is gone, so is every page after this one:
                    // stop, and leave them all for the next run.
                    Prefetch.Unreached -> {
                        unreached = streak.holding + toFetch.size - i
                        break
                    }
                }
            }
            // Ended without stopping: what is still held really failed.
            if (noAnswer == 0 && unreached == 0 && forSync == 0) failed += streak.answered()
        } catch (e: CancellationException) {
            SyncLog.finished(applicationContext, run, "stopped after $fetched" + if (failed > 0) ", $failed failed" else "")
            throw e
        } finally {
            withContext(NonCancellable) { saveReadingMinutes(minutes) }
        }
        SyncLog.finished(
            applicationContext,
            run,
            fullTextOutcome(fetched, failed, bytesSince(receivedBefore), unreached, held + outOfTime + forSync, noAnswer) +
                (if (outOfTime > 0) ", eight minutes up" else "") +
                if (forSync > 0) ", waiting for a sync" else "",
        )
        if (forSync > 0 || retriesNoAnswer(noAnswer, runAttemptCount)) return Result.retry()
        if (savedOnly) keepSavedImages(filesDir)
        // Success whatever happened to individual pages: each failure is
        // remembered against its article, and a retry of the whole run would
        // only fetch the same refusals again.
        return Result.success()
    }

    /**
     * The pictures of every saved article whose text is here and whose
     * pictures are not; see SavedImages.
     *
     * Stops at the first sign the network has gone, and forgets the article
     * it was on, so a signal lost halfway is not recorded as that article's
     * pictures being done.
     */
    private suspend fun keepSavedImages(filesDir: File) {
        val metrics = context.resources.displayMetrics
        for (ref in repository.savedArticleRefs()) {
            if (SavedImages.isDone(ref.uuid, filesDir)) continue
            if (!blobFullFile(ref.uuid, filesDir).isFile) continue
            if (!whisperHasNetwork(context)) return
            val html = withContext(Dispatchers.IO) {
                runCatching {
                    blobFullInputStream(ref.uuid, filesDir).bufferedReader().use { it.readText() }
                }.getOrNull()
            } ?: continue
            SavedImages.download(
                itemId = ref.uuid,
                html = html,
                baseUrl = ref.link.orEmpty(),
                leadImageUrl = usableImageUrl(ref.imageUrl),
                widthPx = metrics.widthPixels,
                density = metrics.density,
                filesDir = filesDir,
            )
            if (!whisperHasNetwork(context)) {
                SavedImages.manifest(ref.uuid, filesDir).delete()
                return
            }
        }
    }
}

/**
 * One prefetch, remembered if it fails.
 *
 * A refusal the server means (see isPermanentHttpFailure) is never asked
 * again; anything else - a timeout, a dropped connection, a server error - is
 * tried up to MAX_FULL_TEXT_ATTEMPTS times, FULL_TEXT_RETRY_AFTER_MS apart.
 * Opening the article still fetches it on the spot whatever this says; this
 * only stops the background asking.
 */
private sealed interface Prefetch {
    data object Fetched : Prefetch

    /**
     * The page failed. [record] writes the try down; it is left to the run,
     * which holds it back when no site is answering (NoAnswerStreak).
     * [answered]: a server responded, or the page never needed one, so the
     * failure is the page's own whatever else is happening.
     */
    class Failed(val answered: Boolean, val record: () -> Unit) : Prefetch

    data object Unreached : Prefetch
}

private suspend fun prefetchFullArticle(
    context: Context,
    item: ArticleIdWithLink,
    okHttpClient: OkHttpClient,
    filesDir: File,
    onMinutes: suspend (id: String, minutes: Int) -> Unit,
): Prefetch {
    val (ok, error) = parseFullArticle(item, okHttpClient, filesDir, onMinutes)
    // parseFullArticle catches everything, the worker being stopped included;
    // that is not the page failing, and must not count against it.
    if (error is CancellationException) throw error
    if (ok) return Prefetch.Fetched
    // Nor is a connection that could not be made because Whisper had no
    // network: three of those used to spend an article's three tries in the
    // time it takes to walk out of Wi-Fi range. See countsAgainstSource.
    val code = (error as? HttpStatusException)?.code
    if (!countsAgainstSource(code, whisperHasNetwork(context))) {
        return Prefetch.Unreached
    }
    // The site answered, with something that is no article and will not become one.
    val noArticle = error is ThinExtraction || error is DownloadRefused
    val permanent = item.link.isBlank() || noArticle ||
        (code != null && isPermanentHttpFailure(code))
    val failedAt = System.currentTimeMillis()
    return Prefetch.Failed(
        answered = code != null || item.link.isBlank() || noArticle,
        record = {
            val previous = readAttempts(item.uuid, filesDir) ?: FullTextAttempts.none
            runCatching {
                blobFullFailedFile(item.uuid, filesDir)
                    .writeText(previous.next(failedAt, permanent).encode())
            }
        },
    )
}

private fun readAttempts(uuid: String, filesDir: File): FullTextAttempts? =
    runCatching {
        blobFullFailedFile(uuid, filesDir).takeIf { it.isFile }?.readText()
    }.getOrNull()?.let(FullTextAttempts::decode)

/**
 * What the advance download waits for: Wi-Fi, unless both switches allow
 * mobile data. "Sync on Wi-Fi only" keeps everything off mobile data;
 * [fullTextOnMobile] is the second, narrower question.
 */
fun fullTextNetwork(syncOnlyOnWifi: Boolean, fullTextOnMobile: Boolean): NetworkType =
    if (syncOnlyOnWifi || !fullTextOnMobile) NetworkType.UNMETERED else NetworkType.CONNECTED

/**
 * The client full-article fetches share.
 *
 * One per process rather than one per worker or per call: OkHttp's value is
 * its connection pool, and a client made for a single request throws that away
 * before it can be used.
 */
val fullTextClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .asArticleReader()
        // The same guard the feed client has, and needed here more than there.
        // A feed address is at least something the reader typed or imported;
        // an article link is a string a publisher put in an XML file, and this
        // client fetches every one of them in the background. A hostile - or
        // merely compromised - feed listing <link>http://192.168.1.1/admin</link>
        // would otherwise have the phone reach into its own network and store
        // what came back. A network interceptor rather than a check on the
        // address, because OkHttp follows redirects itself and a public host
        // redirecting inward would walk straight past a check made up front.
        .onlyPublicHttps()
        .connectTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        // The whole request, body included. The read timeout restarts with
        // every byte, so a server sending a page slowly could hold one fetch
        // for as long as it liked: one night a run sat twenty-four minutes
        // and downloaded nothing.
        .callTimeout(FULL_TEXT_CALL_TIMEOUT_S, TimeUnit.SECONDS)
        .build()
}

/** The longest one page download may take, from start to the last byte. */
internal const val FULL_TEXT_CALL_TIMEOUT_S = 60L

suspend fun parseFullArticleIfMissing(
    feedItem: ArticleIdWithLink,
    okHttpClient: OkHttpClient,
    filesDir: File
): Boolean {
    val fullArticleFile = blobFullFile(itemId = feedItem.uuid, filesDir = filesDir)
    return fullArticleFile.isFile || parseFullArticle(
        feedItem = feedItem,
        okHttpClient = okHttpClient,
        filesDir = filesDir
    ).first
}

/** How many reading times an advance download gathers before it writes them down. */
private const val MINUTES_AT_ONCE = 10

/**
 * Writes down how long articles take to read, all in one go: every write has
 * the whole feed loaded again, and an advance download did that fifty times
 * (Szept 1010). A failure here costs only the label.
 */
private suspend fun saveReadingMinutes(minutes: Map<String, Int>) {
    if (minutes.isEmpty()) return
    runCatching { KoinJavaComponent.get<FeedArticleDao>(FeedArticleDao::class.java).setReadingMinutes(minutes) }
}

suspend fun parseFullArticle(
    feedItem: ArticleIdWithLink,
    okHttpClient: OkHttpClient,
    filesDir: File,
    onMinutes: suspend (id: String, minutes: Int) -> Unit = { id, minutes -> saveReadingMinutes(mapOf(id to minutes)) },
): Pair<Boolean, Throwable?> = withContext(Dispatchers.Default) {
    return@withContext try {
        val url = feedItem.link
        Log.d("FeederFullText", "Fetching full page ${feedItem.link}")
        val fetched = okHttpClient.fetchPage(URL(url)) ?: return@withContext false to null

        Log.i("FeederFullText", "Parsing article ${feedItem.link}")
        val feed = runCatching {
            blobFile(feedItem.uuid, filesDir).takeIf { it.isFile }
                ?.let { blobInputStream(feedItem.uuid, filesDir).bufferedReader().use { text -> text.readText() } }
        }.getOrNull().orEmpty()
        val read = readPage(fetched, url, feed)
        val article = read.article
        if (read.html == null) {
            // The reason, for the log: a site's refusal ends in the same empty article.
            // A warning, because a build that ships has no lines below one (proguard-rules.pro). Counts only, no address.
            Log.w("FeederFullText", "Keeping the feed's text: ${read.how}")
            return@withContext false to ThinExtraction()
        }

        // TODO set image on item if none already
        // naiveFindImageLink(article.content)?.let { Parser.unescapeEntities(it, true) }

        Log.d("FeederFullText", "Writing article ${feedItem.link}")
        withContext(Dispatchers.IO) {
            writeBlobFull(feedItem.uuid, filesDir, read.html)
        }
        // Counted now, while the text is in hand, so the feed never has to
        // read a file to say "4 min". A failure here costs only the label.
        runCatching {
            val minutes = ReadingTime.fromPage(article.content.orEmpty())
            if (minutes > 0) onMinutes(feedItem.uuid, minutes)
        }
        // Fetched after all, perhaps from the reader opening it: the record
        // of earlier failures no longer applies.
        withContext(Dispatchers.IO) { blobFullFailedFile(feedItem.uuid, filesDir).delete() }
        true to null
    } catch (e: Throwable) {
        Log.e(
            "FeederFullText",
            // Neither its link nor its id: this ends up in a shared report,
            // and the reason is what the report needs.
            "Failed to get fulltext: ${e.message}",
            e
        )
        false to e
    }
}

/** What the reader gets from a page: [html] to store, or null when the feed's own text is better; [how] says which way, or why. */
internal class PageRead(val article: net.dankito.readability4j.Article, val html: String?, val how: String)

/**
 * Takes the article off a page, for a feed whose own text is [feedHtml].
 *
 * Extraction picks the part of a page with the most text, and on about one
 * page in twenty that is another part: the site's podcasts, its menu, a block
 * of interviews (Szept 1154, 414 pages of 300 feeds). Nothing here knows a site
 * by name. What a page says of itself decides, in its title, its description
 * and its article element.
 */
internal fun readPage(fetched: Page, url: String, feedHtml: String): PageRead {
    val feed = org.jsoup.Jsoup.parse(feedHtml)
    val feedText = feed.text().trim()
    val feedPictures = feed.select("img").size

    // The server never sees what follows the "#", so what it sent is the site's front page.
    if (isScriptAddress(url)) return PageRead(extractArticle(fetched, url).article, null, "an address only the page's script can open")

    // The site's front page, linked by podcasts for want of a page of the episode's own (Hidden Brain).
    if (feedText.length >= STORY_CHARS && isFrontPage(url)) return PageRead(extractArticle(fetched, url).article, null, "the site's front page")

    // The site's other articles, taken for this one: read again without them.
    var how = "page"
    var read = extractArticle(fetched, url)
    if (read.missesParagraphs) {
        val whole = extractArticle(fetched, url, joined = true)
        // About the same thing, too: a paper's newsletters are paragraphs of one kind as well (Canberra Times).
        if (whole.text.length > read.text.length && !whole.isCards && shareOf(aboutWords(whole.about), whole.text) >= RIGHT_PART) {
            read = whole
            how = "page, its paragraphs together"
        }
    }
    val cards = read.isCards
    if (cards) {
        read = extractArticle(fetched, url, cards = false)
        how = "page, cards left out"
    }

    // Another part of the page: the one it marks as its article instead, if that is about the right thing.
    val about = aboutWords(read.about + " " + feedText.take(ABOUT_CHARS))
    var share = shareOf(about, read.text)
    if (share < WRONG_PART) {
        val marked = extractArticle(fetched, url, cards = !cards, marked = about)
        val markedShare = shareOf(about, marked.text)
        if (marked.isMarked && markedShare >= RIGHT_PART) {
            read = marked
            share = markedShare
            how = "page, its marked article"
        }
    }

    // Lists of links, which repeat the headline among them: the part named as the
    // article's text instead (ANSA, Szept 1182).
    if (read.isLinks) {
        val named = extractArticle(fetched, url, cards = !cards, marked = about, named = true)
        if (named.isMarked && !named.isLinks && named.text.length >= STORY_CHARS) {
            read = named
            share = shareOf(about, named.text)
            how = "page, its named article text"
        }
    }

    // A page that yields less than the feed already gave is not the
    // article: an aggregator's page (Techmeme's is a list of links) came
    // back as its timestamp alone, and replaced the feed's own paragraph
    // and picture in the reader. Kept as the feed has it instead.
    val article = read.article
    val chars = read.text.length
    val pictures = article.articleContent?.select("img")?.size ?: 0
    val thin = isThinExtraction(
        chars, feedText.length,
        extractedPictures = pictures,
        feedPictures = feedPictures,
        saysArticle = cards || read.saysArticle,
    ) || cards && chars == 0
    // A menu, or "JavaScript is disabled": short, and about something else entirely.
    // Not after the cards went: what is left may be one free paragraph in words of its own.
    // Or a page that asks for consent or a subscription, which runs to thousands of characters about that.
    val unrelated = !cards && (share < UNRELATED && chars < UNRELATED_CHARS ||
            share < WRONG_PART && CONSENT.findAll(read.text).take(CONSENT_COOKIES).count() == CONSENT_COOKIES)
    // The show's page, which every episode of a podcast links to: it matches its own description, and says nothing the
    // feed does (Sawbones). Of a feed text shorter than that, too few words to say so.
    val otherPage = feedText.length >= STORY_CHARS &&
            shareOf(aboutWords(feedText.take(ABOUT_CHARS)), read.text) < OTHER_PAGE
    if (thin || unrelated || otherPage) {
        val reason = if (thin) "less than the feed" else "about something else"
        return PageRead(
            article, null,
            "$how, $reason (page $chars characters, $pictures pictures; feed ${feedText.length}, $feedPictures; $share % in common)",
        )
    }
    // A feed's pictures without a word, and a page's words without a
    // picture, belong together: the pictures are kept above the text.
    val fromFeed = if (feedText.isEmpty() && feedPictures > 0 && pictures == 0) feedHtml else ""
    return PageRead(article, fromFeed + article.contentWithUtf8Encoding.orEmpty(), how)
}

/**
 * Whether [url] names its article behind the "#", as sites drawn by a script
 * do: `#guide/a-lamp`, `#/post/12`, `#!article`. A place on a page has no slash (Szept 1167).
 */
internal fun isScriptAddress(url: String): Boolean =
    url.substringAfter('#', "").substringBefore(":~:").let { '/' in it || it.startsWith("!") }

/** Whether [url] names a site and nothing on it. */
internal fun isFrontPage(url: String): Boolean =
    runCatching { URL(url) }.getOrNull()?.let { it.path.trim('/').isEmpty() && it.query.isNullOrEmpty() } ?: false

/** Below this share of the words a page describes itself with, its text is looked for elsewhere on it, in per cent. */
private const val WRONG_PART = 25

/** The names pages give the text of their article. */
private const val NAMED_TEXT =
    "[itemprop=articleBody], .article-body, .article__body, .article-content, .entry-content, .post-content, .post-body, .story-body"

/** A story of some length; less could be a caption or a teaser. */
private const val STORY_CHARS = 200

/** What the part marked as the article must have of them, to be taken instead. */
private const val RIGHT_PART = 50

/** Below this, a text shorter than [UNRELATED_CHARS] is not shown at all: long ones are left, a list or a diary may share few words. */
private const val UNRELATED = 10
private const val OTHER_PAGE = 15
private const val UNRELATED_CHARS = 1_500

/**
 * What a page asking for consent repeats: the first word is the same in most
 * languages, iDNES only says its own. And one that sells its subscription:
 * Business News answers questions about it, at length, below its teaser, and
 * Der Spiegel has its offers in the article's place.
 */
private val CONSENT = Regex(
    "cookie|consent|consenso|einwillig|zustimm|toestemming|samtyck|samtykk|souhlas|súhlas|zgod[aęyą]|hozzájárul|consimț|согласи|згод[аиу]|" +
        "subscri|suscri|abonn|\\babos?\\b|abbona|assinatura|prenumer|subskry|předplat",
    RegexOption.IGNORE_CASE,
)
private const val CONSENT_COOKIES = 3

/** As much of the feed's text as says what the article is about. */
private const val ABOUT_CHARS = 300

/** Fewer words than this say too little to judge by. */
private const val ABOUT_WORDS = 6

/** The words of four letters and more; none for writing without spaces between words, which can't be compared so. */
private fun aboutWords(text: String): Set<String> =
    if (text.codePoints().anyMatch { Character.UnicodeScript.of(it) in UNSPACED }) emptySet()
    else Regex("[\\p{L}\\p{M}]{4,}").findAll(text.lowercase()).map { it.value }.toSet()

private val UNSPACED = setOf(
    Character.UnicodeScript.HAN, Character.UnicodeScript.HIRAGANA, Character.UnicodeScript.KATAKANA,
    Character.UnicodeScript.THAI, Character.UnicodeScript.LAO, Character.UnicodeScript.KHMER,
    Character.UnicodeScript.MYANMAR,
)

/** How many of the words [about] an article are in [text], in per cent; 100 when they are too few to say. */
private fun shareOf(about: Set<String>, text: String): Int {
    if (about.size < ABOUT_WORDS) return 100
    val here = aboutWords(text)
    return 100 * about.count { it in here } / about.size
}

/**
 * What was taken off a page. [isCards]: it is the site's other articles.
 * [saysArticle]: the page calls itself one. [about]: its title and
 * description. [isMarked]: it is the part marked as the article.
 */
private class Extraction(
    val article: net.dankito.readability4j.Article,
    val isCards: Boolean,
    val saysArticle: Boolean,
    val about: String,
    val isMarked: Boolean,
    story: List<String>,
) {
    val text: String = article.articleContent?.text().orEmpty().trim()

    /** Whether paragraphs of the page's [story] were left behind; see storyParagraphs. */
    val missesParagraphs: Boolean = story.filter { it.take(PARAGRAPH_START) !in text }.let { left ->
        left.size >= 2
    }

    /** Whether more than half of the text is links. */
    val isLinks: Boolean =
        article.articleContent?.select("a[href]")?.sumOf { it.text().length }.let { (it ?: 0) * 2 > text.length }
}

/**
 * The article on a page, without the cards that link to others when [cards]
 * is false, and with [marked] only from its article or main element: the
 * longest that has half of those words; [named], only from the part whose
 * name says that it is the article's text. [joined]: with the paragraphs of
 * the story set side by side first; see joinParagraphs.
 *
 * Cleaned as a document first: the byline blocks and asides are only
 * recognisable by their class names, which extraction discards. See
 * stripPageChrome. In the page's own encoding; see pageDocument.
 */
private fun extractArticle(fetched: Page, url: String, cards: Boolean = true, marked: Set<String>? = null, named: Boolean = false, joined: Boolean = false): Extraction {
    val page = pageDocument(fetched, url).also(::stripPageChrome)
    val saysArticle = page.selectFirst("meta[property=og:type][content=article]") != null
    val about = page.title() + " " +
            page.select("meta[property=og:title], meta[property=og:description], meta[name=description]")
                .joinToString(" ") { it.attr("content") }
    if (!cards) page.select(CARD_LINKS).remove()
    val part = marked?.let { words ->
        page.select(if (named) NAMED_TEXT else "article, main")
            .filter { named || shareOf(words, it.text()) >= RIGHT_PART }
            .maxByOrNull { part -> part.select("p").sumOf { it.text().length } }
    }
    if (part != null) page.body().html(part.outerHtml())
    val paragraphs = storyParagraphs(page)
    if (joined) joinParagraphs(paragraphs)
    // Read before extraction, which takes the page apart.
    val story = paragraphs.map { it.text() }
    val inCards = page.select(CARD_LINKS).joinToString("\n") { it.text() }
    val strip = pictureStrip(page)
    val article = readability(url, page).parse()
    // Of a page with next to nothing on it the whole document is taken, the browser tab's title included.
    article.articleContent?.select("title")?.remove()
    article.articleContent?.select(KEPT_BOX)?.forEach { it.tagName("div") }
    article.articleContent?.let(::dropRecords)
    article.articleContent?.let(::dropSecondCopies)
    article.articleContent?.let(::spaceSentences)
    article.articleContent?.let { content ->
        if (strip != null && content.select("img").size < STRIP_PICTURES && content.text().length < STRIP_TEXT) content.appendChild(strip)
    }
    return Extraction(article, isMostlyCards(article.articleContent, inCards), saysArticle, about, part != null, story)
}

/**
 * Readability, without the exception that left twelve of 285 feeds with their
 * own short text (Szept 1182): the box it takes for the article may be cleaned
 * away while what stood beside it stays, Quartz's whole story; it then asked
 * the missing box which way its text runs, which nothing here uses.
 */
private fun readability(url: String, page: org.jsoup.nodes.Document): Readability4JExtended {
    val options = ReadabilityOptions()
    val words = RegExUtilExtended()
    val grabber = object : ArticleGrabberExtended(options, words) {
        override fun getTextDirection(topCandidate: org.jsoup.nodes.Element, doc: org.jsoup.nodes.Document) {
            if (topCandidate.parent() != null) super.getTextDirection(topCandidate, doc)
        }
    }
    return Readability4JExtended(url, page, options, words, Preprocessor(words), MetadataParser(words), grabber, PostprocessorExtended())
}

/**
 * The paragraphs that are the page's story: of those with the same name in a
 * box of the same name, the kind that says the most, and what else stands in
 * the box around them all.
 *
 * Extraction weighs each box of paragraphs by itself. The BBC sets every few in
 * a box within a box, and of 49 only the last 13 were taken; Jalopnik lost its
 * first two (Szept 1182). Not those in a link, a comment, a menu or a footer.
 * Nor those the page hides: they may be for subscribers.
 * Nor those of a story further down, in a box with a headed `<article>` and
 * without the headline: Quartz runs its forty latest ones on below each. Nor
 * what follows a second headline of the same kind as the page's own (Index.hu).
 */
private fun storyParagraphs(page: org.jsoup.nodes.Document): List<org.jsoup.nodes.Element> {
    val headed = mutableMapOf<org.jsoup.nodes.Element, Boolean>()
    fun isOfAnother(p: org.jsoup.nodes.Element) = p.parents().takeWhile { it.selectFirst("h1") == null }
        .any { box -> headed.getOrPut(box) { box.selectFirst("article:has(h2, h3)") != null } }
    val all = beforeTheNextHeadline(page)
        .filter { p ->
            p.text().length >= PARAGRAPH_CHARS && p.text().length > p.select("a").sumOf { it.text().length } * 2 &&
                !HIDDEN.containsMatchIn(p.attr("style")) &&
                p.parents().none { it.tagName() in NOT_STORY || HIDDEN.containsMatchIn(it.attr("style")) || COMMENT_NAME.containsMatchIn(it.className() + " " + it.id()) } &&
                !isOfAnother(p)
        }
    // By the first class: the first paragraph of a part may have one more, for its margin (UOL).
    val kind = all.groupBy { it.classNames().firstOrNull() + "|" + it.parent()?.tagName() + "|" + it.parent()?.classNames()?.firstOrNull() }
        .values.maxByOrNull { group -> group.sumOf { it.text().length } }
        ?.takeIf { it.size >= STORY_PARAGRAPHS } ?: return emptyList()
    val around = boxAround(kind) ?: return kind
    return all.filter { around in it.parents() }
}

/** The paragraphs up to the headline of another story: one with the tag and the class of the heading that is in the page's title. */
private fun beforeTheNextHeadline(page: org.jsoup.nodes.Document): List<org.jsoup.nodes.Element> {
    val title = page.title()
    fun isLong(heading: org.jsoup.nodes.Element) = heading.text().trim().length >= HEADLINE_CHARS
    val own = page.body().select("h1, h2, h3").firstOrNull { isLong(it) && it.text().trim() in title }
    // A plain heading may be any part of the text's own.
    if (own == null || own.className().isBlank()) return page.body().select("p")
    var isPast = false
    return page.body().select("${own.tagName()}, p")
        .takeWhile { element ->
            if (element === own) isPast = true
            !(isPast && element.tagName() == own.tagName() && element.className() == own.className() &&
                isLong(element) && element.text() != own.text())
        }
        .filter { it.tagName() == "p" }
}

private fun boxAround(paragraphs: List<org.jsoup.nodes.Element>): org.jsoup.nodes.Element? {
    val held = paragraphs.map { it.parents().toSet() }
    return paragraphs.firstOrNull()?.parents()?.firstOrNull { box -> held.all { box in it } }
}

/** Opens the boxes around the [paragraphs] of a story, up to the one that holds them all. */
private fun joinParagraphs(paragraphs: List<org.jsoup.nodes.Element>) {
    val around = boxAround(paragraphs) ?: return
    paragraphs.flatMap { p -> p.parents().takeWhile { it !== around } }.distinct()
        .filter { it.tagName() in OPENED }
        .forEach { it.unwrap() }
}

private const val HEADLINE_CHARS = 20
private const val PARAGRAPH_CHARS = 80
private const val PARAGRAPH_START = 50
private const val STORY_PARAGRAPHS = 3

private val NOT_STORY = setOf("a", "nav", "footer", "aside", "figure", "blockquote", "form")
private val OPENED = setOf("div", "section", "center", "span", "header")
private val HIDDEN = Regex("(?i)display\\s*:\\s*none")
private val COMMENT_NAME = Regex("(?i)comment|disqus|footer|related|promo|teaser")


/**
 * The pictures of a page that is a drawn story: those set straight below one
 * another in one box, none of them a link. Extraction goes by words, so of a
 * comic of thirty pictures The Oatmeal's reader got the one line above it
 * (Szept 1182). Used only when next to nothing else came off the page.
 */
private fun pictureStrip(page: org.jsoup.nodes.Document): org.jsoup.nodes.Element? =
    page.select("p, div, section").asSequence()
        .map { box -> box to box.children().count { it.tagName() == "img" && it.attr("src").isNotBlank() } }
        .filter { it.second >= STRIP_PICTURES }
        .maxByOrNull { it.second }?.first?.clone()

private const val STRIP_PICTURES = 3
private const val STRIP_TEXT = 200

/**
 * Takes out a block that says word for word what an earlier one said.
 *
 * Some pages carry their article twice, once for a phone and once for a wide
 * screen, and hide one of them by style, which extraction doesn't see: every
 * article of Finance Magnates was there twice in the reader (Szept 1158). Only
 * long blocks: a short one may well be repeated on purpose, as a refrain is.
 * So goes a long paragraph said before: Malaysiakini opens with its first two
 * in a box of their own (Szept 1182).
 */
internal fun dropSecondCopies(content: org.jsoup.nodes.Element) {
    val seen = mutableMapOf<String, org.jsoup.nodes.Element>()
    content.select("div, section, article").forEach { block ->
        if (block !== content && block.parents().none { it === content }) return@forEach // gone with an earlier one
        val text = block.text()
        if (text.length < COPY_CHARS) return@forEach
        val first = seen.getOrPut(text) { block }
        // A block with one child says the same as that child, and is no copy of it.
        if (first !== block && block.parents().none { it === first }) block.remove()
    }
    val said = mutableSetOf<String>()
    content.select("p").forEach { p ->
        val text = p.text()
        if (text.length >= COPIED_PARAGRAPH && p.selectFirst("img") == null && !said.add(text)) p.remove()
    }
}

/**
 * Puts a space between two sentences in boxes of their own within one
 * paragraph, which the site sets below each other by style: Helsingin Sanomat
 * read "surmaa.56-vuotiaan" (Szept 1182).
 */
internal fun spaceSentences(content: org.jsoup.nodes.Element) =
    content.select("span + span").forEach { next ->
        val before = next.previousSibling() as? org.jsoup.nodes.Element ?: return@forEach
        if (SENTENCE_END.containsMatchIn(before.wholeText()) && SENTENCE_START.containsMatchIn(next.wholeText())) next.before(org.jsoup.nodes.TextNode(" "))
    }

private val SENTENCE_END = Regex("[\\p{Ll}\\d)][.!?][\"”’»]?$")
private val SENTENCE_START = Regex("^[\"“”‘«–]?[\\p{Lu}\\d]")

/** From this length, the same words twice are a copy. */
private const val COPY_CHARS = 200
private const val COPIED_PARAGRAPH = 120

/** A link around a heading, a paragraph or a figure: a card for another article. See isMostlyCards. */
private const val CARD_LINKS = "a:has(p, h1, h2, h3, h4, h5, h6, div, figure)"

/** The page gave less than the feed, or nothing at all; see parseFullArticle. */
class ThinExtraction : java.io.IOException("the page gave less than the feed")

/**
 * Whether [extractedChars] from the page is worth less than the [feedChars]
 * the feed already carried. A full article is more than its excerpt; one that
 * is not was extracted from the wrong part of the page. A feed with no text
 * of its own takes whatever the page gives - unless what it has is a
 * picture and the page gave none. xkcd's entry is the comic and nothing
 * else, and its page came out as the site's footer ("best viewed with
 * Netscape Navigator"), which replaced the comic in the reader. A page that
 * calls itself an article ([saysArticle]) is taken at its word: the Irish
 * Independent's feed sends most articles as a picture alone, and each opened
 * without its text (Szept 1153). A comic's page makes no such claim.
 */
internal fun isThinExtraction(
    extractedChars: Int,
    feedChars: Int,
    extractedPictures: Int = 0,
    feedPictures: Int = 0,
    saysArticle: Boolean = false,
): Boolean =
    feedChars > 0 && extractedChars < feedChars ||
        feedChars == 0 && feedPictures > 0 && extractedPictures == 0 && !saysArticle

/**
 * Whether what came off the page is the site's other articles: more than half
 * of its text stands [inCards], the text of the page's own cards.
 *
 * The Irish Independent gives a reader without a subscription one paragraph,
 * and the longest text left on the page is its podcasts: in the reader an
 * article about houses was three of them, underlined from end to end (Szept
 * 1147). Each such card is one link around a picture, a heading and a
 * paragraph, which no writing has; a page of recommended links, each a few
 * words in a sentence or a list, stays. Compared as text and not looked for as
 * links, because extraction also takes the inside of a single card and leaves
 * its link behind (Szept 1152).
 *
 * On 166 article pages from the feed library the most was 25 %; the four faulty ones had 100 %.
 */
internal fun isMostlyCards(content: org.jsoup.nodes.Element?, inCards: String): Boolean {
    if (content == null || inCards.isBlank()) return false
    var all = 0
    var cards = 0
    content.traverse { node, _ ->
        val text = (node as? org.jsoup.nodes.TextNode)?.text()?.trim().orEmpty()
        all += text.length
        if (text.isNotEmpty() && text in inCards) cards += text.length
    }
    return cards > all / 2
}
