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

import android.content.Context
import androidx.core.content.edit
import com.saulhdev.feeder.data.db.models.MappedArticle

/**
 * Changes made in Whisper that the server has not been told about yet.
 *
 * Reads, unreads, saves and unsaves, by local article id. Collected as they
 * happen and sent at the next sync, so a change made with no connection is
 * not lost, and one undone before the sync cancels out rather than going out
 * twice.
 *
 * The opposite change replaces the first: reading and then undoing leaves
 * nothing to send, which is what the reader did.
 */
data class Outbox(
    val read: Set<String> = emptySet(),
    val unread: Set<String> = emptySet(),
    val star: Set<String> = emptySet(),
    val unstar: Set<String> = emptySet(),
) {
    fun withRead(ids: Collection<String>, read: Boolean): Outbox =
        if (read) copy(read = this.read + ids, unread = unread - ids.toSet())
        else copy(read = this.read - ids.toSet(), unread = unread + ids)

    fun withStar(id: String, starred: Boolean): Outbox =
        if (starred) copy(star = star + id, unstar = unstar - id)
        else copy(star = star - id, unstar = unstar + id)

    /** Everything waiting, by local id. */
    val pending: Set<String> get() = read + unread + star + unstar

    val isEmpty: Boolean get() = pending.isEmpty()

    /** Only the changes to the articles in [ids]. */
    fun only(ids: Set<String>): Outbox = Outbox(
        read = read intersect ids,
        unread = unread intersect ids,
        star = star intersect ids,
        unstar = unstar intersect ids,
    )

    /** What is left once [sent] has gone out. */
    fun without(sent: Outbox): Outbox = Outbox(
        read = read - sent.read,
        unread = unread - sent.unread,
        star = star - sent.star,
        unstar = unstar - sent.unstar,
    )
}

/**
 * Which feeds to subscribe, unsubscribe and add, from the two lists and what
 * was known the last time they were compared.
 *
 * Keys are normalised feed addresses. The two memories are what make this a
 * sync rather than a copy:
 *
 * - [lastLocal]: Whisper's feeds at the end of the last sync. A feed the
 *   server has and Whisper does not was either removed here since, and goes
 *   from the server too, or is new on the server, and comes here.
 * - [everOnServer]: every feed the server has been seen with. A feed Whisper
 *   has and the server does not was either removed on the server, and is left
 *   alone here - removals from the server are never applied, because a partial
 *   answer or the wrong account would take somebody's feeds - or is new here,
 *   and goes to the server.
 *
 * The first sync has no memory, so everything each side lacks goes across:
 * signing in on a phone that already has a hundred feeds puts them on the
 * server, with no OPML file to carry by hand.
 */
data class SubscriptionPlan(
    val subscribe: Set<String>,
    val unsubscribe: Set<String>,
    val addLocal: Set<String>,
)

fun planSubscriptions(
    local: Set<String>,
    server: Set<String>,
    lastLocal: Set<String>,
    everOnServer: Set<String>,
): SubscriptionPlan = SubscriptionPlan(
    subscribe = (local - server) - everOnServer,
    unsubscribe = (server - local) intersect lastLocal,
    addLocal = (server - local) - lastLocal,
)

/**
 * Which server feed is which Whisper feed, when their addresses differ.
 *
 * A server keeps a feed under the address it settled on - after redirects,
 * with its own idea of the canonical form - and that is often not the one
 * Whisper was given. Compared by address alone, the first sync against a
 * server that already had the reader's feeds took 29 of them for new ones on
 * each side: copied down to Whisper, and sent up to the server, twice over.
 *
 * So, in order: the same address; a pairing remembered from an earlier sync
 * ([aliases]); then the same title, one to one, which is what both sides take
 * from the feed itself, where the two are of [sameSite] as well: two blogs
 * that are both called "Blog" are not one feed (Szept 997). A pairing found by title is returned in
 * [FeedMatch.newAliases] to be remembered, so a rename later does not undo it.
 * When several feeds share a title - a paper's sections are often all called
 * "The Guardian" - the one whose address ends the most alike is taken.
 *
 * One left over that was paired with a feed since [removed] here goes by that
 * feed's address still, or its removal would never reach the server and the
 * next sync would bring it back under the server's address (Szept 1063).
 *
 * What is left is new on its side. A feed is never left out for having the
 * same title as one already matched: that held back a second Guardian feed
 * from the server as a supposed copy, when it was a different section. Real
 * copies are for "Subscribed twice" to find, and removing one here then
 * removes it from the server too.
 *
 * @param local Whisper's feeds, key to title.
 * @param server the server's feeds, key to title.
 * @param removed the feeds Whisper had at the last sync and has no longer.
 */
