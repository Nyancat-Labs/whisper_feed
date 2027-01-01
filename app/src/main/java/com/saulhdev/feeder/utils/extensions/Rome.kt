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

package com.saulhdev.feeder.utils.extensions

import com.saulhdev.feeder.utils.MarkdownLite
import android.util.Log
import com.rometools.modules.mediarss.MediaEntryModule
import com.rometools.modules.mediarss.MediaModule
import com.rometools.modules.mediarss.types.MediaContent
import com.rometools.modules.mediarss.types.MediaGroup
import com.rometools.modules.mediarss.types.Thumbnail
import com.rometools.rome.feed.synd.SyndContent
import com.rometools.rome.feed.synd.SyndEnclosure
import com.rometools.rome.feed.synd.SyndEntry
import com.rometools.rome.feed.synd.SyndFeed
import com.rometools.rome.feed.synd.SyndPerson
import com.saulhdev.feeder.data.entity.Attachment
import com.saulhdev.feeder.data.entity.Author
import com.saulhdev.feeder.data.entity.Item
import com.saulhdev.feeder.data.entity.JsonFeed
import com.saulhdev.feeder.utils.HtmlToPlainTextConverter
import com.saulhdev.feeder.utils.naiveFindImageLink
import com.saulhdev.feeder.utils.relativeLinkIntoAbsolute
import com.saulhdev.feeder.utils.relativeLinkIntoAbsoluteOrNull
import com.saulhdev.feeder.utils.webAddressOrNull
import com.saulhdev.feeder.utils.withoutMarkup
import org.jsoup.parser.Parser.unescapeEntities
import java.net.URL
import kotlin.time.Instant

suspend fun SyndFeed.asFeed(baseUrl: URL, feedIconFinder: suspend (URL) -> String?): JsonFeed {
    val feedAuthor: Author? = this.authors?.firstOrNull()?.asAuthor()

    val siteUrl = relativeLinkIntoAbsoluteOrNull(
        baseUrl,
        this.links?.firstOrNull {
            "alternate" == it.rel && "text/html" == it.type
        }?.href ?: this.link
    )

    // Base64 encoded images can be quite large - and crash database cursors
    val icon = image?.url?.let { url ->
        when {
            url.startsWith("data:") -> null
            else -> url
        }
    // A site's address the feed got wrong costs its logo, not the feed.
    } ?: siteUrl?.let(::webAddressOrNull)?.let {
        feedIconFinder(it)
    }

    try {
        return JsonFeed(
            title = plainTitle(),
            home_page_url = siteUrl,
            feed_url = relativeLinkIntoAbsoluteOrNull(
                baseUrl,
                this.links?.firstOrNull { "self" == it.rel }?.href
            ),
            description = this.description,
            icon = icon,
            author = feedAuthor,
            items = this.entries?.map { it.asItem(baseUrl = baseUrl, feedAuthor = feedAuthor) }
        )
    } catch (t: Throwable) {
        throw t
    }
}

fun SyndEntry.asItem(baseUrl: URL, feedAuthor: Author? = null): Item {
    try {
        val contentText = contentText().orIfBlank {
            mediaDescription() ?: ""
        }
        // Base64 encoded images can be quite large - and crash database cursors
        val image = thumbnail(baseUrl)?.let { img ->
            when {
                img.startsWith("data:") -> null
                else -> img
            }
        }
        val writer = when (author?.isNotBlank()) {
            true -> Author(name = author)
            else -> feedAuthor
        }

        return Item(
            // An empty <guid> is no id: made absolute, it was the feed's own address for every item.
            id = relativeLinkIntoAbsoluteOrNull(baseUrl, this.uri?.takeIf(String::isNotBlank)),
            url = linkToHtml(baseUrl),
            title = headline(plainTitle(), contentText),
            content_text = contentText,
            content_html = contentHtml(),
            summary = contentText.take(200),
            image = image,
            date_published = publishedRFC3339Date(),
            date_modified = modifiedRFC3339Date(),
            author = writer,
            attachments = enclosures?.map { it.asAttachment(baseUrl = baseUrl) },
            comments_url = commentsLink(baseUrl),
        )
    } catch (t: Throwable) {
        throw t
    }
}

