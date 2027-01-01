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

package com.saulhdev.feeder.utils

import com.saulhdev.feeder.ui.components.asWritten
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import coil.network.HttpException
import com.saulhdev.feeder.ui.components.LocalPictureViewer
import com.saulhdev.feeder.ui.components.PictureRequest
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.runtime.rememberUpdatedState
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Scale
import com.saulhdev.feeder.R
import com.saulhdev.feeder.utils.extensions.launchView
import com.saulhdev.feeder.ui.components.Table
import com.saulhdev.feeder.ui.components.TableCell
import com.saulhdev.feeder.ui.components.TextComposer
import com.saulhdev.feeder.ui.components.WithBidiDeterminedLayoutDirection
import com.saulhdev.feeder.ui.components.withAnnotation
import com.saulhdev.feeder.ui.components.withComposableStyle
import com.saulhdev.feeder.ui.components.withParagraph
import com.saulhdev.feeder.ui.components.withStyle
import com.saulhdev.feeder.ui.icons.Phosphor
import com.saulhdev.feeder.ui.icons.phosphor.Play
import com.saulhdev.feeder.ui.theme.blockQuoteStyle
import com.saulhdev.feeder.ui.theme.codeBlockBackground
import com.saulhdev.feeder.ui.theme.codeBlockStyle
import com.saulhdev.feeder.ui.theme.codeInlineStyle
import com.saulhdev.feeder.ui.theme.linkTextStyle
import com.saulhdev.feeder.ui.theme.LocalDimens
import androidx.compose.foundation.layout.aspectRatio
import org.jsoup.Jsoup
import org.jsoup.internal.StringUtil
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import org.jsoup.parser.Parser
import org.jsoup.safety.Safelist
import android.util.Log
import java.io.File
import java.text.Normalizer
import java.io.IOException
import java.io.InputStream
import java.io.UncheckedIOException
import java.util.Collections
import java.util.IdentityHashMap
import java.util.zip.GZIPInputStream
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * How a paragraph of an article is set.
 *
 * Ragged right, unhyphenated. This was justified with hyphenation switched
 * on, on the reasoning that a narrow justified column opens rivers unless the
 * breaks can fall mid-word - which is true, and is an argument against
 * justifying a column this narrow rather than for hyphenating it.
 *
 * Justification needs a measure wide enough that the spaces have somewhere to
 * go. A phone gives roughly forty characters, so every line was stretched to
 * fit and no two lines were stretched the same amount; the word gaps changed
 * size down the page. Android's automatic hyphenation then broke words
 * wherever the line needed it - "automot-ive", "Activ-ision", "Actu-ally" -
 * and a reader tracking a sentence had to reassemble words as well as follow
 * shifting gaps. Reported as disorienting, which is exactly what it is.
 *
 * Ragged right gives every space the same width and every word one piece. The
 * right-hand edge is uneven, and that is the trade: an edge nobody reads
 * against gaps and breaks inside the words they do. It is what every reading
 * app on a phone does, for this reason.
 *
 * [LineBreak.Paragraph] stays. It is the slower, whole-paragraph break
 * strategy, and it is what keeps the ragged edge shallow rather than saw
 * toothed - it has nothing to do with justification and was never the problem.
 */
@Composable
private fun bodyStyle() = MaterialTheme.typography.bodyLarge.merge(
    TextStyle(
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Start,
        hyphens = Hyphens.None,
        lineBreak = LineBreak.Paragraph,
    )
)

fun LazyListScope.htmlFormattedText(
    inputStream: InputStream,
    baseUrl: String,
    @DrawableRes imagePlaceholder: Int,
    onLinkClick: (String) -> Unit,
    /**
     * The headline the screen has already drawn, if any.
     *
     * Given so a body that opens by repeating it can have that copy taken
     * out. See [stripRepeatedTitle].
     */
    articleTitle: String? = null,
    /**
     * The article's own picture, the one its card in the feed shows.
     *
     * Given so a body that arrived without it can have it put back. See
     * [ensureLeadImage].
     */
    leadImageUrl: String? = null,
) {
    Jsoup.parse(inputStream, STORED_AS, baseUrl)
        .body()
        .let { body ->
            restoreLazyImages(body)
            restoreEmoji(body)
            dropRelatedBlocks(body, baseUrl)
            dropFurnitureLines(body)
            dropEmptySlots(body)
            stripRepeatedTitle(body, articleTitle)
            ensureLeadImage(body, leadImageUrl)
            dropRepeatedImages(body)
            formatBody(
                element = body,
                imagePlaceholder = imagePlaceholder,
                onLinkClick = onLinkClick,
                baseUrl = baseUrl,
            )
        }
}

/**
 * Takes out a body's opening heading when it only repeats the article's title.
 *
 * The reader draws the headline itself, from the feed, above the source and
 * the byline. Plenty of publishers also open the article body with the same
 * words in an `h1`, and Readability keeps it - so the story arrived with its
 * title twice, once in the reader's own type and again in the body's, set
 * differently and reading like a mistake because it is one.
 *
 * The first text-bearing block, when it is a heading, or a paragraph of
 * exactly the headline's words. A later heading with
 * the same words is a real section of the article - a list piece whose first
 * entry repeats the title, say - and removing that would take away content
 * rather than a duplicate.
 *
 * Or an `h1` a few lines down with only a little text above it. Checked
 * against 129 real feeds, a dozen sources put something short over their
 * headline: a kicker ("offbeat", "NewsFeed"), a date, "Advertisement", an
 * affiliate notice. The headline then survived, and so did that line, which
 * means nothing above the reader's own headline. Both go; a picture up there
 * stays. Only an `h1`, the page's one title: a section is an `h2` or below.
 */
internal fun stripRepeatedTitle(body: Element, articleTitle: String?) {
    val wanted = normalizedHeading(articleTitle.orEmpty())
    if (wanted.isEmpty()) return
    val lines = body.select("h1, h2, h3, h4, p, li, blockquote, pre, td")
        .filter { it.text().isNotBlank() }
        .take(TITLE_LINES_LOOKED_AT)
    val first = lines.firstOrNull() ?: return
    // A plain paragraph only when it is the headline word for word: Al
    // Jazeera's video pages caption the video with it.
    if (first.tagName() in HEADING_TAGS && sameHeadline(first.text(), wanted) ||
        first.tagName() == "p" && normalizedHeading(first.text()) == wanted
    ) {
        first.remove()
        // Al Jazeera has both: the video's caption, then the page's own h1.
        stripRepeatedTitle(body, articleTitle)
        return
    }
    val heading = lines.drop(1).firstOrNull { it.tagName() == "h1" && sameHeadline(it.text(), wanted) } ?: return
    val above = precedingNodes(heading, body)
    if (above.sumOf { nodeText(it).length } > ABOVE_TITLE_CHARS) return
    above.filter { it !is Element || (!it.`is`(MEDIA) && it.selectFirst(MEDIA) == null) }.forEach { it.remove() }
    heading.remove()
}

private fun sameHeadline(text: String, wanted: String): Boolean {
    val heading = normalizedHeading(text)
    return heading == wanted || heading == withoutSiteName(wanted) || withoutSiteName(heading) == wanted
}

/** Everything before [element] in [root], in its own wrappers and theirs. */
private fun precedingNodes(element: Element, root: Element): List<Node> {
    val nodes = mutableListOf<Node>()
    var at: Element = element
    while (at != root) {
        var sibling = at.previousSibling()
        while (sibling != null) {
            nodes += sibling
            sibling = sibling.previousSibling()
        }
        at = at.parent() ?: break
    }
    return nodes
}

private fun nodeText(node: Node): String = when (node) {
    is Element -> node.text().trim()
    is TextNode -> node.text().trim()
    else -> ""
}

/** How far down the text a repeated headline is looked for. */
private const val TITLE_LINES_LOOKED_AT = 6

/** As much text as a kicker, a date and an affiliate notice come to above a headline. */
private const val ABOVE_TITLE_CHARS = 300

private const val MEDIA = "img, picture, video, iframe, figure, svg"

/**
 * Takes out the page's own byline and date lines from the top of the text.
 *
 * An Investing.com article opened with three lines of its page furniture
 * under the reader's own byline: "By", whose author's name had not survived
 * the page, then "Published 10/04/2026, 08:15 AM" and "Updated …", saying
 * again what the line above them already said.
 *
 * Only the opening lines, and only a line that is nothing but that: a bare
 * "By", "By" and the article's own author, and "Published", "Updated",
 * "Posted" or "Last updated" with a date. The first line that is anything
 * else ends the search, so nothing in the article itself is touched; a line
 * holding a picture ends it too.
 */
internal fun stripBylineNoise(body: Element, author: String?) {
    val name = author?.trim()?.lowercase().orEmpty()
    var looked = 0
    for (line in body.select("*").filter { isTextLine(it) }) {
        if (looked++ >= BYLINE_LINES_LOOKED_AT) return
        if (line.selectFirst("img, picture, figure, video, svg") != null) return
        if (!isBylineNoise(line.text(), name)) return
        line.remove()
    }
}

/** A block with text of its own and no block inside it: one line, as a reader sees it. */
private fun isTextLine(element: Element): Boolean =
    element.tagName() != "body" &&
        (element.isBlock || element.tagName() in setOf("span", "time", "address")) &&
        element.text().isNotBlank() &&
        element.children().none { it.isBlock || it.tagName() in setOf("span", "time", "address") }

/**
 * Whether a line is only a byline or date stamp: "By", "By" and the author,
 * "Published 10/04/2026, 08:15 AM", or several of them run together.
 */
internal fun isBylineNoise(text: String, author: String = ""): Boolean {
    val line = text.replace('\u00A0', ' ').trim()
    if (line.isEmpty() || line.length > 120) return false
    val parts = line.split(STAMP_START).map { it.trim(' ', '|', '·', '•', ',', '-', '–', '—') }
    return parts.all { part ->
        val lower = part.lowercase()
        when {
            part.isEmpty() -> true
            lower == "by" || lower == "by:" -> true
            author.isNotEmpty() && lower.removePrefix("by").trim(' ', ':') == author -> true
            isDateStamp(part) -> true
            else -> false
        }
    }
}

/**
 * Takes out a line that is only a date, above the text or as its last line.
 *
 * The reader's own line has the date, and the page's is often another day, in
 * the publisher's time: "Published Dec 30, 2026, 8:00 PM EST" (Szept 1167).
 * Unlike [stripBylineNoise] it looks past a standfirst or a kicker, but not
 * past the second paragraph: in a live page the times belong to the text.
 */
internal fun dropDateLines(body: Element) {
    var paragraphs = 0
    val lines = body.select("p, div, span, time, small").toList()
    for (line in lines) {
        if (line.ownerDocument() == null || line.parents().none { it === body }) continue
        if (isDateLine(line)) {
            line.remove()
        } else if (line.children().none { it.isBlock } && line.isBlock && line.text().length >= OPENING_PARAGRAPH_CHARS) {
            if (++paragraphs >= 2) break
        }
    }
    // The last line: the outermost element that ends the text and is a date.
    var last = body.children().lastOrNull { it.hasText() }
    while (last != null && !isDateLine(last)) last = last.children().lastOrNull { it.hasText() }
    if (last != null && generateSequence(last.nextSibling()) { it.nextSibling() }.none { it is TextNode && it.text().isNotBlank() }) last.remove()
}

private fun isDateLine(line: Element): Boolean {
    if (line.tagName() !in setOf("p", "div", "span", "time", "small") || !isFullDate(line.text())) return false
    if (line.selectFirst(MEDIA) != null && line.selectFirst("img, picture, video, iframe") != null) return false
    // Not a date within a sentence, a heading, a list or a table.
    val around = line.closest("p, li, td, th, h1, h2, h3, h4, h5, h6, blockquote, dt, dd, figcaption, a") ?: return true
    return around === line || around.tagName() == "p" && around.text().length <= DATE_LINE_CHARS && around.selectFirst("a") == null
}

/** "Published Dec 30, 2026, 8:00 PM EST", "30 December 2026 12 min read": a month and a year, and nothing that isn't part of a date. */
internal fun isFullDate(text: String): Boolean {
    val line = text.replace('\u00A0', ' ').trim()
    if (line.length > DATE_LINE_CHARS || !YEAR.containsMatchIn(line)) return false
    val date = line.replace(READING_TIME, " ").replace(DATE_LINE_START, "")
    val words = Regex("""\p{L}+""").findAll(date).map { it.value }.toList()
    return words.any { it.lowercase() in MONTHS } && words.all { it.lowercase() in DATE_WORDS || it.length in 2..4 && it.all(Char::isUpperCase) }
}

private const val DATE_LINE_CHARS = 75
private val YEAR = Regex("""\b(?:19|20)\d\d\b""")
private val READING_TIME = Regex("""(?i)\b\d{1,3}\s+min(?:ute)?s?(?:\s+read)?\b""")
private val DATE_LINE_START = Regex("""(?i)^(?:by\s+)?(?:(?:first\s+|last\s+)?(?:published|updated|posted)\b)?""")
private val MONTHS = setOf(
    "jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "sept", "oct", "nov", "dec",
    "january", "february", "march", "april", "june", "july", "august", "september", "october", "november", "december",
)

