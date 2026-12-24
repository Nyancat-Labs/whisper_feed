/*
 * This file is part of Whisper
 * Copyright (c) 2026   Whisper contributors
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
 */
package com.saulhdev.feeder.manager.sync.greader

import com.saulhdev.feeder.data.db.models.Feed
import com.saulhdev.feeder.data.entity.Attachment
import com.saulhdev.feeder.data.entity.Author
import com.saulhdev.feeder.data.entity.Item
import com.saulhdev.feeder.data.entity.JsonFeed
import com.saulhdev.feeder.data.entity.guid
import com.saulhdev.feeder.utils.HtmlToPlainTextConverter
import com.saulhdev.feeder.utils.naiveFindImageLink
import com.saulhdev.feeder.utils.withoutMarkup
import com.squareup.moshi.JsonClass
import org.jsoup.Jsoup
import java.time.Instant

/**
 * A feed's articles as the sync server holds them, for the feeds the phone
 * cannot fetch itself (Szept 716, GitHub #33, with #23 / Szept 545).
 *
 * Whisper fetches every feed itself, over https only. A feed that FreshRSS
 * reads and the phone can't - plain http only, a scraped page, a login kept
 * on the server, an address on the server's own network - used to bring its
 * name into Whisper and nothing else. The owner chose (11 December 2026) to
 * read such a feed's articles from the server rather than let the phone use
 * plain http: the phone stays https-only.
 *
 * Its own reply type rather than more fields on [StreamItem]: the matching
 * reads up to a thousand items a page and wants only ids and links, and
 * article text in that type would be held for every one of them.
 */
@JsonClass(generateAdapter = true)
data class ServerArticlePage(
    val items: List<ServerArticle> = emptyList(),
    val continuation: String? = null,
)

@JsonClass(generateAdapter = true)
data class ServerArticle(
    val id: String = "",
    val title: String? = null,
    /** Seconds since 1970, when the publisher dated it. */
    val published: Long? = null,
    val crawlTimeMsec: String? = null,
    val canonical: List<StreamLink> = emptyList(),
    val alternate: List<StreamLink> = emptyList(),
    /** FreshRSS sends the article here; some servers use [content] instead or as well. */
    val summary: ServerText? = null,
    val content: ServerText? = null,
    val author: String? = null,
    val enclosure: List<ServerEnclosure> = emptyList(),
    /** Which of the server's feeds it belongs to; how the reading list is shared out. */
    val origin: ServerOrigin? = null,
)

@JsonClass(generateAdapter = true)
data class ServerOrigin(val streamId: String? = null)

@JsonClass(generateAdapter = true)
data class ServerText(val content: String? = null)

@JsonClass(generateAdapter = true)
data class ServerEnclosure(val href: String? = null, val type: String? = null)

/**
 * The prefix on the guid of an article that came from the server.
 *
 * The server does not pass on the feed's own guid, so its articles are kept
 * by their address under this prefix. When the phone can fetch the feed again
 * it finds them by the same address and takes them over (see
 * [serverGuid]) rather than storing each article twice.
 */
const val SERVER_GUID_PREFIX = "server:"

/** The guid a server copy of the article at [link] is stored under. */
fun serverGuid(link: String): String = SERVER_GUID_PREFIX + link

/** The article's own address: the canonical one, else the first alternate. */
fun ServerArticle.link(): String? =
    (canonical + alternate).firstOrNull { !it.href.isNullOrBlank() }?.href

/**
 * The server's articles as a parsed feed, so they are stored as any feed's
 * are: the same cap, sync range, blocked words and clean-up.
 *
 * An item without an address is left out: there would be nothing to open and
 * nothing to tell it from the next copy by.
 */
fun serverFeed(title: String, feedUrl: String, articles: List<ServerArticle>): JsonFeed = JsonFeed(
    title = title,
    feed_url = feedUrl,
    items = articles.mapNotNull { it.asItem() },
)