data class FeedMatch(
    /** Each server feed's key, as the key it is here: its own when it is new. */
    val serverAs: Map<String, String>,
    val newAliases: Map<String, String>,
)

fun matchFeeds(
    local: Map<String, String>,
    server: Map<String, String>,
    aliases: Map<String, String>,
    removed: Set<String> = emptySet(),
    sameSite: (local: String, server: String) -> Boolean = { _, _ -> true },
): FeedMatch {
    val serverAs = LinkedHashMap<String, String>()
    val claimed = HashSet<String>()
    server.keys.sorted().forEach { s ->
        if (s in local) {
            serverAs[s] = s
            claimed += s
        }
    }
    server.keys.sorted().filter { it !in serverAs }.forEach { s ->
        val k = aliases[s]
        if (k != null && k in local && k !in claimed) {
            serverAs[s] = k
            claimed += k
        }
    }
    val newAliases = LinkedHashMap<String, String>()
    val byTitle = local.keys.sorted().groupBy { titleKey(local.getValue(it)) }
    server.keys.sorted().filter { it !in serverAs }.forEach { s ->
        val t = titleKey(server.getValue(s))
        if (t.isEmpty()) return@forEach
        val pick = byTitle[t].orEmpty().filter { it !in claimed && sameSite(it, s) }
            .maxByOrNull { commonSuffixLength(it, s) } ?: return@forEach
        serverAs[s] = pick
        claimed += pick
        newAliases[s] = pick
    }
    server.keys.sorted().filter { it !in serverAs }.forEach { s ->
        val k = aliases[s]
        serverAs[s] = if (k != null && k in removed && k !in server && claimed.add(k)) k else s
    }
    return FeedMatch(serverAs, newAliases)
}

private fun commonSuffixLength(a: String, b: String): Int {
    var n = 0
    while (n < a.length && n < b.length && a[a.length - 1 - n] == b[b.length - 1 - n]) n++
    return n
}

/** A title as both sides would agree on it: case, spacing and trailing marks aside. */
fun titleKey(title: String): String =
    title.trim().lowercase().replace(Regex("\\s+"), " ").trimEnd('.', ':', '-', '|', ' ')

/**
 * What the memories become once a plan has been carried out.
 *
 * A feed that left Whisper is forgotten as having been on the server, so that
 * adding it back later sends it again rather than being taken for one the
 * server dropped. One whose removal from the server did not go through is
 * still remembered as Whisper's, so the removal is tried again next time
 * rather than the feed being taken for new on the server and added back.
 */
fun rememberAfter(
    plan: SubscriptionPlan,
    local: Set<String>,
    server: Set<String>,
    lastLocal: Set<String>,
    everOnServer: Set<String>,
    subscribed: Set<String>,
    unsubscribed: Set<String>,
): Pair<Set<String>, Set<String>> {
    val nowLocal = local + plan.addLocal + (plan.unsubscribe - unsubscribed)
    val leftLocally = lastLocal - local - (plan.unsubscribe - unsubscribed)
    val ever = (everOnServer + server + subscribed) - unsubscribed - leftLocally
    return nowLocal to ever
}

/**
 * One feed's categories after a sync: what Whisper should hold, what to add
 * and remove on the server, and what both sides agree on.
 */
data class FolderPlan(
    /** Whisper's categories from here on, or null to leave them as they are. */
    val local: List<String>?,
    val addOnServer: Set<String>,
    val removeOnServer: Set<String>,
    /** What both sides hold once the plan is carried out. */
    val agreed: Set<String>,
)