/**
 * Takes out a site's request to be made a "preferred source" in Google, known
 * by its link: Google's page for it, with the site's own address. The sentence
 * around it goes too, and a picture that is the button (Szept 1167).
 */
internal fun dropPreferredSourceLinks(body: Element, baseUrl: String) {
    val site = hostOf(baseUrl) ?: return
    body.select("a[href*=google.com/preferences/source]").forEach { link ->
        val asked = link.attr("href").substringAfter("q=", "").substringBefore('&')
            .replace("%3A", ":", ignoreCase = true).replace("%2F", "/", ignoreCase = true)
        val host = hostOf(if ("://" in asked) asked else "https://$asked") ?: return@forEach
        if (site != host && !site.endsWith(".$host")) return@forEach
        val block = link.closest("p, li, h2, h3, h4")
        if (block != null && block.text().length <= PREFERRED_SOURCE_CHARS) block.remove() else link.remove()
    }
}

private fun hostOf(url: String): String? =
    runCatching { java.net.URI(url.trim()).host?.lowercase()?.removePrefix("www.") }.getOrNull()

private const val PREFERRED_SOURCE_CHARS = 250

/** How far down the text the byline lines are looked for. */
private const val BYLINE_LINES_LOOKED_AT = 6

/** Where a date stamp begins, so several on one line can be told apart. */
private val STAMP_START =
    Regex(
        """(?i)(?=\b(?:first\s+published|last\s+updated)\b)|""" +
            """(?<!(?:first|last)\s)(?=\b(?:published|updated|posted)\b)"""
    )

/** The keyword a date stamp starts with. */
private val STAMP_KEYWORD =
    Regex("""(?i)^(?:first\s+published|last\s+updated|published|updated|posted)\b\s*:?\s*""")

/** The words a date or time may hold besides digits: months, days, am/pm, "2 hours ago". */
private val DATE_WORDS = setOf(
    "jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "sept", "oct", "nov", "dec",
    "january", "february", "march", "april", "june", "july", "august", "september",
    "october", "november", "december",
    "mon", "tue", "wed", "thu", "fri", "sat", "sun", "monday", "tuesday", "wednesday",
    "thursday", "friday", "saturday", "sunday",
    "am", "pm", "a", "p", "m", "at", "on", "th", "st", "nd", "rd",
    "ago", "min", "mins", "minute", "minutes", "hr", "hrs", "hour", "hours", "day", "days",
)

/**
 * "Published 10/04/2026, 08:15 AM", "Updated: Oct 4, 2026 9:10AM ET",
 * "Posted 2 hours ago": the keyword, then a date and nothing else. Every word
 * after the keyword has to be a number, a date word, or a time zone in
 * capitals, so "Published in 2019 by Penguin" is not one.
 */
private fun isDateStamp(part: String): Boolean {
    val keyword = STAMP_KEYWORD.find(part) ?: return false
    val rest = part.substring(keyword.range.last + 1).trim()
    if (rest.isEmpty() || rest.length > 40 || rest.none(Char::isDigit)) return false
    return Regex("""[\p{L}]+|\d+""").findAll(rest).all { word ->
        val w = word.value
        w.all(Char::isDigit) ||
            w.lowercase() in DATE_WORDS ||
            (w.length in 2..4 && w.all(Char::isUpperCase)) ||
            Regex("""\d+(?:am|pm)""", RegexOption.IGNORE_CASE).matches(w)
    }
}

/**
 * Puts the article's own picture back when the body arrived without it.
 *
 * The Verge's articles opened with no picture at all while the same story's
 * card in the feed carried one. Fetching the page and reading it settles why:
 * the lead image is a Next.js fill image, an `<img>` with no `src` and no
 * `srcset`, whose real address is supplied by JavaScript after the page
 * loads. There is no `<picture>`, no `data-src`, no `<noscript>` copy - in
 * the HTML a fetcher receives, the address appears only in `og:image`. So it
 * is not there to be found by looking harder at the body, and every reader
 * that works from the page's markup loses it the same way.
 *
 * What makes this fixable is that the app already has the picture: it came
 * with the feed entry, and the card has been showing it all along. Nothing
 * needs fetching or guessing - the image the reader was looking at a moment
 * ago is simply drawn again above the article, where the publisher put it.
 *
 * ## Only when it is genuinely missing
 *
 * Most publishers do put the lead image in the body, so this has to recognise
 * it there or every article gains a duplicate. Matched on host and path with
 * the query string dropped, because the same asset is routinely served at
 * several sizes: `…/STK048.png?w=1200` in the page and `…/STK048.png?w=560`
 * in the feed is one picture, and comparing whole addresses would call it two.
 */
internal fun ensureLeadImage(body: Element, leadImageUrl: String?) {
    val lead = leadImageUrl?.trim().orEmpty()
    if (lead.isEmpty()) return
    val wanted = imageIdentity(lead)
    if (wanted.isEmpty()) return

    val images = body.select("img").filter { srcOf(it).isNotBlank() }
    // The same address, so the same request and the same cache entry. Nothing
    // to do; this is most publishers.
    if (images.any { imageIdentity(srcOf(it)) == wanted }) return

    val first = images.firstOrNull()
    if (first != null && sameAsset(imageIdentity(srcOf(first)), wanted)) {
        // The same photograph at a different address, which is the ordinary
        // case and was costing a second download of a picture already on the
        // phone. One Gear Patrol item offers the feed
        // `...16x9-Lead-1.webp` and the body `...16x9-Lead-1.jpg?w=1920`: one
        // asset, two addresses, two cache entries, and two separate chances to
        // fail - which is how an article came to show a placeholder where its
        // own card, a moment earlier, had shown the picture.
        first.attr("src", lead)
        // And the srcset with it, or the swap does nothing. The reader picks
        // from srcset first and only falls back to src, so a body image that
        // carries both went on requesting its own copy while this line
        // appeared to have changed it - which is how the Gear Patrol picture
        // stayed a placeholder after the first version of this fix.
        first.removeAttr("srcset")
        first.removeAttr("sizes")
        return
    }

    // Put back only when the body has no opening picture of its own. BGR,
    // Engadget and SlashGear offer the feed `l-intro-123.jpg` and open the
    // body with `intro-123.jpg` - two files, one photograph - and adding the
    // feed's copy above theirs was the reader's own duplicate, introduced by
    // the first version of this function. An opening picture, whatever its
    // name, means the publisher put the lead where it belongs already.
    if (opensWithImage(body)) return
    body.prependChild(Element("img").attr("src", lead))
}

/**
 * Whether a picture comes before the article really starts.
 *
 * "Really starts" is the second paragraph of any substance, not the first. A
 * dek sits between headline and photograph on a great many sites - Engadget's
 * "It will offer several privacy-focused options for users..." comes before
 * its lead image - and counting it as the start made this answer no for
 * exactly the articles that had a lead image, which put the feed's copy above
 * theirs. Short lines such as a kicker or a lone "TL;DR" do not count at all.
 *
 * An image that says it is small - both dimensions under [SMALL_IMAGE_PX], an
 * avatar or an icon - is not a lead image however early it comes; How-To
 * Geek's byline avatar is 90 by 90 and sits right at the top. Nor is one in a
 * table, beside other cells: Observador's icon of a kick-off, in its match
 * reports, is the table's (Szept 1006).
 */
internal fun opensWithImage(body: Element): Boolean = openingImage(body) != null

/** The body's opening picture, as [opensWithImage] judges it, or null. */
internal fun openingImage(body: Element): Element? {
    var paragraphs = 0
    for (e in body.select("img, p, li, blockquote, h2, h3")) {
        if (e.tagName() == "img") {
            if (srcOf(e).isBlank() && e.attr("srcset").isBlank()) continue
            if (isDeclaredSmall(e)) continue
            if (isBesideOthers(e)) continue
            // On top it would be a picture only, and the way to the video gone.
            if (opensVideo(e)) return null
            return e
        }
        if (e.text().trim().length >= OPENING_PARAGRAPH_CHARS) {
            paragraphs++
            if (paragraphs >= OPENING_PARAGRAPHS_ALLOWED + 1) return null
        }
    }
    return null
}

/**
 * Whether the article has begun before its first picture: a paragraph, or a
 * heading. That picture may show something else than the one on top: under
 * "Bodega Ramen", Travel + Leisure shows Bodega Ramen, and it was taken out
 * for the feed's view of Cape Town (Szept 1175).
 */
private fun standsInTheText(body: Element, picture: Element): Boolean =
    body.select("img, p, li, blockquote, h2, h3").takeWhile { it !== picture }.any {
        it.tagName() in setOf("h2", "h3") && it.hasText() || it.tagName() != "img" && it.text().trim().length >= OPENING_PARAGRAPH_CHARS
    }

/** A portrait beside the byline: it leads to the author's page. */
private fun isOfTheAuthor(picture: Element): Boolean =
    picture.closest("a[href]")?.attr("href")?.contains(AUTHOR_PAGE) == true

private val AUTHOR_PAGE = Regex("""(?i)/(?:authors?|contributors?|profile|people|staff)/""")

/**
 * Whether two addresses are one photograph going by their files' names, sizes
 * aside: Engadget's feed has `l-intro-123.jpg`, its page `intro-123.jpg`, and
 * Quanta `…-Default.webp` and `…-Lede-scaled.webp`. Names that part at a number
 * are two of a series: `Angies_Web_-2`, `Angies_Web_-5`.
 */
internal fun samePhoto(a: String, b: String): Boolean {
    if (imageIdentity(a) == imageIdentity(b)) return true
    val (x, y) = listOf(a, b).map {
        withoutExtension(imageIdentity(it)).substringAfterLast('/').replace(SIZE_IN_NAME, "")
    }
    val shorter = minOf(x.length, y.length)
    if (shorter < PHOTO_NAME_CHARS) return false
    if (x in y || y in x) return true
    val shared = x.commonPrefixWith(y).length
    return shared >= maxOf(PHOTO_NAME_CHARS * 2, shorter / 2) && !x[shared].isDigit() && !y[shared].isDigit()
}

private val SIZE_IN_NAME = Regex("""[-_](?:\d{2,4}x\d{2,4}|\d{3,4}w|t\d{3}|scaled|large|medium|small)(?=$|[-_.])""")
private const val PHOTO_NAME_CHARS = 6

/**
 * Takes the body's opening picture out and gives back its address, for the
 * reader to draw above the headline - edge to edge, as a card draws it - and
 * not a second time in the article.
 *
 * Its figure goes with it, caption and all: a caption left at the head of the
 * text with nothing above it to describe reads as a stray line. Null, and the
 * body untouched, when the article opens without a picture or the one it
 * opens with has no address this can use.
 */
internal fun liftLeadImage(body: Element): String? {
    val img = openingImage(body) ?: return null
    val src = srcOf(img).ifBlank {
        firstSrcSetAddress(img)
    }
    val usable = usableImageUrl(src.trim()) ?: return null
    removePicture(img)
    return usable
}

/**
 * Takes a picture out of the body, and its caption and credit with it.
 *
 * Its figure goes whole when it has one. Without one, the credit is a
 * sibling of the picture and was left behind: Engadget puts the picture and
 * a `gallery-image-credit` side by side in a plain div, and the reader
 * showed "Joshua Westbrook/Getty Images" as a paragraph of its own, crediting
 * nothing (18 October 2026). So a caption or credit right after it goes too,
 * and the wrapper once nothing is left in it. Only once nothing is: a short
 * line beside a picture can be the article's own.
 *
 * The sync server's own figure is the exception; see [keepServerCredit].
 */
internal fun removePicture(img: Element) {
    val figure = img.closest("figure")
    if (figure != null) {
        if (!keepServerCredit(figure)) figure.remove()
        return
    }
    val picture = img.closest("picture") ?: img
    val wrapper = picture.parent()
    var next = picture.nextElementSibling()
    while (next != null && isCaptionOrCredit(next)) {
        val after = next.nextElementSibling()
        next.remove()
        next = after
    }
    takeOut(picture)
    if (wrapper != null && wrapper.tagName() != "body" && wrapper.select("img").isEmpty() &&
        wrapper.text().isBlank()
    ) {
        wrapper.remove()
    }
}

/**
 * Leaves the photographer's credit of a picture the sync server put under the
 * article, and says whether there was one.
 *
 * It stands at the foot of the text, not at its head, so it reads as a credit
 * there also with the picture gone above the headline; it went with the
 * picture, and its link too (Szept 1057). The description goes, being about a
 * picture no longer beside it, unless the article has no other words.
 */