/**
 * The title, unless there is none or it is only a picture's file name
 * ("!IMG20261020165835.jpg", "PXL_20261101_101500.jpg"): then the start of the
 * post's own text, if it has any (sheet 45). UOL sends three of its four
 * entries with a sentence and no title (Szept 1186).
 */
internal fun headline(title: String, text: String): String {
    if (title.isNotBlank() && !looksLikeFileName(title)) return title
    val firstLine = text.lineSequence().map { it.trim() }
        .firstOrNull { it.isNotEmpty() && !WORDPRESS_FOOT.matches(it) } ?: return title
    if (firstLine.length <= MAX_HEADLINE) return firstLine
    // At the end of a word, where the writing has spaces.
    val words = firstLine.take(MAX_HEADLINE).substringBeforeLast(' ', "")
    return (if (words.length > MAX_HEADLINE / 2) words else firstLine.take(MAX_HEADLINE - 1)).trimEnd() + "…"
}

private val WORDPRESS_FOOT = Regex("The post .*appeared first on .*")

private const val MAX_HEADLINE = 120

private val FILE_NAME = Regex(
    """^[!_\-\s]*([A-Za-z]{2,5}[_\-]?\d{6,}[\w\-]*|[\w\-]+)\.(jpe?g|png|gif|webp|heic|avif|mp4|mov)$""",
    RegexOption.IGNORE_CASE,
)

internal fun looksLikeFileName(title: String): Boolean = FILE_NAME.matches(title.trim())

fun String.orIfBlank(block: () -> String): String =
    when (this.isBlank()) {
        true -> block()
        false -> this
    }

/**
 * Where this entry is discussed, as a page to open, or null.
 *
 * RSS has `<comments>` (Hacker News, Ars Technica, most WordPress sites);
 * Atom has a link with `rel="replies"`. A replies link that is itself a
 * feed of comments is passed over: it is for a reader, not a person. Only
 * a web address is kept, since it is opened as one.
 */
fun SyndEntry.commentsLink(feedBaseUrl: URL): String? {
    val candidate = comments?.trim()?.takeIf { it.isNotEmpty() }
        ?: links?.firstOrNull { link ->
            link.rel == "replies" && (link.type.isNullOrBlank() || link.type == "text/html")
        }?.href
        ?: return null
    return relativeLinkIntoAbsoluteOrNull(feedBaseUrl, candidate)
        ?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
}

/**
 * The article's own page as an absolute link, or null.
 *
 * In Atom an entry can have several links. "alternate" is the page, with its
 * type or, as in most feeds, without one; "self" is the entry as a feed reader
 * fetches it. An entry with an untyped "alternate" and a "self" opened the
 * second, a page of code (Szept 1000), so "self" now comes last.
 */
fun SyndEntry.linkToHtml(feedBaseUrl: URL): String? {
    val links = links.orEmpty().filterNot { it.href.isNullOrBlank() }
    val pages = links.filter { it.rel.isNullOrBlank() || it.rel == "alternate" }
    val page = pages.firstOrNull { it.type == "text/html" }?.href
        ?: pages.firstOrNull { it.type.isNullOrBlank() || it.type == "application/xhtml+xml" }?.href
        ?: links.firstOrNull { it.rel == "self" && it.type == "text/html" }?.href
        ?: link?.takeIf { it.isNotBlank() }
        ?: links.firstOrNull { it.rel == "self" }?.href
    return relativeLinkIntoAbsoluteOrNull(feedBaseUrl, page)
}

fun SyndEnclosure.asAttachment(baseUrl: URL): Attachment {
    return Attachment(
        url = relativeLinkIntoAbsoluteOrNull(
            baseUrl,
            this.url
        ),
        mime_type = this.type,
        size_in_bytes = this.length
    )
}