/**
 * Which side's categories win for a feed both sides have.
 *
 * Only the server's used to count, and a category changed on the phone was
 * never sent, so the next sync put the old one back (review 59: a feed moved
 * from Test to Tech three times was in Test again a day later). With what both
 * held at the last sync remembered as [last], whichever side changed since
 * wins, and the phone wins when both did: it is the change made in front of
 * the reader. A feed seen for the first time takes the server's, as before,
 * unless the server has none to give, when the phone's are sent instead.
 * Categories are compared as sets, ignoring case and spacing, so a server that
 * spells or orders them its own way is not taken for a change.
 */
fun planFolders(local: List<String>, server: List<String>, last: Set<String>?): FolderPlan {
    fun key(names: Collection<String>) = names.map { it.trim().lowercase() }.toSet()
    val localKey = key(local)
    val serverKey = key(server)
    fun push(): FolderPlan = FolderPlan(
        local = null,
        addOnServer = local.filter { it.trim().lowercase() !in serverKey }.toSet(),
        removeOnServer = server.filter { it.trim().lowercase() !in localKey }.toSet(),
        agreed = localKey,
    )
    fun pull(): FolderPlan = FolderPlan(server, emptySet(), emptySet(), serverKey)
    return when {
        localKey == serverKey -> FolderPlan(null, emptySet(), emptySet(), localKey)
        last == null -> if (serverKey.isEmpty()) push() else pull()
        localKey != last -> push()
        else -> pull()
    }
}

/** What the server's unread list says about the articles here; see [readChanges]. */
data class ReadChanges(
    /** Unread here and not in the list: read there, or no longer there at all. See [readThere]. */
    val missing: List<MappedArticle>,
    /** Read here and unread there, to mark unread. */
    val toUnread: List<String>,
)

/**
 * What the server's unread list changes here.
 *
 * Over articles the server has claimed only, and never one still waiting in
 * the outbox, nor one already known to be [gone] from the server. "Missing"
 * only from a [complete] list; see GoogleReaderService.pullReadState.
 */
fun readChanges(
    mapped: List<MappedArticle>,
    serverUnread: Set<String>,
    complete: Boolean,
    waiting: Set<String>,
    gone: Set<String> = emptySet(),
): ReadChanges {
    val settled = mapped.filter { it.uuid !in waiting }
    return ReadChanges(
        missing = if (!complete) emptyList()
        else settled.filter { it.readAt == 0L && it.remoteId !in serverUnread && it.remoteId !in gone },
        toUnread = settled.filter { it.readAt != 0L && it.remoteId in serverUnread }.map { it.uuid },
    )
}

/**
 * Which of the articles [missing] from the server's list of unread it has as
 * read, going by [listed], its list of read ones.
 *
 * A server throws articles away, unread ones too: FreshRSS keeps a set number
 * a feed. Such a one is missing as well, and used to be marked read here
 * without anyone having seen it (Szept 997).
 *
 * [listed] is null for a server that can't give that list. Missing then means
 * read, as it always did, except when nothing at all is unread there: that is
 * as likely a server that answered oddly.
 */
fun readThere(missing: List<MappedArticle>, listed: Set<String>?, nothingUnread: Boolean): List<MappedArticle> = when {
    listed != null -> missing.filter { it.remoteId in listed }
    nothingUnread -> emptyList()
    else -> missing
}

/**
 * The account's sync state on this phone: the outbox, the two subscription
 * memories and when articles were last matched to the server's.
 *
 * Cleared on signing in and out, so one account's memory never decides what
 * happens to another's feeds. All but the pairs of addresses, see [clear].
 */
object GoogleReaderState {
    private const val FILE = "greader_state"
    private const val READ = "read"
    private const val UNREAD = "unread"
    private const val STAR = "star"
    private const val UNSTAR = "unstar"
    private const val LAST_LOCAL = "last_local"
    private const val EVER_ON_SERVER = "ever_on_server"
    private const val MAPPED_AT = "mapped_at"
    private const val SAVES_REQUEUED = "saves_requeued_v1"
    private const val ALIASES = "aliases"
    private const val NOT_ON_SERVER = "not_on_server_v2"
    private const val REFUSED = "refused"
    private const val SAVE_LOOKUPS = "save_lookups"
    private const val STARS_UNPLACED = "stars_unplaced"
    private const val FOLDERS = "folders_v1"
    private const val RECENT_ASKS = "recent_asks"
    private const val LATE_FROM = "late_from"
    private const val SERVER_FILLED = "server_filled"
    private const val SERVER_READ_SINCE = "server_read_since"
    private const val SERVER_READ_RESUME = "server_read_resume"
    private const val LISTS_READ = "lists_read"
    private const val CAUGHT_UP = "caught_up"
    private const val SERVER_READ_DAYS = "server_read_days"
    private const val SERVER_READ_WORDS = "server_read_words"