internal fun ServerArticle.asItem(): Item? {
    val link = link() ?: return null
    val html = content?.content?.takeIf { it.isNotBlank() } ?: summary?.content?.takeIf { it.isNotBlank() }
    val picture = enclosure.firstOrNull { it.type?.startsWith("image/") == true && !it.href.isNullOrBlank() }?.href
        ?: naiveFindImageLink(html)
    val dated = (published ?: crawlTimeMsec?.toLongOrNull()?.div(1000))
        ?.takeIf { it > 0 }
        ?.let { Instant.ofEpochSecond(it).toString() }
    return Item(
        id = serverGuid(link),
        url = link,
        title = title,
        content_html = html,
        content_text = html?.let(::ownWords),
        image = picture?.takeIf { !it.startsWith("data:") },
        date_published = dated,
        author = author?.takeIf { it.isNotBlank() }?.let { Author(name = it) },
        attachments = enclosure.mapNotNull { e -> e.href?.takeIf { it.isNotBlank() }?.let { Attachment(url = it, mime_type = e.type) } }
            .ifEmpty { null },
    )
}

/**
 * The words of the article itself, for its card, for search and for the
 * blocked words.
 *
 * FreshRSS puts an article's pictures and files under its text, each with its
 * credit and description. Those are about the picture, and a credit with a
 * link in it came out as code, "Photo by <a href=..." (Szept 1015). An article
 * without words of its own, as a video's, has that description instead, as it
 * does when the phone reads the feed itself. See SyndEntry.mediaDescription.
 */
internal fun ownWords(html: String): String {
    if ("enclosure" !in html) return HtmlToPlainTextConverter().convert(html)
    val body = Jsoup.parse(html).body()
    val added = body.select(".enclosure")
    val described = added.select(".enclosure-description").map { it.text() }.firstOrNull { it.isNotBlank() }
    added.remove()
    return HtmlToPlainTextConverter().convert(body.html()).ifEmpty { withoutMarkup(described.orEmpty()) }
}

/**
 * The server's id for each article, by its address: the first wins when an
 * address comes twice, as [com.saulhdev.feeder.data.repository.ArticleRepository.attachRemoteIds]
 * has it. Newest first in, so the newest copy's id is kept.
 */
fun serverIdsByLink(articles: List<ServerArticle>): Map<String, String> {
    val idAt = LinkedHashMap<String, String>()
    for (article in articles) {
        val link = article.link() ?: continue
        val id = GoogleReaderIds.itemId(article.id) ?: continue
        idAt.putIfAbsent(link, id)
    }
    return idAt
}

/**
 * The server's articles that are not already here under another guid
 * (Szept 896). Newest first in and out.
 *
 * A server id names one article. When a publisher changes the headline and
 * address after the phone fetched it, the server's copy arrives under a new
 * address, and so a new guid ("server:" + address); stored, it was the same
 * story twice, the phone's under the old headline. And a page could hold the
 * same article twice, with two titles, under one id. So an item is kept only
 * when no other article of this feed holds its server id, and only the first
 * (newest) item of each id and each guid on the page. An article stored under
 * this item's own guid is still updated, as before.
 *
 * [idAt]: the server's id by address ([serverIdsByLink]); [heldBy]: the guids
 * of this feed's articles that hold each id already.
 */
fun List<Item>.notHereYet(idAt: Map<String, String>, heldBy: Map<String, Set<String>>): List<Item> {
    val ids = HashSet<String>()
    val guids = HashSet<String>()
    return filter { item ->
        val guid = item.guid()
        val id = item.url?.let { idAt[it] }
        val elsewhere = id != null && heldBy[id]?.let { guid !in it } == true
        !elsewhere && (id == null || ids.add(id)) && guids.add(guid)
    }
}

/** One feed to read from the server, by the server's own id for it. */
data class ServerFillAsk(val feed: Feed, val stream: String)