fun SyndPerson.asAuthor(): Author {
    val url: String? = when {
        this.uri != null -> this.uri
        this.email != null -> "mailto:${this.email}"
        else -> null
    }
    return Author(
        name = this.name,
        url = url
    )
}

fun SyndEntry.contentText(): String {
    val possiblyHtml = when {
        !contents.isNullOrEmpty() -> { // Atom
            val contents = contents
            var possiblyHtml: String? = null

            for (c in contents) {
                if ("text" == c.type && c.value != null) {
                    return c.value
                } else if (null == c.type && c.value != null) {
                    // Suspect it might be text as per the Rome docs
                    // https://github.com/ralph-tice/rome/blob/master/src/main/java/com/sun/syndication/feed/synd/SyndContent.java
                    possiblyHtml = c.value
                    break
                } else if (("html" == c.type || "xhtml" == c.type) && c.value != null) {
                    possiblyHtml = c.value
                } else if (possiblyHtml == null && c.value != null) {
                    possiblyHtml = c.value
                }
            }

            possiblyHtml
        }

        else -> // Rss
            description?.value
    }

    // Markdown's marks (![…](…), **, ```) are not text to show on a card.
    // An image-only description gives no text: the card then shows no summary.
    // (Feeder returned "<image>" here to steer its own opening; nothing in
    // Whisper reads it, and it showed as text, Szept 452.)
    return HtmlToPlainTextConverter().convert(MarkdownLite.htmlIfMarkdown(possiblyHtml) ?: "")
}

private fun convertAtomContentToPlainText(content: SyndContent?, fallback: String?): String {
    return HtmlToPlainTextConverter().convert(content?.value ?: fallback ?: "")
}

fun SyndFeed.plainTitle(): String = convertAtomContentToPlainText(titleEx, title)
fun SyndEntry.plainTitle(): String = convertAtomContentToPlainText(titleEx, title)

fun SyndEntry.contentHtml(): String? {
    // A feed that writes Markdown rather than HTML is converted here, before
    // anything looks for a picture or draws the text (sheet 45).
    contents?.minByOrNull {
        when (it.type) {
            "xhtml", "html" -> 0
            else -> 1
        }
    }?.let {
        return MarkdownLite.htmlIfMarkdown(it.value)
    }

    return MarkdownLite.htmlIfMarkdown(description?.value)
}

fun SyndEntry.mediaDescription(): String? {
    val media = this.getModule(MediaModule.URI) as MediaEntryModule?

    return (media?.metadata?.description
        ?: media?.mediaContents?.firstOrNull {
            it.metadata?.description?.isNotBlank() == true
        }?.metadata?.description
        ?: media?.mediaGroups?.firstOrNull {
            it.metadata?.description?.isNotBlank() == true
        }?.metadata?.description)
        ?.let(::withoutMarkup)
}

/**
 * Returns an absolute link, or null
 */
fun SyndEntry.thumbnail(feedBaseUrl: URL): String? {
    val media = this.getModule(MediaModule.URI) as MediaEntryModule?

    val thumbnailCandidates = sequence {
        media?.findThumbnailCandidates()?.let {
            yieldAll(it)
        }
        enclosures?.asSequence()
            ?.mapNotNull { it.findThumbnailCandidate() }
            ?.let {
                yieldAll(it)
            }
    }

    val thumbnail = thumbnailCandidates.maxByOrNull { it.width ?: -1 }

    return when {
        thumbnail != null -> relativeLinkIntoAbsolute(feedBaseUrl, thumbnail.url)
        else -> {
            val imgLink: String? =
                naiveFindImageLink(this.contentHtml())?.let { unescapeEntities(it, true) }
            // Now we are resolving against original, not the feed
            val siteBaseUrl: String? = this.linkToHtml(feedBaseUrl)

            try {
                when {
                    siteBaseUrl != null && imgLink != null -> relativeLinkIntoAbsolute(
                        URL(siteBaseUrl),
                        imgLink
                    )

                    imgLink != null -> relativeLinkIntoAbsolute(feedBaseUrl, imgLink)
                    else -> null
                }
            } catch (t: Throwable) {
                Log.e("FeederRomeExt", "Encountered a bad image link", t)
                null
            }
        }
    }
}