    /**
     * What the server ids that articles here carry are worth. A file of its
     * own: the list of those gone can be long, and the one above is written
     * with every article read; and whose they are outlives a sign-out.
     */
    private const val IDS_FILE = "greader_ids"
    private const val GONE = "gone"
    private const val READ_HERE = "read_here"

    /** More than this were not read here since the last sync. */
    private const val READ_HERE_KEPT = 5_000
    private const val IDS_OF = "ids_of"

    private val lock = Any()

    fun outbox(context: Context): Outbox = with(prefs(context)) {
        Outbox(
            read = getStringSet(READ, null).orEmpty().toSet(),
            unread = getStringSet(UNREAD, null).orEmpty().toSet(),
            star = getStringSet(STAR, null).orEmpty().toSet(),
            unstar = getStringSet(UNSTAR, null).orEmpty().toSet(),
        )
    }

    fun updateOutbox(context: Context, change: (Outbox) -> Outbox) {
        runCatching {
            synchronized(lock) {
                val next = change(outbox(context))
                prefs(context).edit {
                    putStringSet(READ, next.read)
                    putStringSet(UNREAD, next.unread)
                    putStringSet(STAR, next.star)
                    putStringSet(UNSTAR, next.unstar)
                }
            }
        }
    }

    fun lastLocal(context: Context): Set<String> =
        prefs(context).getStringSet(LAST_LOCAL, null).orEmpty().toSet()

    fun everOnServer(context: Context): Set<String> =
        prefs(context).getStringSet(EVER_ON_SERVER, null).orEmpty().toSet()

    fun rememberSubscriptions(context: Context, lastLocal: Set<String>, everOnServer: Set<String>) {
        prefs(context).edit {
            putStringSet(LAST_LOCAL, lastLocal)
            putStringSet(EVER_ON_SERVER, everOnServer)
        }
    }

    /** How often each held save has been looked for; see [planSaveLookups]. */
    fun saveLookups(context: Context): Map<String, SaveLookup> =
        prefs(context).getStringSet(SAVE_LOOKUPS, null).orEmpty().mapNotNull { entry ->
            val parts = entry.split('\t')
            val tries = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
            val at = parts.getOrNull(2)?.toLongOrNull() ?: return@mapNotNull null
            parts[0] to SaveLookup(tries, at)
        }.toMap()

    fun setSaveLookups(context: Context, lookups: Map<String, SaveLookup>) {
        prefs(context).edit {
            putStringSet(SAVE_LOOKUPS, lookups.mapTo(HashSet()) { (id, l) -> "$id\t${l.tries}\t${l.lastAt}" })
        }
    }

    /** When each stream was last asked by the targeted match; see askAgain. */
    fun recentAsks(context: Context): Map<String, Long> =
        prefs(context).getStringSet(RECENT_ASKS, null).orEmpty().mapNotNull { entry ->
            val at = entry.substringAfterLast('\t').toLongOrNull() ?: return@mapNotNull null
            entry.substringBeforeLast('\t') to at
        }.toMap()

    fun setRecentAsks(context: Context, asks: Map<String, Long>) {
        prefs(context).edit { putStringSet(RECENT_ASKS, asks.mapTo(HashSet()) { (stream, at) -> "$stream\t$at" }) }
    }

    /** From when each stream that has gone quiet is late, in milliseconds; see [lateFrom]. */
    fun lateFrom(context: Context): Map<String, Long> =
        prefs(context).getStringSet(LATE_FROM, null).orEmpty().mapNotNull { entry ->
            val at = entry.substringAfterLast('\t').toLongOrNull() ?: return@mapNotNull null
            entry.substringBeforeLast('\t') to at
        }.toMap()