private fun keepServerCredit(figure: Element): Boolean {
    if (!figure.hasClass("enclosure")) return false
    val body = figure.parents().lastOrNull { it.tagName() == "body" } ?: return false
    val words = body.text().length > figure.text().length
    val kept = figure.select(if (words) ".enclosure-credits" else ".enclosure-credits, .enclosure-description")
        .filter { it.text().isNotBlank() }
    if (kept.isEmpty()) return false
    kept.forEach { it.remove() }
    figure.empty()
    figure.appendChildren(kept)
    return true
}

/**
 * Leaves a blank in its place: the words on its two sides, which it kept
 * apart, are not one word. A picture may be out already, with its copy.
 */
private fun takeOut(element: Element) {
    if (element.parent() != null) element.replaceWith(TextNode(" "))
}

/** A caption or a credit, by its tag or by the class the page gave it. */
private fun isCaptionOrCredit(e: Element): Boolean =
    e.tagName() == "figcaption" ||
        e.className().contains(CAPTION_CLASS) ||
        // Where FreshRSS keeps the page's own name for it.
        e.attr("data-sanitized-class").contains(CAPTION_CLASS) ||
        e.text().trim().length <= LEFTOVER_CAPTION_CHARS && e.select("img").isEmpty() &&
        e.className().isEmpty() && e.tagName() in setOf("small", "cite")

private val CAPTION_CLASS = Regex("caption|credit", RegexOption.IGNORE_CASE)

/** As much text as a credit or a one-line caption runs to. */
private const val LEFTOVER_CAPTION_CHARS = 160

/**
 * An article body made ready for the reader, with its lead picture taken out
 * to be drawn above the headline. See [readerBody].
 */
class ReaderBody internal constructor(
    /** The picture to draw above the headline, or null for none. */
    val leadImage: String?,
    internal val body: Element,
    /** Nothing to read or see was left, the opening picture counted. See [storedArticle]. */
    internal val empty: Boolean = false,
)

/**
 * The reader's article, read once, with the picture for the top of the
 * screen chosen and taken out of the text. Its text is drawn with
 * [readerBodyText].
 *
 * The card's picture when there is one - the picture the reader tapped - and
 * the page's opening picture taken out, whatever it is. The page's own
 * opening picture went on top at first, and on Investing.com that is the
 * Reuters logo: blown up to the width of the screen above a story whose card
 * had shown the photograph. When the page's opening picture is the lead, it
 * is the card's under another name (BGR's `intro-123.jpg` for the feed's
 * `l-intro-123.jpg`), so it goes either way; any copy of the card's picture
 * further down goes too. Only with no card picture does the page's opening
 * one go on top.
 */
fun readerBody(
    inputStream: InputStream,
    baseUrl: String,
    articleTitle: String? = null,
    leadImageUrl: String? = null,
    author: String? = null,
): ReaderBody {
    val body = Jsoup.parse(inputStream, STORED_AS, baseUrl).body()
    restoreLazyImages(body)
    offerLargerPictures(body)
    dropSvgPictures(body, baseUrl)
    dropDesignPictures(body)
    dropRecords(body)
    restoreEmoji(body)
    restoreCredits(body)
    dropRelatedBlocks(body, baseUrl)
    dropTeasersAtTheEnd(body, baseUrl)
    dropPreferredSourceLinks(body, baseUrl)
    dropButtons(body)
    dropWideCopies(body)
    dropFurnitureLines(body)
    dropEmptySlots(body)
    stripRepeatedTitle(body, articleTitle)
    dropDateLines(body)
    stripBylineNoise(body, author)
    val card = usableImageUrl(leadImageUrl?.trim())
    if (keepAsTheArticle(body, card, articleTitle)) return ReaderBody(null, body)
    // Before the opening picture is taken out: a page may be only that.
    val empty = body.text().isBlank() && body.selectFirst("img, video, audio, iframe") == null
    if (card != null) {
        openingImage(body)?.takeIf { !standsInTheText(body, it) || samePhoto(srcOf(it), card) || isOfTheAuthor(it) }?.let(::removePicture)
        dropCopiesOf(body, card)
        dropRepeatedImages(body)
        dropStrayCredits(body)
        return ReaderBody(card, body, empty)
    }
    dropRepeatedImages(body)
    val lead = liftLeadImage(body)
    if (lead != null) dropStrayCredits(body)
    return ReaderBody(lead, body, empty)
}

/**
 * Whether the one picture in [body] is the article: a comic, with no text, or
 * with little and a line of its own for the mouse, or an address that calls it
 * a comic, as many comics' sites do. It then stays in the text, where a picture is drawn whole: on
 * top it is cut to the shape of a photograph, and xkcd lost its last line
 * (Szept 1167). What a browser shows when the mouse rests on it, xkcd's second
 * joke, goes under it.
 */
internal fun keepAsTheArticle(body: Element, card: String?, articleTitle: String?): Boolean {
    val picture = body.select("img").singleOrNull()?.takeIf { it.closest("table") == null } ?: return false
    if (body.text().length > COMIC_TEXT_CHARS || body.selectFirst("video, iframe, audio") != null) return false
    if (usableImageUrl(picture.attr("abs:src")) == null) return false
    if (card != null && imageIdentity(card) != imageIdentity(picture.attr("abs:src"))) return false
    val words = picture.attr("title").trim()
    // Not a file's name, "IMG 1234", nor the headline.
    val hoverLine = words.length >= HOVER_CHARS && ' ' in words && words != articleTitle?.trim()
    // A teaser with its photo has text and no such line: its photo goes on top.
    if (body.text().isNotBlank() && !hoverLine && !COMIC_ADDRESS.containsMatchIn(picture.attr("abs:src"))) return false
    if (hoverLine && words !in body.text()) {
        (picture.closest("picture, a") ?: picture).after(Element("p").text(words))
    }
    picture.attr(IS_COMIC, "")
    return true
}

/** Set on the picture of a comic, whose words have to be readable. */
private const val IS_COMIC = "data-whisper-comic"
private const val COMIC_TEXT_CHARS = 200
private val COMIC_ADDRESS = Regex("""(?i)/comics?/""")
private const val HOVER_CHARS = 20

/**
 * Takes out buttons, which do nothing here: "Shop Now", "SEE 0 MORE". One in
 * the middle of a sentence is a word of it, and one around a picture shows it.
 */
internal fun dropButtons(body: Element) {
    body.select("button")
        .filter { it.text().length <= BUTTON_CHARS && it.selectFirst("img, picture, video") == null && it.parent()?.ownText().isNullOrBlank() }
        .forEach { it.remove() }
}

private const val BUTTON_CHARS = 40

/**
 * Takes out pictures there is only an SVG of, as the cards do (see
 * [isSvgAddress]). Android can't draw one, so the loading picture stayed in
 * its place for good, as wide as the column for a logo of 55 (Szept 1167).
 */
internal fun dropSvgPictures(body: Element, baseUrl: String) {
    body.select("img")
        .filter { img ->
            val addresses = getImageSource(baseUrl, img).allUrls().filter { it.isNotBlank() }
            addresses.isNotEmpty() && addresses.all { isSvgAddress(it) || it.startsWith("data:image/svg") }
        }
        .forEach { if (it.parent() != null) removePicture(it) }
}

/**
 * What Whisper writes its article files in, whatever the feed was in. Left to
 * find out, the parser believes a line in the article that names an older
 * character set, and "café" came out as "cafÃ©" (Szept 1006).
 */
private const val STORED_AS = "UTF-8"

/**
 * The article [id] as stored on the phone, made ready with [ready]: its full
 * text when [full], or else what its feed sent. Null when there is neither.
 *
 * One that can't be unpacked is thrown away, so that it is fetched again, and
 * the other one read instead. See writeWhole for how a file came to be cut off.
 * So is a full text with nothing in it: earlier versions stored the Irish
 * Independent's list of podcasts for some articles, and with the list taken
 * out those opened empty (Szept 1177). A short one stays, whatever the feed
 * sent: one sentence can be all that a site gives.
 */
internal fun storedArticle(id: String, filesDir: File, full: Boolean, ready: (InputStream) -> ReaderBody): ReaderBody? {
    fun read(file: File): ReaderBody? = if (!file.isFile) null else
        runCatching { GZIPInputStream(file.inputStream()).use(ready) }.onFailure {
            Log.w("StoredArticle", "An article's file could not be read: ${it.javaClass.simpleName}")
            if (it is IOException || it is UncheckedIOException) file.delete()
        }.getOrNull()

    val page = if (full) read(blobFullFile(id, filesDir)) else null
    if (page != null && !page.empty) return page
    if (page != null) blobFullFile(id, filesDir).delete()
    return read(blobFile(id, filesDir)) ?: page
}

/**
 * Gives a lazily loaded picture its real address back.
 *
 * Pages that load pictures as they scroll into view send each `<img>` with a
 * blank stand-in for `src`, often a one-line `data:` SVG, and the real
 * address in an attribute of their own that a script swaps in: IEEE
 * Spectrum's `data-runner-src`, SoraNews24's `data-sco-src`, the commoner
 * `data-src` and `data-lazy-src`, DirtFish's `nitro-lazy-src`. No script runs
 * here, so the reader drew the stand-in, which is nothing. Any `data-…src` holding an address takes the
 * place of a `src` that is missing or `data:`, and `data-…srcset` of a
 * missing `srcset`. A picture with a real `src` is left as it is.
 */
internal fun restoreLazyImages(body: Element) {
    body.select("img").forEach { img ->
        val src = img.attr("src").trim()
        if (src.isEmpty() || src.startsWith("data:")) {
            img.attributes().firstOrNull { LAZY_SRC.matches(it.key) && isAddress(it.value) }
                ?.let { img.attr("src", it.value.trim()) }
        }
        if (img.attr("srcset").isBlank()) {
            img.attributes().firstOrNull { LAZY_SRCSET.matches(it.key) && isAddress(it.value) }
                ?.let { img.attr("srcset", it.value.trim()) }
        }
    }
    // Videos and players wait for the same script, on an empty page or none.
    body.select("video, video source, iframe").forEach { video ->
        val src = video.attr("src").trim()
        if (src.isEmpty() || src.startsWith("data:") || src.startsWith("about:")) putWaiting(video, "src", LAZY_SRC)
        if (video.attr("poster").isBlank()) putWaiting(video, "poster", LAZY_POSTER)
    }
}

/**
 * Takes out the pictures that are none of the article's: one pixel that counts
 * its readers (Golem, whose empty box stayed), one of the site's design, and an
 * icon that says it is one (Interaksyon's speech bubble, drawn as wide as the
 * screen; Szept 1182). And an empty picture that holds the place of the real
 * one beside it, SVT's (called after restoreLazyImages: nothing waits for it).
 */
internal fun dropDesignPictures(body: Element) {
    body.select("img").filter { img ->
        val sizes = listOf("width", "height").mapNotNull { img.attr(it).trim().removeSuffix("px").toFloatOrNull() }
        val src = srcOf(img)
        sizes.any { it <= 1f } && sizes.none { it >= MIN_STATED_PX } || isDesignAddress(src) || isBlankPicture(img) ||
            ICON_FOLDER.containsMatchIn(src) && sizes.isNotEmpty() && sizes.all { it <= ICON_PX }
    }.forEach { takeOut(it.closest("picture") ?: it) } // Not its figure: CryptoSlate signs its charts with one.
}

/** Takes out the record of an article that a script reads, which Amar Ujala sets above its text (Szept 1182). Code in an article stays. */
internal fun dropRecords(body: Element) {
    body.select("span, div, p").filter { RECORD.matches(it.ownText().trim()) && it.closest("pre, code") == null }.forEach { it.remove() }
}

private val RECORD = Regex("""\{"\w+":.{80,}\}""", RegexOption.DOT_MATCHES_ALL)

private fun isBlankPicture(img: Element): Boolean =
    img.attr("src").startsWith("data:image/gif") && img.attr("src").length <= BLANK_PICTURE_CHARS && img.attr("srcset").isBlank()

private const val BLANK_PICTURE_CHARS = 200
private val ICON_FOLDER = Regex("(?i)/icons?/")
private const val ICON_PX = 64f

/**
 * Offers a picture the sizes that only its `<picture>` names.
 *
 * The Guardian's `img` holds the small file, 445 pixels wide, and the larger
 * ones stand in the `source`s beside it: its photos came out soft and narrower
 * than the text (Szept 1167). Only the same file at another size, for a
 * `source` may hold another cut of the picture, or one for dark pages; and any
 * of them when the `img` has no address at all. The size may stand in the
 * address's path as well: `_300x200_crop` at BikeEXIF, `normal/468.jpg` at
 * Ilta-Sanomat (Szept 1182).
 */