data class ThumbnailCandidate(
    val width: Int?,
    val height: Int?,
    val url: String,
)

private fun MediaEntryModule.findThumbnailCandidates(): Sequence<ThumbnailCandidate> {
    return sequence {
        mediaContents?.forEach { mediaContent ->
            yieldAll(mediaContent.findThumbnailCandidates())
        }
        metadata?.thumbnail?.let { thumbnails ->
            yieldAll(
                thumbnails.mapNotNull { it.findThumbnailCandidate() }
            )
        }
        mediaGroups?.forEach { mediaGroup ->
            yieldAll(mediaGroup.findThumbnailCandidates())
        }
    }
}

private fun SyndEnclosure.findThumbnailCandidate(): ThumbnailCandidate? {
    // Some photo feeds attach the picture with no type, or a generic one, and
    // only the address says it is a photo (sheet 45).
    val untyped = type.isNullOrBlank() || type == "application/octet-stream"
    if (type?.startsWith("image/") == true || (untyped && url != null && pointsToImage(url))) {
        url?.let { url ->
            return ThumbnailCandidate(width = null, height = null, url = url)
        }
    }
    return null
}

private fun MediaGroup.findThumbnailCandidates(): Sequence<ThumbnailCandidate> = sequence {
    metadata.thumbnail?.forEach { thumbnail ->
        thumbnail.findThumbnailCandidate()?.let { thumbnailCandidate ->
            yield(thumbnailCandidate)
        }
    }
    // The pictures in the group, not only its thumbnails: a photo post that
    // groups its sizes had no picture at all (sheet 45).
    contents?.forEach { content -> yieldAll(content.findThumbnailCandidates()) }
}

private fun Thumbnail.findThumbnailCandidate(): ThumbnailCandidate? {
    return url?.let { url ->
        ThumbnailCandidate(
            width = width,
            height = height,
            url = url.toString(),
        )
    }
}

private fun MediaContent.findThumbnailCandidates(): Sequence<ThumbnailCandidate> =
    sequence {
        metadata?.thumbnail?.forEach { thumbnail ->
            thumbnail.findThumbnailCandidate()?.let { thumbnailCandidate ->
                yield(thumbnailCandidate)
            }
        }

        if (isImage()) {
            reference?.let { ref ->
                yield(
                    ThumbnailCandidate(
                        width = width,
                        height = height,
                        url = ref.toString()
                    )
                )
            }
        }
    }

private fun MediaContent.isImage(): Boolean {
    return when {
        medium == "image"                   -> true
        pointsToImage(reference.toString()) -> true
        else                                -> false
    }
}

private fun pointsToImage(url: String): Boolean {
    return try {
        val u = URL(url)

        u.path.endsWith(".jpg", ignoreCase = true) ||
                u.path.endsWith(".jpeg", ignoreCase = true) ||
                u.path.endsWith(".gif", ignoreCase = true) ||
                u.path.endsWith(".png", ignoreCase = true) ||
                u.path.endsWith(".webp", ignoreCase = true) ||
                u.path.endsWith(".avif", ignoreCase = true)
    } catch (_: Exception) {
        false
    }
}

fun SyndEntry.publishedRFC3339ZonedDateTime(): Instant? = publishedDate?.let {
    Instant.fromEpochMilliseconds(it.time)
} ?: modifiedRFC3339ZonedDateTime()

// This is the required element in atom feeds so it is a good fallback
fun SyndEntry.modifiedRFC3339ZonedDateTime(): Instant? = updatedDate?.let {
    Instant.fromEpochMilliseconds(it.time)
}

fun SyndEntry.publishedRFC3339Date(): String? =
    publishedRFC3339ZonedDateTime()?.toString()

fun SyndEntry.modifiedRFC3339Date(): String? =
    modifiedRFC3339ZonedDateTime()?.toString()