    fun setLateFrom(context: Context, late: Map<String, Long>) {
        if (late != lateFrom(context)) prefs(context).edit {
            putStringSet(LATE_FROM, late.mapTo(HashSet()) { (stream, at) -> "$stream\t$at" })
        }
    }

    /** Saved items the server has that were looked up and not found here; see [starsToLookUp]. */
    fun starsUnplaced(context: Context): Set<String> =
        prefs(context).getStringSet(STARS_UNPLACED, null).orEmpty().toSet()

    fun setStarsUnplaced(context: Context, ids: Set<String>) {
        prefs(context).edit { putStringSet(STARS_UNPLACED, ids) }
    }

    /**
     * The feeds whose articles came from the server at the last sync, by id
     * (Szept 716), for the list of feeds that stopped working to say so.
     */
    fun serverFilled(context: Context): Set<Long> =
        prefs(context).getStringSet(SERVER_FILLED, null).orEmpty().mapNotNullTo(HashSet()) { it.toLongOrNull() }

    fun setServerFilled(context: Context, ids: Set<Long>) {
        prefs(context).edit { putStringSet(SERVER_FILLED, ids.mapTo(HashSet()) { it.toString() }) }
    }

    /**
     * How far the reading list has been read from the server, in milliseconds
     * (Szept 837): the next read starts a little before it. 0 before the first.
     */
    fun serverReadSince(context: Context): Long = prefs(context).getLong(SERVER_READ_SINCE, 0L)

    /** A read reached the end: [at] is where the next one starts from. */
    fun setServerReadDone(context: Context, at: Long) {
        prefs(context).edit { putLong(SERVER_READ_SINCE, at); remove(SERVER_READ_RESUME) }
    }

    /**
     * How far a read not finished yet has got (Szept 966), noted as it goes,
     * so one that is cut off goes on from there. 0 when the last one finished.
     */
    fun serverReadResume(context: Context): Long = prefs(context).getLong(SERVER_READ_RESUME, 0L)

    fun setServerReadResume(context: Context, at: Long) {
        prefs(context).edit { putLong(SERVER_READ_RESUME, at) }
    }

    /**
     * The feeds whose articles have all been read from the server, by id: once
     * whole, and every read since. Null before that was first noted. One the
     * server carries and that isn't among them was switched off for a while,
     * or emptied here, and what is new is not all it lacks (Szept 998).
     */
    fun caughtUp(context: Context): Set<Long>? =
        prefs(context).getStringSet(CAUGHT_UP, null)?.mapNotNullTo(HashSet()) { it.toLongOrNull() }

    fun setCaughtUp(context: Context, ids: Set<Long>) {
        if (ids != caughtUp(context)) prefs(context).edit { putStringSet(CAUGHT_UP, ids.mapTo(HashSet()) { it.toString() }) }
    }

    /** These feeds were emptied here. */
    fun emptied(context: Context, ids: Collection<Long>) {
        caughtUp(context)?.let { setCaughtUp(context, it - ids.toSet()) }
    }

    /**
     * Notes what a read from the server keeps: the sync range and the blocked
     * words. When that is more than the last one kept, what it left out is
     * read again, from the start of the range.
     */
    fun readsKeep(context: Context, days: Int, blockedWords: Set<String>) {
        val prefs = prefs(context)
        val words = blockedWords.mapTo(HashSet()) { it.lowercase().trim() }
        val daysBefore = prefs.getInt(SERVER_READ_DAYS, days)
        val wordsBefore = prefs.getStringSet(SERVER_READ_WORDS, null)?.toSet() ?: words
        if (daysBefore == days && wordsBefore == words && prefs.contains(SERVER_READ_DAYS)) return
        prefs.edit {
            putInt(SERVER_READ_DAYS, days)
            putStringSet(SERVER_READ_WORDS, words)
            if (days > daysBefore || (wordsBefore - words).isNotEmpty()) {
                remove(SERVER_READ_SINCE)
                remove(SERVER_READ_RESUME)
            }
        }
    }

