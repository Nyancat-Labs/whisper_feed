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
package com.saulhdev.feeder.utils


/**
 * What scheme an address names, decided without `android.net.Uri`.
 *
 * Two reasons for not using the platform parser. It is a stub in a unit test -
 * every method throws "not mocked" - so a check written with it can only be
 * verified on a device, and these two checks are the ones standing between a
 * feed's contents and an intent leaving the app. And `Uri.parse` is lenient
 * where this needs to be strict: it will hand back a scheme for strings no
 * caller should be treating as addressable at all.
 *
 * RFC 3986: a scheme is a letter followed by letters, digits, `+`, `-` or `.`,
 * up to the first colon. Anything else - a leading space, a leading digit, no
 * colon, a colon inside a path - has no scheme, and is refused rather than
 * guessed at.
 */
fun schemeOf(url: String): String? {
    val colon = url.indexOf(':')
    if (colon <= 0) return null
    val scheme = url.substring(0, colon)
    if (!scheme[0].isLetter()) return null
    if (!scheme.all { it.isLetterOrDigit() || it == '+' || it == '-' || it == '.' }) return null
    return scheme.lowercase()
}

/**
 * Schemes an address reached from content may be opened with.
 *
 * Every caller is handing over a string somebody else wrote: an `<a href>`
 * inside an article body, a link on a page in the in-app browser, a URL out of
 * a feed. Firing ACTION_VIEW at whatever they put there makes the app a
 * general-purpose launcher for other people's URIs - a `content://` pointed at
 * a provider, a `file://` inside the app's own storage, an `android-app://`
 * aimed at another app's deep links.
 *
 * An allowlist rather than a list of things to block, because the interesting
 * schemes are always the ones nobody thought of.
 */
private val VIEWABLE_SCHEMES = setOf(
    "http", "https", "mailto", "tel", "sms", "geo", "market",
)

/** Whether [launchView][com.saulhdev.feeder.utils.extensions.launchView] will open this. */
fun isViewable(url: String): Boolean = schemeOf(url) in VIEWABLE_SCHEMES

/**
 * Whether an address is a web page's. Only http and https, which is stricter
 * than [isViewable] on purpose: those open in whichever app handles them.
 */
fun isBrowsable(url: String): Boolean = schemeOf(url).let { it == "http" || it == "https" }

/**
 * The address, if it is one an image can actually be fetched from; else null.
 *
 * `java.net.URL` is lenient in a way OkHttp is not. It accepts
 * `https:/wp-content/x.jpg` - one slash, so the path is read as the whole
 * address and the host is empty - and `https:///x.jpg`, and hands either back
 * as a perfectly good URL. A feed that writes its image paths like that got
 * them stored as the article's picture, and OkHttp then refused each one with
 * `Invalid URL host: ""` every time the card scrolled into view. One broken
 * address per article, and a scroll through a feed full of them, was sixty-six
 * failures in one device report.
 *
 * Anything that fails is no picture at all, which the card already knows how
 * to draw - the compact shape rather than an image box that is never filled.
 *
 * ## A character test, not a parse
 *
 * The feed's weighting reads every article's picture on every list build, so
 * this runs thousands of times a second while a list is changing, on an app
 * whose collector is already the bottleneck. Parsing each address into an
 * `HttpUrl` to ask for its host would allocate for every one of them. The two
 * shapes that break are both visible in the first characters - the scheme,
 * then something other than a slash where the host should begin - so that is
 * all that is read, and nothing is allocated.
 */
fun usableImageUrl(url: String?): String? =
    url?.takeIf { isFetchableImageUrl(it) && !isSvgAddress(it) && !isCounterAddress(it) }

/** A picture of one pixel that counts readers. The Conversation's stood on top of its articles (Szept 1182). */
private fun isCounterAddress(url: String): Boolean =
    url.endsWith("/count.gif", ignoreCase = true) || url.contains("/count.gif?", ignoreCase = true)

/**
 * A picture that belongs to the site's design and not to an article: one of
 * its WordPress theme (Prague Morning's newsletter, in every feed text), one
 * kept with its style sheets (the button on Reforma's photos), or what turns while a page loads (Amar Ujala) or stands there until then (CricTracker).
 */
internal fun isDesignAddress(url: String): Boolean = DESIGN_ADDRESS.containsMatchIn(url)

private val DESIGN_ADDRESS =
    Regex("""/wp-content/themes/|/css/[^?]*\.(?:png|gif)|/(?:throbber|spinner|loader|loading|ajax-loader)[-_.][^/?]*$|/(?:throbber|spinner|loader|loading)[-_.][^/?]*\?|[/-]placeholder\.(?:\w+\.)?(?:png|gif|jpe?g|webp)""", RegexOption.IGNORE_CASE)

/**
 * An address whose path ends in .svg or .svgz, query and fragment aside.
 *
 * Android has no SVG decoder of its own, so every one of these came back as
 * "BitmapFactory returned a null bitmap (served as svg+xml)" (Szept 563, 919).
 * Most feed SVGs are logos and icons rather than article photographs, so the
 * owner chose (21 December) to treat them as no picture, the card drawn
 * without one, rather than add a decoder. Read character by character, as
 * above: nothing is allocated.
 */
internal fun isSvgAddress(url: String): Boolean {
    var end = url.length
    val query = url.indexOf('?')
    if (query in 0 until end) end = query
    val fragment = url.indexOf('#')
    if (fragment in 0 until end) end = fragment
    return url.regionMatches(end - 4, ".svg", 0, 4, ignoreCase = true) ||
        url.regionMatches(end - 5, ".svgz", 0, 5, ignoreCase = true)
}

/** Where the big publishing systems keep their emoji and smileys: a character drawn as a picture, never an article's own. */
internal fun isEmojiAddress(url: String): Boolean = EMOJI_ADDRESS.containsMatchIn(url)

private val EMOJI_ADDRESS =
    Regex("""//s\.w\.org/images/core/emoji/|//abs\.twimg\.com/emoji/|/twemoji|/images/(?:emoji|smilies)/""", RegexOption.IGNORE_CASE)

internal fun isFetchableImageUrl(url: String): Boolean {
    val hostStart = when {
        url.startsWith("https://", ignoreCase = true) -> 8
        url.startsWith("http://", ignoreCase = true) -> 7
        else -> return false
    }
    if (url.length <= hostStart) return false
    val first = url[hostStart]
    return first != '/' && !first.isWhitespace()
}