internal fun offerLargerPictures(body: Element) {
    body.select("picture").forEach { picture ->
        val img = picture.select("img").singleOrNull()?.takeIf { it.attr("srcset").isBlank() } ?: return@forEach
        val src = img.attr("src").trim()
        val waiting = src.isEmpty() || src.startsWith("data:")
        val offered = picture.select("source[srcset]")
            // Not every phone can draw an AVIF.
            .filter { "avif" !in it.attr("type").lowercase() }
            .flatMap { srcSetCandidates(it.attr("srcset")) }
            .filter { (url, _) -> !url.startsWith("data:") && (waiting || url.substringBefore('?') == src.substringBefore('?') || isResized(src, url)) }
            .mapNotNull { (url, size) ->
                val wide = size?.takeIf { it.endsWith("w", ignoreCase = true) }?.let { sizeIn(it) }?.toInt() ?: widthInAddress(url)
                wide?.let { url to it }
            }
            .distinctBy { it.second }
        val own = if (waiting) 0 else widthInAddress(src) ?: widthInPath(src) ?: return@forEach
        if (offered.none { it.second > own }) return@forEach
        val all = if (waiting) offered else listOf(src to own) + offered
        img.attr("srcset", all.joinToString(", ") { (url, wide) -> "$url ${wide}w" })
    }
}

/** The width a picture's address asks its server for, `?width=445&dpr=2` being 890; null when it doesn't say. */
private fun widthInAddress(url: String): Int? {
    val width = ASKED_WIDTH.find(url)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it > 0 } ?: return null
    return width * (ASKED_DENSITY.find(url)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(1, 4) ?: 1)
}

/** The width in a path that says it, as `_300x200_` or as the file's whole name, `468.jpg`. */
private fun widthInPath(url: String): Int? {
    val path = url.substringBefore('?')
    return (SIZE_IN_PATH.find(path) ?: WIDTH_AS_NAME.find(path))?.groupValues?.get(1)?.toIntOrNull()
}

/** Whether two addresses differ in nothing but the size and the format their path names, the shape being the same. */
private fun isResized(a: String, b: String): Boolean {
    if (widthInPath(a) == null || widthInPath(b) == null) return false
    fun plain(url: String) = url.substringBefore('?').replace(FORMATS, "").replace(SIZE_IN_PATH, "").replace(QUALITY, "").let {
        if (SIZE_IN_PATH.containsMatchIn(url)) it else it.substringBeforeLast('/')
    }
    fun shape(url: String) = SIZE_IN_PATH.find(url)?.let { it.groupValues[1].toFloat() / it.groupValues[2].toFloat().coerceAtLeast(1f) } ?: 0f
    return plain(a) == plain(b) && abs(shape(a) - shape(b)) < 0.02f
}

private val SIZE_IN_PATH = Regex("""(?<=[/_-])(\d{2,4})x(\d{2,4})(?=[/_.-])""")
private val WIDTH_AS_NAME = Regex("""/(\d{2,4})(?:\.\w+)+$""")
private val FORMATS = Regex("""(?i)(?:\.(?:jpe?g|png|webp|avif))+$""")
private val QUALITY = Regex("""_\d{1,3}_""")

private val ASKED_WIDTH = Regex("""[?&](?:width|imwidth|w)=(\d{1,5})(?=&|$)""")
private val ASKED_DENSITY = Regex("""[?&]dpr=(\d)(?=&|$)""")

/** Gives [element] the address that waits in the plainest of its `data-…` attributes: `data-src` before `data-preview-src`. */
private fun putWaiting(element: Element, name: String, waiting: Regex) {
    element.attributes().filter { waiting.matches(it.key) && isAddress(it.value) }
        .minByOrNull { it.key.length }
        ?.let { element.attr(name, it.value.trim()) }
}

/**
 * Writes a character back where the page drew it as a picture.
 *
 * WordPress sends "™" and "🎉" in a post as pictures 72 pixels wide. Each cut
 * its sentence in two, and one near the top could become the article's own
 * picture (Szept 1006).
 */
internal fun restoreEmoji(body: Element) {
    body.select("img")
        .filter { it.attr("alt").isNotBlank() && (it.hasClass("wp-smiley") || it.hasClass("emoji") || isEmojiAddress(it.attr("src"))) }
        .forEach { it.replaceWith(TextNode(it.attr("alt"))) }
}

/**
 * A photo credit from the sync server, with its link as a link again. It
 * arrives written out, "Photo by <a href=...>"; see ownWords.
 */
internal fun restoreCredits(body: Element) {
    body.select(".enclosure-credits, .enclosure-title, .enclosure-description")
        .filter { holdsMarkup(it.text()) }
        .forEach { it.html(Jsoup.clean(Parser.unescapeEntities(it.html(), false), body.baseUri(), Safelist.basic())) }
}

private val LAZY_POSTER = Regex("""data-[\w-]*poster""", RegexOption.IGNORE_CASE)
private val LAZY_SRC = Regex("""(?:data-[\w-]*|[\w-]*lazy-)src""", RegexOption.IGNORE_CASE)
private val LAZY_SRCSET = Regex("""(?:data-[\w-]*|[\w-]*lazy-)srcset""", RegexOption.IGNORE_CASE)

private fun isAddress(value: String): Boolean {
    val v = value.trim()
    return v.startsWith("https://") || v.startsWith("http://") || v.startsWith("//") || v.startsWith("/")
}

/**
 * Takes out a picture credit left at the top once the opening picture has
 * gone above the headline.
 *
 * [removePicture] takes a credit that sits beside its picture. Some pages
 * set it apart: Inverse puts "Splashdown/Michael Nolan/Shutterstock" after
 * the byline, Lifehacker "Credit: Alexey Wraith/Shutterstock" after a share
 * button, and with the picture moved the line credits nothing. Only short
 * lines shaped like a credit - "Credit:", "Photo:" and the like, or names
 * ending in an agency - and only above the article's first full paragraph.
 */
internal fun dropStrayCredits(body: Element) {
    var looked = 0
    for (line in body.select("*").filter { isTextLine(it) }) {
        if (looked++ >= CREDIT_LINES_LOOKED_AT) return
        val text = line.text().trim()
        if (text.length >= FULL_PARAGRAPH_CHARS) return
        if (line.selectFirst("img, picture, figure, video") != null) continue
        // Under a picture that is still there, it is that picture's.
        if (line.closest("figure")?.selectFirst(MEDIA) != null) continue
        // Kept on purpose; see keepServerCredit.
        if (line.closest(".enclosure-credits") != null) continue
        if (text.length <= LEFTOVER_CAPTION_CHARS && STRAY_CREDIT.containsMatchIn(text)) line.remove()
    }
}

/** How far down the text a stray credit is looked for. */
private const val CREDIT_LINES_LOOKED_AT = 8

/** A line this long is the article itself, and the search stops there. */
private const val FULL_PARAGRAPH_CHARS = 160

private val STRAY_CREDIT = Regex(
    """(?i)^(?:(?:image|photo|picture|photograph|header image|lead image)\s*)?credits?\s*:|""" +
        """^(?:photo|image|picture|photograph)\s*:|^courtesy\b|""" +
        """(?:shutterstock|getty(?: images)?|alamy|reuters|afp|ap photo|epa|kobal|imagebroker|""" +
        """pa images|pa wire|sportsfile|inpho|bloomberg|unsplash)\)?$""",
)

/**
 * Takes out lines that are only page furniture: "Advertisement", "Sign up to
 * newsletter", "Related articles", "Add as a preferred source on Google".
 *
 * Found across 129 real feeds where an ad slot or a sign-up box had been
 * emptied but kept its label. A line goes only when it is one of these and
 * nothing else; a sentence that mentions an advertisement is the article's.
 * "Sign up for free access to this post" stays: on a gated story it is what
 * says why the text stops.
 */
/**
 * The width over height a picture's own `width` and `height` say, if they
 * both do and the shape is a believable one; otherwise null (sheet 71).
 */
internal fun statedAspectRatio(img: Element): Float? {
    val w = img.attr("width").trim().removeSuffix("px").toFloatOrNull() ?: return null
    val h = img.attr("height").trim().removeSuffix("px").toFloatOrNull() ?: return null
    if (w < MIN_STATED_PX || h < MIN_STATED_PX) return null
    return (w / h).takeIf { it in 0.1f..10f }
}

/** Below this a stated size is a tracking pixel or a placeholder, not a shape. */
private const val MIN_STATED_PX = 16f

/**
 * Takes out containers left empty: advertisement slots whose ads never came,
 * spacers, emptied embeds. Their margins stayed, which is where Bored Panda's
 * uneven gaps came from (sheet 71). Only containers with no text and nothing
 * to show; a lone picture, video or frame keeps its box.
 */
internal fun dropEmptySlots(body: Element) {
    body.select("div, aside, section, ins, figure, p, span")
        .reversed()
        // Not in a listing, where each blank of the code has a span of its own.
        .filter { it.text().isBlank() && it.selectFirst(SHOWABLE) == null && it.closest("pre") == null }
        .forEach(::takeOut)
}

private const val SHOWABLE =
    "img, picture, video, iframe, svg, audio, canvas, table, hr, br, object, embed, source"

/**
 * Takes out "related articles" blocks the page kept inside the article
 * (sheet 76: BFMTV's "Sur le même sujet", Le Figaro's "Lire aussi").
 *
 * By heading, in every language the app speaks: the heading goes, and with it
 * what follows as long as that is only links to other articles and their
 * pictures. And by shape: a paragraph that opens "Lire aussi :" or "Read
 * more:" and is otherwise one link; and an article that opens with a
 * paragraph that is nothing but a link to another page on the same site.
 */
internal fun dropRelatedBlocks(body: Element, baseUrl: String) {
    body.select("h1, h2, h3, h4, h5, h6, p, div, span, strong")
        .filter { it.parent() != null && isTextLine(it) && RELATED_HEADING.matches(cleanHeading(it.text())) }
        .forEach { heading ->
            if (heading.parent() == null) return@forEach
            // The heading may sit alone in a wrapper; work from the outermost
            // element that holds nothing else.
            var top = heading
            while (top.parent() != null && top.parent() !== body &&
                top.parent()!!.text().trim() == top.text().trim()
            ) top = top.parent()!!
            var next = top.nextElementSibling()
            while (next != null && isOnlyLinks(next)) {
                val after = next.nextElementSibling()
                next.remove()
                next = after
            }
            top.remove()
        }
    body.select("p, div, li")
        .filter { el ->
            val links = el.select("a[href]")
            el.parent() != null && links.size == 1 &&
                el.children().none { it.isBlock } &&
                INLINE_RELATED.containsMatchIn(el.text()) &&
                el.text().length - links.first()!!.text().length < 40
        }
        .forEach { it.remove() }
    val host = siteHost(baseUrl)
    val first = body.children().firstOrNull { it.text().isNotBlank() }
    if (host != null && first != null && first.tagName() in setOf("p", "div")) {
        val links = first.select("a[href]")
        val only = links.singleOrNull()
        if (only != null && siteHost(only.absUrl("href")) == host &&
            first.text().trim() == only.text().trim() &&
            first.selectFirst("img, picture, video") == null
        ) first.remove()
    }
}

/**
 * Takes out a row of cards for the site's other articles left under the text,
 * whose heading went with the page's own furniture (Szept 1167: Archaeology
 * Magazine's "More to discover").
 *
 * Three or more blocks side by side, each with a headline that links to the
 * same site and a button-like line that is the same on all of them ("Read
 * Article"), with nothing but such blocks after them. A list that is the
 * article itself has no real text above it, or less than it says itself: Love
 * and Lemons' 25 dishes, each with a link to its recipe (Szept 1182). It stays.
 */
internal fun dropTeasersAtTheEnd(body: Element, baseUrl: String) {
    val host = siteHost(baseUrl) ?: return
    // From the end up: there may be more than one row.
    while (true) {
        val last = body.select("*").lastOrNull { isTextLine(it) } ?: return
        val row = last.parents().takeWhile { it !== body }.firstOrNull { isTeaserRow(it, host) } ?: return
        val above = body.text().length - row.text().length
        if (above < maxOf(TEXT_ABOVE_TEASERS, row.text().length)) return
        row.remove()
    }
}

private fun isTeaserRow(row: Element, host: String): Boolean {
    val cards = row.children().filter { hasContent(it) }
    return cards.size >= TEASERS && cards.all { isTeaser(it, host) } &&
        cards.map(::shortLines).reduce(Set<String>::intersect).isNotEmpty()
}

/** A card: one headline, all of it a link to [host], and little text. */
private fun isTeaser(card: Element, host: String): Boolean {
    val heading = card.select("h1, h2, h3, h4, h5, h6").singleOrNull() ?: return false
    val link = heading.selectFirst("a[href]") ?: heading.closest("a[href]") ?: return false
    return card.text().length <= TEASER_CHARS && siteHost(link.absUrl("href")) == host &&
        (link.text().trim() == heading.text().trim() || heading in link.select("*"))
}

private fun shortLines(card: Element): Set<String> =
    card.select("p, span, a, div, button").filter { it.children().isEmpty() }
        .map { it.text().trim() }.filter { it.length in 4..25 }.toSet()

private const val TEASERS = 3
private const val TEASER_CHARS = 500
private const val TEXT_ABOVE_TEASERS = 500