    /**
     * Whether this server has ever given a list of read articles. One that has
     * means it when the list is empty; from another, that may only be how it
     * answers a list it doesn't know.
     */
    fun listsRead(context: Context): Boolean = prefs(context).getBoolean(LISTS_READ, false)

    fun setListsRead(context: Context) {
        if (!listsRead(context)) prefs(context).edit { putBoolean(LISTS_READ, true) }
    }

    /** Articles unread here that the server has thrown away, by its ids, so it isn't asked again. See [readThere]. */
    fun gone(context: Context): Set<String> = idsPrefs(context).getStringSet(GONE, null).orEmpty().toSet()

    fun setGone(context: Context, ids: Set<String>) {
        if (ids != gone(context)) idsPrefs(context).edit { putStringSet(GONE, ids) }
    }

    /**
     * Articles read here and then thrown away, by the server's id: when they
     * come back as read on the server, they weren't read there first, and are
     * not hidden for it. See Article.readOnServerFirst (Szept 1042).
     */
    fun readHere(context: Context): Set<String> = idsPrefs(context).getStringSet(READ_HERE, null).orEmpty().toSet()

    /** These are about to be thrown away. The newest are kept; the server's ids go up with time. */
    fun addReadHere(context: Context, ids: Collection<String>) = synchronized(lock) {
        val all = (readHere(context) + ids).sortedWith(compareBy({ it.length }, { it })).takeLast(READ_HERE_KEPT)
        idsPrefs(context).edit { putStringSet(READ_HERE, all.toSet()) }
    }

    /** These are back. */
    fun removeReadHere(context: Context, ids: Set<String>) = synchronized(lock) {
        val left = readHere(context) - ids
        idsPrefs(context).edit { if (left.isEmpty()) remove(READ_HERE) else putStringSet(READ_HERE, left) }
    }

    /**
     * Whose ids the articles here carry, by SyncAccount.mark, or null when
     * that was never noted. Kept when signing out: signed in to the same
     * account again, they are still the right ones.
     */
    fun idsOf(context: Context): Int? =
        idsPrefs(context).let { if (it.contains(IDS_OF)) it.getInt(IDS_OF, 0) else null }

    fun setIdsOf(context: Context, mark: Int) {
        idsPrefs(context).edit { putInt(IDS_OF, mark) }
    }

    /** Each feed's categories as both sides held them at the last sync. See planFolders. */
    fun folders(context: Context): Map<String, Set<String>> =
        prefs(context).getStringSet(FOLDERS, null).orEmpty().mapNotNull { entry ->
            val tab = entry.indexOf('\t')
            if (tab <= 0) null
            else entry.substring(0, tab) to entry.substring(tab + 1).split('\n').filter(String::isNotEmpty).toSet()
        }.toMap()

    fun setFolders(context: Context, folders: Map<String, Set<String>>) {
        prefs(context).edit {
            putStringSet(FOLDERS, folders.mapTo(HashSet()) { (k, names) -> "$k\t${names.joinToString("\n")}" })
        }
    }

    /** Server feed key to Whisper feed key, for pairs whose addresses differ. See matchFeeds. */
    fun aliases(context: Context): Map<String, String> =
        prefs(context).getStringSet(ALIASES, null).orEmpty().mapNotNull { entry ->
            val tab = entry.indexOf('\t')
            if (tab <= 0) null else entry.substring(0, tab) to entry.substring(tab + 1)
        }.toMap()

    fun setAliases(context: Context, aliases: Map<String, String>) {
        prefs(context).edit { putStringSet(ALIASES, aliases.mapTo(HashSet()) { (s, k) -> "$s\t$k" }) }
    }

    /**
     * Whisper's feeds the server did not have at the last sync, for the
     * account screen and the report. Titles and Whisper's own row ids, never
     * addresses: the id is what lets the account screen remove one here.
     */
    fun notOnServer(context: Context): List<MissingFeed> =
        prefs(context).getStringSet(NOT_ON_SERVER, null).orEmpty().mapNotNull { entry ->
            val parts = entry.split('\t')
            val kind = parts.getOrNull(1)?.let { k -> MissingKind.entries.firstOrNull { it.name == k } }
                ?: return@mapNotNull null
            MissingFeed(
                parts[0], kind, parts.getOrNull(2)?.toIntOrNull() ?: 0,
                feedId = parts.getOrNull(3)?.toLongOrNull() ?: 0L,
            )
        }.sortedBy { it.title.lowercase() }

