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

package com.saulhdev.feeder.data.entity

import com.saulhdev.feeder.data.db.models.authorName
import kotlin.time.Instant

data class JsonFeed(
    val version: String? = "https://jsonfeed.org/version/1.1",
    val title: String?,
    val home_page_url: String? = null,
    val feed_url: String? = null,
    val description: String? = null,
    val user_comment: String? = null,
    val next_url: String? = null,
    val icon: String? = null,
    val favicon: String? = null,
    val author: Author? = null,
    /** See [Item.authors]. */
    val authors: Any? = null,
    val expired: Boolean? = null,
    val hubs: List<Hub>? = null,
    val items: List<Item>?
)

data class Author(
    val name: String? = null,
    val url: String? = null,
    val avatar: String? = null
)

/**
 * Who wrote it, as shown on a card: the names in [authors], or else [author]'s.
 */
fun authorNames(author: Author?, authors: Any?): String? =
    (authors as? List<*>).orEmpty()
        .mapNotNull { authorName((it as? Map<*, *>)?.get("name") as? String) }
        .distinct()
        .joinToString(", ")
        .ifEmpty { null }
        ?: authorName(author?.name)

data class Item(
    val id: String?,
    val url: String? = null,
    val external_url: String? = null,
    val title: String? = null,
    val content_html: String? = null,
    val content_text: String? = null,
    val summary: String? = null,
    val image: String? = null,
    val banner_image: String? = null,
    val date_published: String? = null,
    val date_modified: String? = null,
    val author: Author? = null,
    /**
     * JSON Feed 1.1's list of authors, which took the place of `author`. Kept
     * as whatever the feed sent, so one that writes it wrongly costs the
     * names and not the feed; read by [authorNames].
     */
    val authors: Any? = null,
    val tags: List<String>? = null,
    val attachments: List<Attachment>? = null,
    /**
     * Where the item is discussed, when the feed says: RSS `<comments>`, or
     * an Atom link with `rel="replies"`. Not part of JSON Feed; Whisper's own.
     */
    val comments_url: String? = null,
)

/**
 * What tells this item from the others of its feed: its own id, or else its
 * address, or else its headline and when it was published.
 *
 * Items may carry neither id nor link. They were all stored under the one id
 * "null", each in the place of the one before, so such a feed only ever
 * showed its last article (Szept 1001).
 */
fun Item.guid(): String {
    id?.takeIf(String::isNotBlank)?.let { return it }
    url?.takeIf(String::isNotBlank)?.let { return it }
    // The moment, which stays the same if the feed writes it another way.
    val at = runCatching { Instant.parse(date_published.orEmpty().substringBefore('[')).toEpochMilliseconds() }.getOrNull()
    return "item:${title.orEmpty().trim().take(200)}|${at ?: (content_text ?: content_html).orEmpty().hashCode()}"
}

data class Attachment(
    val url: String?,
    val mime_type: String? = null,
    val title: String? = null,
    val size_in_bytes: Long? = null,
    val duration_in_seconds: Long? = null
)

data class Hub(
    val type: String?,
    val url: String?
)