private fun siteHost(url: String): String? =
    runCatching { java.net.URL(url).host.removePrefix("www.") }.getOrNull()?.takeIf { it.isNotBlank() }

private fun cleanHeading(text: String): String =
    text.replace(' ', ' ').trim().trimEnd(':', '：', '.', '…').trim()

/** Only links (and their pictures): a list of other articles, not prose. */
private fun isOnlyLinks(element: Element): Boolean {
    val text = element.text().replace(' ', ' ').trim()
    val links = element.select("a[href]")
    if (links.isEmpty()) return text.isBlank() && element.selectFirst("img, picture") != null
    val linked = links.sumOf { it.text().trim().length }
    // Durations ("2:31") and dates beside the headlines are allowed for.
    return text.isEmpty() || linked >= text.length * 0.7
}

private val RELATED_HEADING = Regex(
    """(?i)(?:sur le même sujet|à lire aussi|a lire aussi|lire aussi|à lire également|""" +
        """read more|read also|related|related (?:articles|stories|content|coverage|reading)|see also|""" +
        """more on this(?: story)?|lesen sie auch|mehr zum thema|das könnte sie auch interessieren|""" +
        """leggi anche|potrebbe interessarti|lee también|te puede interesar|""" +
        """leia também|leia mais|veja também|czytaj też|czytaj także|zobacz też|zobacz także)""",
)

private val INLINE_RELATED = Regex(
    """(?i)^\s*(?:à lire aussi|a lire aussi|lire aussi|read more|read also|related|see also|lesen sie auch|""" +
        """leggi anche|lee también|leia também|leia mais|czytaj też|czytaj także)\s*[:：>»-]""",
)

internal fun dropFurnitureLines(body: Element) {
    body.select("*")
        .filter { isTextLine(it) && it.selectFirst("img, picture, figure, video") == null }
        .filter { FURNITURE.matches(it.text().replace('\u00A0', ' ').trim()) }
        .forEach { it.remove() }
    // A jump past something, for keyboards: "skip past newsletter promotion".
    body.select("a[href^=#]").filter { SKIP_PAST.matches(it.text().trim()) }.forEach { it.remove() }
    // Said twice, once in full for a screen reader and once for the eye: "Published On 29 Dec" and "29 Dec" (Szept 1167).
    body.select("[aria-hidden=true]")
        .filter { it.text().trim().length >= SAID_TWICE_CHARS && it.selectFirst("img, picture, video") == null }
        .filter { it.previousElementSibling()?.text()?.trim()?.endsWith(it.text().trim()) == true }
        .forEach { it.remove() }
    // The note standing in for a player until its cookies are allowed, which nobody can do here (Szept 1167).
    body.select("p, div")
        .filter { block -> block.children().none { it.isBlock } && CONSENT_NOTE.matches(block.text().trim()) }
        .forEach { it.remove() }
}

private val FURNITURE = Regex(
    """(?i)(?:[·|]|advertisements?(?:\W+(?:scroll|continue)\b[\p{L} ]{0,30}\.?)?|sponsored(?: content)?|related (?:articles|stories|content)|""" +
        """you may also like|recommended for you|most popular|add (?:us )?as a preferred source on google|""" +
        """press enter or click to view image in full size|you have reached your maximum number of saved items\.?|""" +
        """subscriber-only newsletter|sign up to (?:our |the )?newsletters?|sign up to [\p{L}'’ ]{1,30}|""" +
        """(?:skip past|after) newsletter promotion|loading(?: \p{L}+)?(?:…|\.\.\.)|view \d+ comments?|/ ?\d{1,2}:\d{2}|0:00|""" +
        """listen to (?:this )?(?:article|story)|\[\[\w{1,20}]] ?\p{L}{0,12}|""" +
        """subscribe to (?:our |the )?newsletters?|link copied(?: to (?:the )?clipboard)?|subscribe to [\p{L}'’ ]{1,40} updates)""",
)

private val SKIP_PAST = Regex("""(?i)skip (?:past|over|to) .{1,60}""")
private const val SAID_TWICE_CHARS = 4

private val CONSENT_NOTE = Regex("""(?i)(?:we need your (?:consent|permission) to load this .{0,400}|to see this content,? please enable [\p{L} ]{0,30}cookies\.?)""")

/**
 * Takes out every picture in [body] that is [picture] at some other address or size.
 *
 * Not one that belongs where it stands: in a table, whose cell would be left
 * empty, or with a caption of its own far down the text. That is the diagram
 * the words around it explain, "Figure 1", and it went, caption and all,
 * because the card had shown it (Szept 1006).
 */
internal fun dropCopiesOf(body: Element, picture: String) {
    val wanted = imageIdentity(picture)
    if (wanted.isEmpty()) return
    val farDown = Collections.newSetFromMap(IdentityHashMap<Element, Boolean>())
    var chars = 0
    body.select("img, p, li, blockquote, h2, h3, pre").forEach { e ->
        if (e.tagName() != "img") chars += e.ownText().length else if (chars >= FAR_DOWN_CHARS) farDown.add(e)
    }
    body.select("img").forEach { img ->
        if (isBesideOthers(img) || opensVideo(img) || img in farDown && !img.closest("figure")?.text().isNullOrBlank()) return@forEach
        val src = srcOf(img).ifBlank { firstSrcSetAddress(img) }
        val identity = imageIdentity(src)
        if (identity.isNotEmpty() && (identity == wanted || sameAsset(identity, wanted))) {
            removePicture(img)
        }
    }
}

/** Whether [img] is a video's preview, in a link to the video. */
private fun opensVideo(img: Element): Boolean =
    img.closest("a[href]")?.let { getLinkedVideo(it.attr("abs:href")) } != null

/** About a screen of text: a picture above that is still in sight at the top. */
private const val FAR_DOWN_CHARS = 1_000

/**
 * Whether [img] is in a table with something beside it in its row. A table
 * with one filled cell to a row is a frame around the article; see handleTable.
 */
private fun isBesideOthers(img: Element): Boolean =
    img.parents().any { cell ->
        (cell.tagName() == "td" || cell.tagName() == "th") &&
            cell.siblingElements().any { (it.tagName() == "td" || it.tagName() == "th") && hasContent(it) }
    }

/** The text of a [readerBody], below the headline. */
fun LazyListScope.readerBodyText(
    article: ReaderBody,
    baseUrl: String,
    @DrawableRes imagePlaceholder: Int,
    onLinkClick: (String) -> Unit,
) {
    formatBody(
        element = article.body,
        imagePlaceholder = imagePlaceholder,
        onLinkClick = onLinkClick,
        baseUrl = baseUrl,
    )
}

/** Paragraphs allowed above the lead image before it stops being the lead: the dek. */
private const val OPENING_PARAGRAPHS_ALLOWED = 1

private fun isDeclaredSmall(img: Element): Boolean {
    val w = img.attr("width").toIntOrNull() ?: return false
    val h = img.attr("height").toIntOrNull() ?: return false
    return w in 1 until SMALL_IMAGE_PX && h in 1 until SMALL_IMAGE_PX
}

private const val OPENING_PARAGRAPH_CHARS = 40
private const val SMALL_IMAGE_PX = 150

/**
 * Keeps the first of several images that are the same picture.
 *
 * The Verge's byline card carries its author's photograph twice - once as a
 * fill image and once as a small avatar, one asset at two sizes - and
 * Readability keeps the card, so the reader showed the same face twice in a
 * row. Compared the way [ensureLeadImage] compares, host and path with the
 * sizing query dropped, so two sizes of one file count as one.
 *
 * Every later copy goes, not only an adjacent one: a photograph repeated
 * further down is still a photograph already shown. But not in a table, where
 * the same tick in every row is what the table says (Szept 1006).
 */
internal fun dropRepeatedImages(body: Element) {
    val seen = HashSet<String>()
    body.select("img").forEach { img ->
        // The srcset's first candidate when there is no src: The Verge's
        // avatar has only a srcset, and an image this cannot name cannot be
        // recognised as a repeat either.
        val src = srcOf(img).ifBlank {
            firstSrcSetAddress(img)
        }
        if (src.isBlank()) return@forEach
        val identity = imageIdentity(src)
        if (identity.isEmpty()) return@forEach
        if (!seen.add(identity) && !isBesideOthers(img)) takeOut(img)
    }
}

private fun srcOf(img: Element): String =
    img.attr("abs:src").ifBlank { img.attr("src") }

/**
 * Whether two image addresses are the same photograph in different clothes.
 *
 * Identical but for the file extension. A CDN offering one picture as both
 * webp and jpeg is naming a single asset twice, and treating those as two
 * pictures is what makes the reader fetch what the feed already holds.
 *
 * Deliberately no looser than that. Sizes and crops live in the query string,
 * which [imageIdentity] has already dropped; anything differing beyond the
 * extension is a different file and may well be a different picture.
 */
private fun sameAsset(a: String, b: String): Boolean =
    a.isNotEmpty() && b.isNotEmpty() && withoutExtension(a) == withoutExtension(b)

private val IMAGE_EXTENSION = Regex("\\.[A-Za-z0-9]{1,5}$")

private fun withoutExtension(identity: String): String =
    identity.replace(IMAGE_EXTENSION, "")

/**
 * An image address reduced to the thing that identifies the picture.
 *
 * Host and path, lowercased, with the query string and the fragment dropped -
 * those carry the size and the crop, which is exactly what differs between
 * the copy in the feed and the copy in the page.
 *
 * Unless the query is what names the picture. A site may serve them all from
 * one address: `/_next/image?url=…&w=828`, `image.php?id=1`, The Register's
 * `image.theregister.com/?imageId=N&width=800`. Those were all one picture,
 * and only the first was shown (Szept 935, 1006). An address handed over to be
 * resized is the picture's own; otherwise the parts that name it count, and
 * the sizes and signatures beside them, which differ from copy to copy, don't.
 */
internal fun imageIdentity(url: String): String {
    val noFragment = url.substringBefore('#')
    val path = noFragment.substringBefore('?').substringAfter("://").trimEnd('/').lowercase()
    if ('?' !in noFragment || PICTURE_FILE.containsMatchIn(path)) return path
    val query = noFragment.substringAfter('?').replace("&amp;", "&").split('&')
        .filter { it.isNotEmpty() }
        .map { it.substringBefore('=').lowercase() to it.substringAfter('=', "") }
    query.filter { it.first in NAMING_PARAMS }.firstNotNullOfOrNull { (_, value) ->
        runCatching { value.urlDecode() }.getOrNull()
            ?.takeIf { '/' in it && PICTURE_FILE.containsMatchIn(it.substringBefore('#').substringBefore('?')) }
    }?.let { picture ->
        return imageIdentity(if ("//" in picture) picture.substringAfter("//") else path.substringBefore('/') + "/" + picture.trimStart('/'))
    }
    // The path of a script says nothing of the picture, so all counts there
    // but the look; any other path may well name it, so only a name counts.
    val scripted = '/' !in path || SCRIPT_FILE.containsMatchIn(path)
    val names = query.filter { (name, _) -> if (scripted) name !in LOOK_PARAMS else name in NAMING_PARAMS }
        .map { (name, value) -> "$name=$value" }
        .sorted()
    return if (names.isEmpty()) path else path + "?" + names.joinToString("&")
}

private val PICTURE_FILE = Regex("""\.(?:jpe?g|jfif|png|gif|webp|avif|hei[cf]|bmp|tiff?)$""", RegexOption.IGNORE_CASE)

private val SCRIPT_FILE = Regex("""\.(?:php|aspx?|ashx|axd|cgi|dll|do|jsp|pl)$""")

/** What sites call the picture itself in a query. Not "name": on X it is the size. */
private val NAMING_PARAMS = setOf(
    "url", "uri", "u", "src", "image", "imageurl", "image_url", "img", "imgurl", "img_url",
    "file", "filename", "path", "photo", "picture", "original",
    "id", "imageid", "image_id", "imgid", "img_id", "fileid", "file_id", "fid", "pid", "aid",
    "mediaid", "media_id", "photoid", "photo_id", "pictureid", "picture_id",
    "attachmentid", "attachment_id", "assetid", "asset_id", "uuid", "guid",
)

/** What they call its size and finish. */
private val LOOK_PARAMS = setOf(
    "width", "height", "w", "h", "maxwidth", "maxheight", "mw", "mh", "size", "sz", "dpr", "scale", "zoom",
    "q", "quality", "fit", "crop", "resize", "rect", "auto", "format", "fm",
)

private val HEADING_TAGS = setOf("h1", "h2", "h3", "h4")

/**
 * A title with a trailing site name taken off: "... - BGR", "... | SlashGear".
 *
 * Page titles carry one far more often than feed titles, and the same
 * headline with and without it is still the same headline. Only the last
 * segment goes, and only after a spaced separator, so a hyphenated word or a
 * title that is itself a list of phrases keeps everything but its tail.
 */