    fun setNotOnServer(context: Context, feeds: List<MissingFeed>) {
        prefs(context).edit {
            putStringSet(NOT_ON_SERVER, feeds.mapTo(HashSet()) { "${it.title}\t${it.kind.name}\t${it.status}\t${it.feedId}" })
        }
    }

    /** Feeds the server refused, by key: when, and with what status. */
    fun refusals(context: Context): Map<String, Refusal> =
        prefs(context).getStringSet(REFUSED, null).orEmpty().mapNotNull { entry ->
            val parts = entry.split('\t')
            val at = parts.getOrNull(1)?.toLongOrNull() ?: return@mapNotNull null
            parts[0] to Refusal(at, parts.getOrNull(2)?.toIntOrNull() ?: 0)
        }.toMap()

    fun setRefusals(context: Context, refusals: Map<String, Refusal>) {
        prefs(context).edit {
            putStringSet(REFUSED, refusals.mapTo(HashSet()) { (key, r) -> "$key\t${r.at}\t${r.status}" })
        }
    }

    /** When articles were last matched to the server's, or 0 for never. */
    fun mappedAt(context: Context): Long = prefs(context).getLong(MAPPED_AT, 0L)

    /**
     * Whether every save here has been queued for the server once.
     *
     * Saves of articles the server had not matched used to be let go
     * unsent, so a device could hold saves the server never heard of. Queued
     * once, after the fix, to send what was lost; after that each save is
     * queued as it is made.
     */
    fun savesRequeued(context: Context): Boolean = prefs(context).getBoolean(SAVES_REQUEUED, false)

    fun setSavesRequeued(context: Context) {
        prefs(context).edit { putBoolean(SAVES_REQUEUED, true) }
    }

    fun setMappedAt(context: Context, at: Long) {
        prefs(context).edit { putLong(MAPPED_AT, at) }
    }