/**
 * Which feeds to read from the server this sync: switched on here, the
 * phone's own fetch failing, and carried by the server. Those failing longest
 * first, so a run that stops early still reaches the ones that have waited.
 */
fun planServerFill(feeds: List<Feed>, streamFor: (String) -> String?): List<ServerFillAsk> =
    feeds.asSequence()
        .filter { it.isEnabled && it.removedAt == 0L && it.consecutiveFailures > 0 }
        .mapNotNull { f -> streamFor(f.url.toString())?.let { ServerFillAsk(f, it) } }
        .sortedBy { it.feed.failingSince.takeIf { since -> since > 0 } ?: Long.MAX_VALUE }
        .toList()

/**
 * The reading list shared out by feed: each article under the feed here
 * whose server stream it came from. Articles of feeds this phone doesn't
 * have, or has switched off, are left out.
 */
fun shareOut(items: List<ServerArticle>, feedFor: (String) -> Feed?): Map<Feed, List<ServerArticle>> =
    items.groupBy { it.origin?.streamId.orEmpty() }
        .mapNotNull { (stream, articles) -> feedFor(stream)?.takeIf { it.isEnabled }?.let { it to articles } }
        .toMap()

/**
 * When the server's text is the whole article rather than a summary: then it
 * is kept as the full article too, so Whisper doesn't fetch the page again
 * and FreshRSS's own full-content rules are what the reader sees (GitHub
 * #23). Below this many characters of text it is taken for a summary, and
 * the source's "Fetch full articles" works as without an account.
 */
const val SERVER_FULL_TEXT_MIN_CHARS = 1_500

/**
 * Where a read of the reading list starts: an hour before the last one got
 * to, so an article the server took in late is not missed, but never before
 * the sync range. From the sync range on the first read. A read that was cut
 * off goes on from [resume], where it stopped, without the hour again.
 */
fun serverReadFrom(last: Long, now: Long, rangeDays: Int, resume: Long = 0L): Long {
    val range = now - rangeDays * 24L * 60 * 60_000
    return when {
        resume > 0L -> maxOf(resume, range)
        last <= 0L -> range
        else -> maxOf(last - SERVER_READ_OVERLAP_MS, range)
    }
}

/** Items per page of the reading list: fewer on mobile data, so a lost page loses little (Szept 966). */
fun serverReadPage(unmetered: Boolean): Int = if (unmetered) 200 else SERVER_READ_PART

/** Items stored before how far the read got is noted. */
const val SERVER_READ_PART = 50

/**
 * How far a read has got once [part] is stored. Never back: FreshRSS also
 * sends items older than asked for ([takenInSince]), and a part of only
 * those would move it back days.
 */
fun readReached(reached: Long, part: List<ServerArticle>): Long =
    maxOf(reached, part.lastTakenIn() ?: reached)

const val SERVER_READ_OVERLAP_MS = 60 * 60_000L

/** Newest first, as a feed is read: the cap keeps the newest. */
fun List<ServerArticle>.newestFirst(): List<ServerArticle> =
    sortedByDescending { it.published ?: it.crawlTimeMsec?.toLongOrNull()?.div(1000) ?: 0L }

/**
 * The items the server took in at or after [since] (milliseconds), and any
 * without a time. Asked oldest first (`r=o`), FreshRSS also returns items
 * taken in before `ot`: 72 of a 200-item page on the rig, back eleven days,
 * all already on the phone (Szept 946). Newest first it returns none.
 */
fun List<ServerArticle>.takenInSince(since: Long): List<ServerArticle> =
    filter { item -> item.crawlTimeMsec?.toLongOrNull()?.let { it >= since } ?: true }

/** When the server took the latest of these in, in milliseconds, or null. */
fun List<ServerArticle>.lastTakenIn(): Long? =
    mapNotNull { it.crawlTimeMsec?.toLongOrNull() }.maxOrNull()