private fun withoutSiteName(title: String): String {
    val cut = maxOf(title.lastIndexOf(" - "), title.lastIndexOf(" | "))
    return if (cut > 0) title.substring(0, cut).trim() else title
}

private val WHITESPACE_RUN = Regex("\\s+")

/**
 * Two headings compared the way a reader would compare them.
 *
 * The feed's title and the page's own rarely match byte for byte: one has
 * curly quotes where the other has straight ones, an em dash against a hyphen,
 * a non-breaking space, a trailing full stop. None of those is a different
 * headline, and a comparison that says they are would leave the duplicate on
 * screen for most of the publishers this exists for.
 *
 * Nor is a full-width sign another letter than the plain one: a Japanese
 * site's feed had "B＆M", typed so, and its page "B&M" (Szept 1102). NFKC
 * makes those one, as well as the spaces of all widths.
 */
internal fun normalizedHeading(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFKC)
        .replace('\u2018', '\'')
        .replace('\u2019', '\'')
        .replace('\u201C', '"')
        .replace('\u201D', '"')
        .replace('\u2013', '-')
        .replace('\u2014', '-')
        .lowercase()
        .replace(WHITESPACE_RUN, " ")
        .trim()
        .trim('.', ',', ':', ';', '-', '|')
        .trim()

/**
 * Where a part of the article is drawn, and what its links and pictures need.
 *
 * [add] puts one block - a run of text, a picture, a table - below those
 * before it: as an item of the article's own list, or in a table's cell. A
 * cell's pictures used to go to the list as well, from inside the drawing of
 * the table: they never showed (Szept 1006).
 */
private class Blocks(
    val baseUrl: String,
    @param:DrawableRes val imagePlaceholder: Int,
    val onLinkClick: (String) -> Unit,
    val add: (@Composable () -> Unit) -> Unit,
)

private fun LazyListScope.formatBody(
    element: Element,
    @DrawableRes imagePlaceholder: Int,
    onLinkClick: (String) -> Unit,
    baseUrl: String,
) {
    Blocks(baseUrl, imagePlaceholder, onLinkClick) { block -> item { block() } }
        .formatText(element.childNodes()) { bodyStyle() }
}

/** Draws [nodes] one below the other, their words in [style]. [tight] leaves out the blank lines at the end of a block. */
private fun Blocks.formatText(
    nodes: List<Node>,
    preFormatted: Boolean = false,
    tight: Boolean = false,
    style: @Composable () -> TextStyle,
) {
    val composer = TextComposer { paragraphBuilder ->
        add {
            val dimens = LocalDimens.current
            val whole = paragraphBuilder.toComposableAnnotatedString()
            val paragraph = if (tight) whole.subSequence(0, whole.text.trimEnd().length) else whole

            WithBidiDeterminedLayoutDirection(paragraph.text) {
                // Each link is its own tappable span, so a tap anywhere else
                // in the paragraph is left to text selection. The address
                // still goes through onLinkClick and its scheme checks.
                val openLink by rememberUpdatedState(onLinkClick)
                val linked = remember(paragraph) { withLinks(paragraph) { openLink(it) } }
                Text(
                    text = linked,
                    style = style().asWritten(),
                    modifier = Modifier.width(dimens.maxContentWidth)
                )
            }
        }
    }

    composer.appendTextChildren(nodes, this, preFormatted)

    composer.terminateCurrentText()
}

private fun Blocks.formatCodeBlock(element: Element) {
    val composer = TextComposer { paragraphBuilder ->
        add {
            val dimens = LocalDimens.current
            val scrollState = rememberScrollState()
            Surface(
                color = codeBlockBackground(),
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .width(dimens.maxContentWidth)
                    .padding(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .horizontalScroll(state = scrollState)
                        .padding(8.dp)
                ) {
                    Text(
                        text = paragraphBuilder.toComposableAnnotatedString(),
                        style = codeBlockStyle(),
                        softWrap = false
                    )
                }
            }
        }
    }

    composer.appendTextChildren(element.childNodes(), this, preFormatted = true)

    composer.terminateCurrentText()
}

private fun TextComposer.appendTextChildren(
    nodes: List<Node>,
    blocks: Blocks,
    preFormatted: Boolean = false,
) {
    for (node in nodes) {
        when (node) {
            is TextNode -> {
                if (preFormatted) {
                    appendAsIs(node.wholeText)
                } else {
                    node.appendCorrectlyNormalizedWhiteSpace(
                        this,
                        stripLeading = endsWithWhitespace
                    )
                }
            }

            is Element  -> appendElement(node, blocks, preFormatted)
        }
    }
}

private fun TextComposer.appendElement(element: Element, blocks: Blocks, preFormatted: Boolean) {
    fun inside() = appendTextChildren(element.childNodes(), blocks, preFormatted)

    when (val tag = element.tagName()) {
        "div"                    -> when {
            // Readability4j wraps loose words in p and div tags for its own
            // sums. They screw up formatting.
            element.hasClass("readability-styled") -> inside()

            element.hasClass("blockextract")       -> withParagraph {
                withComposableStyle(style = { blockQuoteStyle() }) { inside() }
            }

            element.attr("role") == "alert"        -> withParagraph {
                withComposableStyle(
                    style = { SpanStyle(color = MaterialTheme.colorScheme.error) }
                ) { inside() }
            }

            else                                   -> withParagraph { inside() }
        }

        "p"                      -> if (element.hasClass("readability-styled")) inside() else withParagraph { inside() }

        "br"                     -> if (preFormatted) append('\n') else breakLine()

        // With its links, line breaks and pictures, which were left out
        // (Szept 1006). A caption is set as one: small and quiet, directly
        // under its picture, not like the first sentence of the article.
        "h1", "h2", "h3", "h4", "h5", "h6", "caption", "figcaption" -> withParagraph {
            withComposableStyle(
                style = { headingStyle(tag).toSpanStyle() },
                lineHeight = if (tag in LARGE_HEADINGS) ({ headingStyle(tag).lineHeight }) else null,
            ) { inside() }
        }

        "strong", "b"            -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { inside() }
        "i", "em", "cite", "dfn" -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { inside() }
        "tt"                     -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) { inside() }
        "u"                      -> withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) { inside() }
        "sup"                    -> withStyle(SpanStyle(baselineShift = BaselineShift.Superscript)) { inside() }
        "sub"                    -> withStyle(SpanStyle(baselineShift = BaselineShift.Subscript)) { inside() }
        "font"                   -> withStyle(SpanStyle(fontFamily = element.attr("face").asFontFamily())) { inside() }
        "del", "s", "strike"     -> withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) { inside() }
        "mark"                   -> withComposableStyle(
            style = { SpanStyle(background = MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)) }
        ) { inside() }

        "pre"                    -> appendTable { blocks.formatCodeBlock(element) }

        "code"                   -> if (element.parent()?.tagName() == "pre") {
            appendTable { blocks.formatCodeBlock(element) }
        } else {
            // inline code
            withComposableStyle(style = { codeInlineStyle() }) { inside() }
        }

        "blockquote"             -> withParagraph {
            withComposableStyle(style = { blockQuoteStyle() }) { inside() }
        }

        "a"                      -> {
            val address = element.attr("abs:href")
            when {
                // A heading's link to its own place on the page, which is no
                // place here: its words stay, a lone "#" goes.
                isHeadingAnchor(element, address, blocks.baseUrl) ->
                    if (element.text().any(Char::isLetterOrDigit)) inside()

                // The name of a place on the page, or a button's script.
                !isViewable(address) -> inside()

                else                 -> withComposableStyle(style = { linkTextStyle().toSpanStyle() }) {
                    withAnnotation("URL", address) { inside() }
                }
            }
        }

        "img"                    -> handleImage(element, blocks)
        "ul", "ol"               -> appendList(element, blocks, preFormatted)
        // Outside any list, as some pages leave them.
        "li"                     -> appendListItem(element, "•", blocks, preFormatted)
        "table"                  -> handleTable(element, blocks, preFormatted)
        "iframe"                 -> getVideo(element.attr("abs:src"))?.let { handleVideo(it.imageUrl, it.link, blocks) }
        "video"                  -> handleVideo(
            picture = usableImageUrl(element.attr("abs:poster")),
            // The article's own page when the video names no file.
            link = videoFile(element) ?: blocks.baseUrl,
            blocks = blocks,
        )

        "rt"                     -> {
            append(" (")
            inside()
            append(")")
        }

        // The brackets for browsers that can't set ruby text; "rt" has them.
        "rp"                     -> {}

        "q"                      -> {
            val inQuote = element.parent()?.closest("q") != null
            append(if (inQuote) "‘" else "“")
            inside()
            append(if (inQuote) "’" else "”")
        }

        "abbr"                   -> withAnnotation("TOOLTIP", element.attr("title")) { inside() }

        // A term and, close under it, what it means.
        "dt"                     -> withParagraph { withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { inside() } }
        "dd"                     -> {
            ensureSingleNewline()
            inside()
            endBlock()
        }

        "hr"                     -> appendTable { blocks.add { ArticleDivider() } }

        // An icon's own name, "Facebook" or "Loader", is not a word of the
        // article, and there is nothing here to draw the icon with.
        "svg"                    -> {}

        in PLAIN_BLOCKS          -> withParagraph { inside() }

        else                     -> inside()
    }
}

/** Tags a browser starts a new line for, with no look of their own. */
private val PLAIN_BLOCKS = setOf(
    "address", "article", "aside", "center", "details", "dir", "dl", "fieldset", "figure", "footer", "form",
    "header", "hgroup", "legend", "main", "menu", "nav", "section", "summary",
)