    /**
     * Forgets the account's state, but not [aliases]: that two addresses are
     * one feed is as true for the next account. Forgotten, signing out and in
     * again subscribed a feed twice when its addresses are of different sites
     * (Szept 1063).
     */
    fun clear(context: Context) {
        runCatching {
            synchronized(lock) {
                val same = prefs(context).getStringSet(ALIASES, null)?.toSet()
                prefs(context).edit { clear(); if (same != null) putStringSet(ALIASES, same) }
            }
        }
        idsPrefs(context).edit { remove(GONE).remove(READ_HERE) }
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private fun idsPrefs(context: Context) =
        context.applicationContext.getSharedPreferences(IDS_FILE, Context.MODE_PRIVATE)
}

/**
 * Saves and unsaves to hold for the next sync rather than let go.
 *
 * Those of articles the server has not matched yet, but whose feed it has:
 * it may not have fetched the article yet, or it is older than matching
 * reaches, and either can change. A save of an article from a feed the server
 * does not carry has nowhere to go, and is let go as before.
 */
fun savesToKeep(outbox: Outbox, mapped: Set<String>, feedOnServer: Set<String>): Set<String> =
    (outbox.star + outbox.unstar).filterTo(HashSet()) { it !in mapped && it in feedOnServer }

/**
 * The saved items worth asking the server about: saved there, not matched to
 * an article here, and not already asked about and not found.
 */
fun starsToLookUp(starred: Set<String>, known: Set<String>, unplaced: Set<String>): List<String> =
    starred.filter { it !in known && it !in unplaced }

/**
 * Which saved items stay remembered as not found here: the ones asked about
 * this time and still unmatched, and the ones remembered before, while they
 * are still saved on the server. An unsave there forgets it.
 */
fun starsUnplacedAfter(
    starred: Set<String>,
    before: Set<String>,
    lookedUp: Collection<String>,
    known: Set<String>,
): Set<String> = (before + lookedUp).filterTo(HashSet()) { it in starred && it !in known }

/** How many times a held save has been looked for on the server, and when last. */
data class SaveLookup(val tries: Int, val lastAt: Long)

/**
 * The most times a held save is looked for, and the wait before each try
 * after the first: an hour, three, six, twelve. About a day in all, which
 * covers a server that has not fetched the article yet; an article it has
 * already purged will never be found, and was looked for, a thousand items
 * of its feed at a time, on every sync for ever.
 */
const val SAVE_LOOKUP_TRIES = 5
private val SAVE_LOOKUP_WAIT_H = longArrayOf(1, 3, 6, 12)

/** Whether a held save is due another look now. */
fun saveLookupDue(record: SaveLookup?, now: Long): Boolean {
    if (record == null || record.tries == 0) return true
    val waitH = SAVE_LOOKUP_WAIT_H.getOrElse(record.tries - 1) { SAVE_LOOKUP_WAIT_H.last() }
    return now - record.lastAt >= waitH * 60 * 60 * 1000
}

/**
 * The saves held after a sync's lookup, what their records become, and the
 * ones that have had all their tries and are let go.
 *
 * @param held the saves still unmatched, from a feed the server carries.
 * @param looked which of them were looked for this time.
 */
data class SaveLookupsAfter(
    val keep: Set<String>,
    val records: Map<String, SaveLookup>,
    val givenUp: Set<String>,
)

fun planSaveLookups(
    held: Set<String>,
    looked: Set<String>,
    before: Map<String, SaveLookup>,
    now: Long,
): SaveLookupsAfter {
    val records = held.associateWith { id ->
        val old = before[id]
        if (id in looked) SaveLookup((old?.tries ?: 0) + 1, now) else old ?: SaveLookup(0, now)
    }
    val givenUp = records.filterValues { it.tries >= SAVE_LOOKUP_TRIES }.keys
    return SaveLookupsAfter(keep = held - givenUp, records = records - givenUp, givenUp = givenUp)
}

/** Why one of Whisper's feeds is not on the server. */
enum class MissingKind {
    /** Sent, and the server would not take it: usually the site blocks the server. */
    REFUSED,

    /** The server had it and dropped it; kept here, because removals there are never applied. */
    REMOVED_THERE,

    /** Not sent: the server gave no permission to change anything. */
    NO_WRITE,
}

data class MissingFeed(
    val title: String,
    val kind: MissingKind,
    val status: Int = 0,
    /** Whisper's id for the feed; 0 when written by a version that kept titles only. */
    val feedId: Long = 0L,
)

/**
 * Feeds removed on the server that the account screen may offer to remove
 * here too (GitHub #14).
 *
 * Never applied by a sync: a partial answer or the wrong account would take
 * somebody's feeds. So the reader is asked, feed by feed, and only when the
 * last sync's server answered with at least one feed: an empty answer makes
 * every feed look removed, and offering the lot would invite exactly that
 * loss. A sign-in clears what was known, so a different account never shows
 * the last one's feeds as removed. Entries from before ids were kept are
 * left out until the next sync writes them again.
 */
fun removableHere(notOnServer: List<MissingFeed>, serverFeeds: Int): List<MissingFeed> =
    if (serverFeeds <= 0) emptyList()
    else notOnServer.filter { it.kind == MissingKind.REMOVED_THERE && it.feedId > 0L }

/** The last time the server refused a feed, and what it answered. */
data class Refusal(val at: Long, val status: Int)

/**
 * A week between tries at a feed the server refused.
 *
 * FreshRSS refuses a feed its server cannot fetch - most often a site that
 * blocks servers, and that answers the same way tomorrow. Asked on every sync,
 * four such feeds were four failing fetches for the server each time, with
 * the phone's copy of each working the whole while.
 */
const val REFUSED_RETRY_MS = 7 * 24 * 60 * 60_000L

/**
 * Whether to offer the server a feed again. Always when the reader asked,
 * with Sync now - that is how a fix on the server gets tried - and otherwise
 * once the week is up.
 */
fun refusedDueForRetry(last: Refusal?, nowMs: Long, asked: Boolean): Boolean =
    asked || last == null || nowMs - last.at >= REFUSED_RETRY_MS
