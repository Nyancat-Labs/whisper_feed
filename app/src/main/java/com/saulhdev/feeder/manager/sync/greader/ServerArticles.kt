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
import com.saulhdev.feeder.utils.naiveFindImageLink
import com.squareup.moshi.JsonClass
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
)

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
        image = picture?.takeIf { !it.startsWith("data:") },
        date_published = dated,
        author = author?.takeIf { it.isNotBlank() }?.let { Author(name = it) },
        attachments = enclosure.mapNotNull { e -> e.href?.takeIf { it.isNotBlank() }?.let { Attachment(url = it, mime_type = e.type) } }
            .ifEmpty { null },
    )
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