@Composable
private fun headingStyle(tag: String): TextStyle = when (tag) {
    "h1"            -> MaterialTheme.typography.headlineMedium
    "h2"            -> MaterialTheme.typography.headlineSmall
    "h3"            -> MaterialTheme.typography.titleLarge
    "h4", "caption" -> MaterialTheme.typography.titleMedium
    "h5"            -> MaterialTheme.typography.titleSmall
    "h6"            -> MaterialTheme.typography.labelLarge
    else            -> MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Larger than the text around them: in its line height, their lines ran into each other (Szept 1102). */
private val LARGE_HEADINGS = setOf("h1", "h2", "h3")

/** Whether [link], to [address], is a heading's link to its own place on the [page] it stands on. */
private fun isHeadingAnchor(link: Element, address: String, page: String): Boolean =
    '#' in address && address.substringBefore('#') == page.substringBefore('#') &&
        link.closest("h1, h2, h3, h4, h5, h6") != null

/**
 * A list, its items numbered as the page numbers them.
 *
 * What else stands between the items is drawn as well: a list inside a list
 * is often put there, next to its item instead of in it, and was left out.
 */
private fun TextComposer.appendList(list: Element, blocks: Blocks, preFormatted: Boolean) {
    val numbered = list.tagName() == "ol"
    val step = if (list.hasAttr("reversed")) -1 else 1
    var number = list.attr("start").trim().toIntOrNull()
        ?: if (step < 0) list.children().count { it.tagName() == "li" } else 1
    for (node in list.childNodes()) {
        if (node is Element && node.tagName() == "li") {
            node.attr("value").trim().toIntOrNull()?.let { number = it }
            appendListItem(node, if (numbered) "$number." else "•", blocks, preFormatted)
            number += step
        } else {
            appendTextChildren(listOf(node), blocks, preFormatted)
        }
    }
}

private val LIST_INDENT = "\u00A0".repeat(6)
private const val MAX_LIST_INDENTS = 4

private fun TextComposer.appendListItem(item: Element, marker: String, blocks: Blocks, preFormatted: Boolean) {
    // One in a list within a list starts further in, so that it's seen what it belongs to.
    val within = item.parents().count { it.tagName() == "ul" || it.tagName() == "ol" } - 1
    withParagraph {
        // no break space
        putBeforeWords(LIST_INDENT.repeat(within.coerceIn(0, MAX_LIST_INDENTS)) + "$marker\u00A0")
        appendTextChildren(item.childNodes(), blocks, preFormatted)
        dropMarker()
    }
}

private fun TextComposer.handleImage(
    element: Element,
    blocks: Blocks,
) {
    val imageCandidates = getImageSource(blocks.baseUrl, element)
    val stated = statedAspectRatio(element)
    if (imageCandidates.hasImage) {
        // Some sites are silly and insert formatting in alt text
        val alt = stripHtml(element.attr("alt"))
        val link = currentLink()?.takeIf { it.isNotBlank() }
        val video = link?.let { getLinkedVideo(it) }
        appendImage(onLinkClick = blocks.onLinkClick) { onClick ->
            blocks.add {
                val dimens = LocalDimens.current
                // A tap enlarges the picture; its link, if it sat in one, is a
                // button on the viewer. Without a viewer, as before.
                val viewer = LocalPictureViewer.current
                val viewerContext = LocalContext.current
                // One that will never come leaves no loading picture behind.
                var gone by rememberSaveable { mutableStateOf(false) }
                if (gone) {
                    // The way to a video stays, though its preview is gone.
                    if (video != null) VideoTile(video.imageUrl, video.link, blocks)
                    return@add
                }
                Column(
                    modifier = Modifier
                        .width(dimens.maxContentWidth)
                ) {
                    DisableSelection {
                        BoxWithConstraints(
                            modifier = Modifier
                                .clip(RectangleShape)
                                .clickable(
                                    enabled = viewer != null || onClick != null
                                ) {
                                    if (viewer != null) {
                                        val largest = imageCandidates.largestUrl()
                                        val kept = SavedImages.local(
                                            viewerContext.filesDir,
                                            listOf(largest) + imageCandidates.allUrls(),
                                        )
                                        viewer(PictureRequest(kept ?: largest, alt.ifBlank { null }, link))
                                    } else {
                                        onClick?.invoke()
                                    }
                                }
                                .fillMaxWidth()
                            // This makes scrolling a pain, find a way to solve that
//                                            .pointerInput("imgzoom") {
//                                                detectTransformGestures { centroid, pan, zoom, rotation ->
//                                                    val z = zoom * scale.value
//                                                    scale.value = when {
//                                                        z < 1f -> 1f
//                                                        z > 3f -> 3f
//                                                        else -> z
//                                                    }
//                                                }
//                                            }
                        ) {
                            val imageWidth = maxImageWidth()
                            // Zero until the box has been measured, and Coil refuses a zero
                            // dimension with an IllegalArgumentException thrown from inside the
                            // request builder - no fetch, no retry, just the error placeholder.
                            // Skipping the frame costs nothing: BoxWithConstraints recomposes
                            // with the real width and the picture arrives then.
                            // `hasImage` above is a cheap pre-check on the
                            // attributes, not a promise of an address: a srcset
                            // whose candidates all carry descriptors this cannot
                            // parse, next to an empty src, satisfies it and
                            // resolves to nothing. Coil then reports
                            // `IllegalArgumentException: Invalid URL ""`, which
                            // is what the device report showed. The resolved
                            // address is the thing worth testing, so it is.
                            val src = imageCandidates.getBestImageForMaxSize(
                                pixelDensity = pixelDensity(),
                                maxWidth = imageWidth.coerceAtLeast(1),
                            )
                            // The width the picture decoded at, once it has. Coil
                            // decodes no larger than the source at INEXACT, so for a
                            // small image this is the image's own size.
                            var decodedWidth by remember(src) { mutableIntStateOf(0) }
                            // A saved article's picture, kept on the phone, if
                            // there is one under any address this image offers:
                            // what makes Read later readable offline. See
                            // SavedImages.
                            val context = LocalContext.current
                            val kept = remember(src) {
                                SavedImages.local(context.filesDir, listOf(src) + imageCandidates.allUrls())
                            }
                            if (imageWidth > 0 && src.isNotBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(LocalContext.current)
                                    .data(kept ?: src)
                                    .placeholder(blocks.imagePlaceholder)
                                    .error(blocks.imagePlaceholder)
                                    // No fade from the one to the other: it gives both
                                    // the wider shape of the two, and kept the picture
                                    // smaller than its place after it was over, a square
                                    // one at 56 % of its width (Szept 1166).
                                    .crossfade(false)
                                    .scale(Scale.FIT)
                                    // Up to four times as tall as wide: a square limit
                                    // squeezed a tall picture (a column of Reddit
                                    // comments) into the width as its height, and
                                    // drew it blurred at full width (sheet 71). An
                                    // infographic taller than that is still bounded.
                                    .size(imageWidth, imageWidth * MAX_IMAGE_TALLNESS)
                                    .precision(Precision.INEXACT)
                                    .tag(ImageSurface::class.java, ImageSurface.Article)
                                    .build(),
                                // The shape the page states, when it states one:
                                // the space is right before the picture arrives,
                                // nothing jumps, and Fit never cuts it (sheet 71).
                                contentScale = if (stated != null) ContentScale.Fit else ContentScale.FillWidth,
                                contentDescription = alt,
                                onError = { state -> gone = neverComes(state.result.throwable) },
                                onSuccess = { state ->
                                    decodedWidth = state.painter.intrinsicSize.width
                                        .takeIf { it.isFinite() }?.roundToInt() ?: 0
                                },
                                modifier = Modifier
                                    .articleImageWidth(decodedWidth, imageWidth, statedWidth(element), element.hasAttr(IS_COMIC))
                                    .then(if (stated != null) Modifier.aspectRatio(stated) else Modifier)
                            )
                            }
                        }
                    }

                    // No caption from the alt text. Alt is the picture described
                    // for someone who cannot see it - it is the contentDescription
                    // above, which is where TalkBack reads it - and no browser
                    // draws it under an image that loaded. Drawn here it
                    // described the photograph in words directly beneath the
                    // photograph ("Two jackets shown close-up: one is orange and
                    // brown with a visible BEAMS logo...") and then the page's
                    // real caption or credit followed it, so most images carried
                    // two. The page's <figcaption> is the caption; see the
                    // "figcaption" branch.

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

/**
 * Whether a picture that failed will fail again: the server refuses it or
 * doesn't have it, or it is of a kind this phone can't draw. One that failed
 * for want of a connection keeps its place, and comes the next time.
 */
internal fun neverComes(failure: Throwable): Boolean = when (failure) {
    is HttpException         -> failure.response.code in 400..499 && failure.response.code !in TRY_AGAIN
    is IllegalStateException -> "null bitmap" in failure.message.orEmpty()
    else                     -> false
}

/** Too slow, too early, too many: not "no". */
private val TRY_AGAIN = setOf(408, 425, 429)

/**
 * A table, or the page's layout made with one.
 *
 * With one cell to a row, or one that has anything in it, nothing stands
 * beside anything else: it is no table but a frame around part of the
 * article, and is drawn as the article is, full width, pictures and all.
 */
private fun TextComposer.handleTable(element: Element, blocks: Blocks, preFormatted: Boolean) {
    val rows = element.children()
        .filter { e -> e.tagName() == "thead" || e.tagName() == "tbody" || e.tagName() == "tfoot" }
        .flatMap { section -> section.children().filter { it.tagName() == "tr" } }
        .map { row -> row.children().filter { it.tagName() == "td" || it.tagName() == "th" } }

    element.children().filter { it.tagName() == "caption" }.forEach { appendElement(it, blocks, preFormatted) }

    val filled = rows.map { row -> row.filter(::hasContent) }
    if (filled.all { it.size <= 1 }) {
        filled.flatten().forEach { cell -> withParagraph { appendTextChildren(cell.childNodes(), blocks, preFormatted) } }
        return
    }

    appendTable {
        val cells = rows.map { row -> row.map { blocks.formatCell(it, preFormatted) } }
        blocks.add { Table(cells) }
    }
}

/** Whether anything in [cell] is drawn. */
private fun hasContent(cell: Element): Boolean =
    cell.text().isNotBlank() || cell.selectFirst("img, video, iframe, hr") != null

/** A picture in a table needs this much of its column, in dp, unless the page draws it smaller. */
private const val PICTURE_IN_CELL = 80

private fun Blocks.formatCell(cell: Element, preFormatted: Boolean): TableCell {
    val content = mutableListOf<@Composable () -> Unit>()
    Blocks(baseUrl, imagePlaceholder, onLinkClick) { content += it }
        .formatText(cell.childNodes(), preFormatted, tight = true) { MaterialTheme.typography.bodyMedium }
    return TableCell(
        content = content,
        // 0 is allowed there, and no width at all crashed the article (Szept
        // 999). A browser stops at 1000 too.
        colspan = (cell.attr("colspan").trim().toIntOrNull() ?: 1).coerceIn(1, 1000),
        rowspan = (cell.attr("rowspan").trim().toIntOrNull() ?: 1).coerceIn(1, 1000),
        text = cell.text(),
        picture = cell.select("img, video, iframe").maxOfOrNull { it.attr("width").trim().toIntOrNull() ?: PICTURE_IN_CELL }
            ?.coerceIn(0, PICTURE_IN_CELL)?.toFloat() ?: 0f,
    )
}

/** The file a video plays, its own or its first `source`'s, an mp4 before the others; null when it names none. */
private fun videoFile(video: Element): String? {
    val files = (listOf(video) + video.select("source"))
        .filter { isBrowsable(it.attr("abs:src")) }
        .sortedByDescending { "mp4" in it.attr("type") || it.attr("abs:src").substringBefore('?').endsWith(".mp4") }
    return files.firstOrNull()?.attr("abs:src")
}

/**
 * A video: its [picture] or a plain tile, with a play button. A tap opens
 * [link] outside Whisper, in the app or browser that plays it.
 */
private fun TextComposer.handleVideo(picture: String?, link: String, blocks: Blocks) {
    appendImage(onLinkClick = blocks.onLinkClick) {
        blocks.add { VideoTile(picture, link, blocks) }
    }
}

/** See [handleVideo]. */
@Composable
private fun VideoTile(picture: String?, link: String, blocks: Blocks) {
    val dimens = LocalDimens.current
    val play = stringResource(R.string.touch_to_play_video)
    Column(
        modifier = Modifier
            .width(dimens.maxContentWidth)
    ) {
        DisableSelection {
            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { blocks.onLinkClick(link) }
                    .semantics { contentDescription = play }
            ) {
                val imageWidth = maxImageWidth()
                // Zero until the box has been measured, and Coil refuses a zero
                // dimension with an IllegalArgumentException thrown from inside the
                // request builder - no fetch, no retry, just the error placeholder.
                // Skipping the frame costs nothing: BoxWithConstraints recomposes
                // with the real width and the picture arrives then.
                if (imageWidth > 0 && picture != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(picture)
                            .scale(Scale.FIT)
                            .size(imageWidth)
                            .precision(Precision.INEXACT)
                            .tag(ImageSurface::class.java, ImageSurface.Article)
                            .build(),
                        // Cuts the black bars YouTube puts above and below.
                        contentScale = ContentScale.Crop,
                        contentDescription = null,
                        modifier = Modifier.matchParentSize()
                    )
                }

                // Play button overlay
                Icon(
                    imageVector = Phosphor.Play,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(48.dp)
                        .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                        .padding(8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = play,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ArticleDivider() {
    HorizontalDivider(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    )
}

private fun String.asFontFamily(): FontFamily? = when (this.lowercase()) {
    "monospace"  -> FontFamily.Monospace
    "serif"      -> FontFamily.Serif
    "sans-serif" -> FontFamily.SansSerif
    else         -> null
}

@Preview
@Composable
private fun TestIt() {
    val context = LocalContext.current
    val html = """
        <p>In Gimp you go to <em>Image</em> in the top menu bar and select <em>Mode</em> followed by <em>Indexed</em>. Now you see a popup where you can select the number of colors for a generated optimum palette.</p> <p>You&rsquo;ll have to experiment a little because it will depend on your image.</p> <p>I used this approach to shrink the size of the cover image in <a href="https://cowboyprogrammer.org/2016/08/zopfli_all_the_things/">the_zopfli post</a> from a 37KB (JPG) to just 15KB (PNG, all PNG sizes listed include Zopfli compression btw).</p> <h2 id="straight-jpg-to-png-conversion-124kb">Straight JPG to PNG conversion: 124KB</h2> <p><img src="https://cowboyprogrammer.org/images/2017/10/zopfli_all_the_things.png" alt="PNG version RGB colors" /></p> <p>First off, I exported the JPG file as a PNG file. This PNG file had a whopping 124KB! Clearly there was some bloat being stored.</p> <h2 id="256-colors-40kb">256 colors: 40KB</h2> <p>Reducing from RGB to only 256 colors has no visible effect to my eyes.</p> <p><img src="https://cowboyprogrammer.org/images/2017/10/zopfli_all_the_things_256.png" alt="256 colors" /></p> <h2 id="128-colors-34kb">128 colors: 34KB</h2> <p>Still no difference.</p> <p><img src="https://cowboyprogrammer.org/images/2017/10/zopfli_all_the_things_128.png" alt="128 colors" /></p> <h2 id="64-colors-25kb">64 colors: 25KB</h2> <p>You can start to see some artifacting in the shadow behind the text.</p> <p><img src="https://cowboyprogrammer.org/images/2017/10/zopfli_all_the_things_64.png" alt="64 colors" /></p> <h2 id="32-colors-15kb">32 colors: 15KB</h2> <p>In my opinion this is the sweet spot. The shadow artifacting is barely noticable but the size is significantly reduced.</p> <p><img src="https://cowboyprogrammer.org/images/2017/10/zopfli_all_the_things_32.png" alt="32 colors" /></p> <h2 id="16-colors-11kb">16 colors: 11KB</h2> <p>Clear artifacting in the text shadow and the yellow (fire?) in the background has developed an outline.</p> <p><img src="https://cowboyprogrammer.org/images/2017/10/zopfli_all_the_things_16.png" alt="16 colors" /></p> <h2 id="8-colors-7-3kb">8 colors: 7.3KB</h2> <p>The broom has shifted in color from a clear brown to almost grey. Text shadow is just a grey blob at this point. Even clearer outline developed on the yellow background.</p> <p><img src="https://cowboyprogrammer.org/images/2017/10/zopfli_all_the_things_8.png" alt="8 colors" /></p> <h2 id="4-colors-4-3kb">4 colors: 4.3KB</h2> <p>Interestingly enough, I think 4 colors looks better than 8 colors. The outline in the background has disappeared because there&rsquo;s not enough color spectrum to render it. The broom is now black and filled areas tend to get a white separator to the outlines.</p> <p><img src="https://cowboyprogrammer.org/images/2017/10/zopfli_all_the_things_4.png" alt="4 colors" /></p> <h2 id="2-colors-2-4kb">2 colors: 2.4KB</h2> <p>Well, at least the silhouette is well defined at this point I guess.</p> <p><img src="https://cowboyprogrammer.org/images/2017/10/zopfli_all_the_things_2.png" alt="2 colors" /></p> <hr/> <p>Other posts in the <b>Migrating from Ghost to Hugo</b> series:</p> <ul class="series"> <li>2016-10-21 &mdash; Reduce the size of images even further by reducing number of colors with Gimp </li> <li>2016-08-26 &mdash; <a href="https://cowboyprogrammer.org/2016/08/zopfli_all_the_things/">Compress all the images!</a> </li> <li>2016-07-25 &mdash; <a href="https://cowboyprogrammer.org/2016/07/migrating_from_ghost_to_hugo/">Migrating from Ghost to Hugo</a> </li> </ul>
    """.trimIndent()

    html.byteInputStream().use { stream ->
        LazyColumn {
            htmlFormattedText(
                inputStream = stream,
                baseUrl = "https://cowboyprogrammer.org",
                imagePlaceholder = R.drawable.placeholder_image_article_day,
                onLinkClick = context::launchView
            )
        }
    }
}

@Composable
private fun pixelDensity() = with(LocalDensity.current) {
    density
}

@Composable
/**
 * How wide to decode an article's image, or zero if that is not known yet.
 *
 * Zero is a real answer and has to be handled by the caller. A
 * `BoxWithConstraints` can be measured with no width - during a lazy list's
 * first pass, or while a pane is collapsed - and `maxWidth.toPx()` is then 0.
 *
 * Coil refuses it: `Dimension.Pixels` carries `require(px > 0)` and throws
 * `IllegalArgumentException("px must be > 0.")` from inside the request
 * builder, before any fetch is attempted. The request never runs, the error
 * placeholder is drawn, and nothing anywhere says why - which is how article
 * images came to show Whisper's own placeholder while the same article in a
 * browser showed the photograph. It took the image trace counting failures to
 * see it at all.
 */
fun BoxWithConstraintsScope.maxImageWidth() = with(LocalDensity.current) {
    maxWidth.toPx().roundToInt().coerceAtMost(2000).coerceAtLeast(0)
}

/**
 * How wide to draw an article image: the column, unless that would stretch it.
 *
 * Every image filled the column whatever its size, so a byline's avatar -
 * The Verge's and How-To Geek's are both around a hundred pixels - was blown
 * up to the full width of the phone, blurred, and read as the article's
 * photograph. No picture gains anything from being drawn at more than twice
 * the pixels it has, so past that it is drawn at its own size instead.
 *
 * Full width until the decode says otherwise, so a photograph never starts
 * small and grows; only an image that turns out to be small shrinks, once.
 */
@Composable
private fun Modifier.articleImageWidth(decodedPx: Int, columnPx: Int, stated: Float?, comic: Boolean): Modifier =
    if (isTooSmallToStretch(decodedPx, columnPx)) {
        with(LocalDensity.current) { 
            // A comic as large as a browser draws it: a pixel of the picture to each of the page's.
            val width = if (comic) smallImageWidth(decodedPx, decodedPx.dp.toPx(), MAX_COMIC_UPSCALE)
            else smallImageWidth(decodedPx, stated?.dp?.toPx())
            width(width.toDp())
         }
    } else {
        fillMaxWidth()
    }

/**
 * How wide a picture too small for the column is drawn: as wide as its page
 * says, as a browser does, but never past [MAX_IMAGE_UPSCALE] times its own
 * pixels, nor below them. A gallery's previews were specks on a phone with
 * several pixels to each of the page's (Szept 1166).
 */
internal fun smallImageWidth(decodedPx: Int, statedPx: Float?, most: Int = MAX_IMAGE_UPSCALE): Int =
    (statedPx?.roundToInt() ?: 0).coerceIn(decodedPx, decodedPx * most)

/** The width a picture's page gives it, in the page's own pixels, if it does. */
private fun statedWidth(img: Element): Float? =
    img.attr("width").trim().removeSuffix("px").toFloatOrNull()?.takeIf { it >= MIN_STATED_PX }

/**
 * [paragraph] with each "URL" annotation made a link that calls [open] with
 * its address. The paragraph's own styling, link colour included, is kept.
 */
internal fun withLinks(paragraph: AnnotatedString, open: (String) -> Unit): AnnotatedString {
    // Not one without words, around a picture or nothing at all.
    val urls = paragraph.getStringAnnotations("URL", 0, paragraph.length)
        .filter { paragraph.text.substring(it.start, it.end).isNotBlank() }
    if (urls.isEmpty()) return paragraph
    return buildAnnotatedString {
        append(paragraph)
        urls.forEach { url ->
            addLink(LinkAnnotation.Clickable(url.item) { open(url.item) }, url.start, url.end)
        }
    }
}

/** Whether filling [columnPx] would stretch a [decodedPx]-wide image past [MAX_IMAGE_UPSCALE]x. */
internal fun isTooSmallToStretch(decodedPx: Int, columnPx: Int): Boolean =
    decodedPx > 0 && columnPx > 0 && decodedPx * MAX_IMAGE_UPSCALE < columnPx

/** How many times taller than the column is wide a body picture decodes at most. */
internal const val MAX_IMAGE_TALLNESS = 4

/** The most an article image is ever enlarged to fill the column. */
internal const val MAX_IMAGE_UPSCALE = 2

/** And a comic: xkcd's, 300 pixels wide, couldn't be read at its own size (Szept 1167). */
private const val MAX_COMIC_UPSCALE = 3

/**
 * Gets the url to the image in the <img> tag - could be from srcset or from src
 */
internal fun getImageSource(baseUrl: String, element: Element) = ImageCandidates(
    baseUrl = baseUrl,
    srcSet = element.attr("srcset"),
    absSrc = element.attr("abs:src"),
)

internal class ImageCandidates(
    val baseUrl: String,
    val srcSet: String,
    val absSrc: String
) {
    val hasImage: Boolean = srcSet.isNotBlank() || absSrc.isNotBlank()

    /** Every address on offer, resolved: each srcset candidate, then the src. */
    fun allUrls(): List<String> =
        (srcSetCandidates(srcSet)
            .map { it.first }
            .map { StringUtil.resolve(baseUrl, it) }
            .toList() + listOf(absSrc).filter { it.isNotBlank() }.map { StringUtil.resolve(baseUrl, it) })
            .distinct()

    /**
     * The largest size on offer, for showing the picture full screen: the
     * srcset candidate with the widest "w" or highest "x", else the src.
     */
    fun largestUrl(): String {
        val largest = srcSetCandidates(srcSet).maxByOrNull { (_, descriptor) ->
            sizeIn(descriptor)?.times(if (descriptor.orEmpty().endsWith("x", ignoreCase = true)) 1000f else 1f) ?: 0f
        }?.first
        return StringUtil.resolve(baseUrl, largest ?: absSrc).ifBlank { absSrc }
    }

    /**
     * Might throw if hasImage returns false
     */
    fun getBestImageForMaxSize(maxWidth: Int, pixelDensity: Float): String {
        val setCandidate = srcSetCandidates(srcSet)
            .map { (url, descriptor) -> listOfNotNull(url, descriptor) }
            .fold(100f to "") { acc, candidate ->
                val candidateSize = if (candidate.size == 1) {
                    // Assume it corresponds to 1x pixel density
                    1.0f / pixelDensity
                } else {
                    val descriptor = candidate.last()
                    // One with an odd size is passed over: "640W", "w" and "1X"
                    // each crashed the article (Szept 999).
                    val size = sizeIn(descriptor) ?: return@fold acc
                    when {
                        descriptor.endsWith("w", ignoreCase = true) -> {
                            size / maxWidth.toFloat()
                        }

                        descriptor.endsWith("x", ignoreCase = true) -> {
                            size / pixelDensity
                        }

                        else                                        -> {
                            return@fold acc
                        }
                    }
                }

                if (abs(candidateSize - 1.0f) < abs(acc.first - 1.0f)) {
                    candidateSize to candidate.first()
                } else {
                    acc
                }
            }
            .second

        if (setCandidate.isNotBlank()) {
            return StringUtil.resolve(baseUrl, setCandidate)
        }
        return StringUtil.resolve(baseUrl, absSrc)
    }
}

private val SpaceRegex = Regex("\\s+")

/** The first address a picture's `srcset` offers, or blank. */
private fun firstSrcSetAddress(img: Element): String =
    srcSetCandidates(img.attr("srcset")).firstOrNull()?.first.orEmpty()

/** The number in a srcset's "640w" or "2x", or null when it holds none. */
private fun sizeIn(descriptor: String?): Float? =
    descriptor?.dropLast(1)?.toFloatOrNull()?.takeIf { it > 0f }

/**
 * The candidates in a `srcset`: each address with its descriptor ("640w",
 * "2x"), or none.
 *
 * Split as browsers split it, not on every comma. An address may hold commas
 * of its own - WordPress sizes pictures with `?resize=640,480` - and it is the
 * whitespace after the address that ends it. Splitting on commas made
 * `…?resize=640` and `480` of one candidate, and when the reader chose the
 * second it drew a picture called "480", which is nothing: SoraNews24's
 * pictures came up as the placeholder.
 */
internal fun srcSetCandidates(srcSet: String): List<Pair<String, String?>> {
    val candidates = mutableListOf<Pair<String, String?>>()
    var at = 0
    while (at < srcSet.length) {
        while (at < srcSet.length && (srcSet[at].isWhitespace() || srcSet[at] == ',')) at++
        if (at >= srcSet.length) break
        val urlStart = at
        while (at < srcSet.length && !srcSet[at].isWhitespace()) at++
        var url = srcSet.substring(urlStart, at)
        if (url.endsWith(',')) {
            // An address with no descriptor, ended by the comma.
            candidates += url.trimEnd(',') to null
            continue
        }
        val descriptorStart = at
        while (at < srcSet.length && srcSet[at] != ',') at++
        val descriptor = srcSet.substring(descriptorStart, at).trim().ifEmpty { null }
        candidates += url to descriptor?.split(SpaceRegex)?.first()
        at++
    }
    return candidates.filter { it.first.isNotBlank() }
}

/**
 * Can't use JSoup's text() method because that strips invisible characters
 * such as ZWNJ which are crucial for several languages.
 */
fun TextNode.appendCorrectlyNormalizedWhiteSpace(
    builder: TextComposer,
    stripLeading: Boolean
) {
    val string = wholeText

    var reachedNonWhite = false
    var lastWasWhite = false
    var i = 0
    while (i < string.length) {
        val code = string.codePointAt(i)

        // Unicode smileys are an example of where toChar() won't work. Needs to be String.
        val char = String(intArrayOf(code), 0, 1)
        i += Character.charCount(code)

        lastWasWhite = if (isCollapsableWhiteSpace(char)) {
            if (!(stripLeading && !reachedNonWhite || lastWasWhite)) {
                builder.append(' ')
            }
            true
        } else {
            reachedNonWhite = true
            builder.append(char)
            false
        }
    }
}

private const val space = ' '
private const val tab = '\t'
private const val linefeed = '\n'
private const val carriageReturn = '\r'

// 12 is form feed which as no escape in kotlin
private const val formFeed = 12.toChar()

// 160 is &nbsp; (non-breaking space). Not in the spec but expected.
private const val nonBreakableSpace = 160.toChar()

private fun isCollapsableWhiteSpace(c: String) =
    c.firstOrNull()?.let { isCollapsableWhiteSpace(it) } ?: false

private fun isCollapsableWhiteSpace(c: Char) =
    c == space || c == tab || c == linefeed || c == carriageReturn || c == formFeed || c == nonBreakableSpace

/**
 * Super basic function to strip html formatting from alt-texts.
 */
fun stripHtml(html: String): String {
    val result = StringBuilder()

    var skipping = false

    for (char in html) {
        if (!skipping) {
            if (char == '<') {
                skipping = true
            } else {
                result.append(char)
            }
        } else {
            if (char == '>') {
                skipping = false
            } else {
                // Skipping char
            }
        }
    }

    return result.toString()
}
