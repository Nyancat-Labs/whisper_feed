package com.saulhdev.feeder.utils

import org.ccil.cowan.tagsoup.HTMLSchema
import org.ccil.cowan.tagsoup.Parser
import org.xml.sax.Attributes
import org.xml.sax.ContentHandler
import org.xml.sax.InputSource
import org.xml.sax.Locator
import org.xml.sax.SAXException
import org.xml.sax.SAXNotRecognizedException
import org.xml.sax.SAXNotSupportedException
import java.io.IOException
import java.io.StringReader
import java.util.Stack

/**
 * TagSoup's HTMLSchema builds a large element table in its constructor, and the
 * converter used to build a fresh one for every article parsed. It is read-only
 * once constructed, so one shared instance serves every parse - including the
 * parallel ones a sync runs.
 */
private val sharedHtmlSchema: HTMLSchema by lazy { HTMLSchema() }

/**
 * [text] without the HTML that some feeds write into what should be plain: a
 * link in a photo credit, paragraphs in a picture's description. Only when it
 * holds a tag that is used there, so "a <b and c> d" and "<name@example.org>"
 * stay as they are.
 */
internal fun withoutMarkup(text: String): String =
    if (holdsMarkup(text)) HtmlToPlainTextConverter().convert(text) else text

internal fun holdsMarkup(text: String): Boolean = MARKUP.containsMatchIn(text)

private val MARKUP = Regex(
    """</?(a|p|br|b|i|u|em|strong|span|div|img|ul|ol|li)(\s+[\w-]+=[^<>]*)?\s*/?>""",
    RegexOption.IGNORE_CASE,
)

/** Each stands apart from its neighbours: the cells of a table ran into one word on a card. */
private val BLOCKS = setOf(
    "p", "div", "blockquote", "h1", "h2", "h3", "h4", "h5", "h6", "pre", "hr", "address",
    "table", "caption", "tr", "th", "td", "dl", "dt", "dd", "figure", "figcaption",
    "section", "article", "header", "footer", "aside", "main", "details", "summary",
)

private val SHARE = Regex("""(\b|_)(share|sharing|sharedaddy)(\b|_)""", RegexOption.IGNORE_CASE)
private val SHARE_NAMES = listOf("class", "id", "data-sanitized-class", "data-sanitized-id")
private const val LONGEST_SHARE_BUTTONS = 500

class HtmlToPlainTextConverter : ContentHandler {
    private val parser: Parser = Parser()
    private var builder: StringBuilder? = null
    private val listings = Stack<Listing>()
    private var ignoreCount = 0
    // An icon's own name, "Facebook" or "Loader", is not a word of the article.
    private val ignoredTags = listOf("style", "script", "svg")
    private var lastImageAlt: String? = null
    private var quotes = 0

    /** For each open element the length of the text where it began if it holds share buttons, or else null. */
    private val shares = Stack<Int?>()
    private var keepShares = false
    private var droppedShares = false

    private val isOrderedList: Boolean
        get() = listings.isNotEmpty() && listings.peek().ordered

    init {
        try {
            parser.setProperty(Parser.schemaProperty, sharedHtmlSchema)
            parser.contentHandler = this
        } catch (e: SAXNotRecognizedException) {
            throw RuntimeException(e)
        } catch (e: SAXNotSupportedException) {
            throw RuntimeException(e)
        }
    }

    /**
     * Converts HTML into plain text
     */
    fun convert(source: String): String {
        keepShares = false
        val text = read(source)
        if (text.isNotEmpty() || !droppedShares) return text
        // All of it was in there: not a row of buttons after all.
        keepShares = true
        return read(source)
    }

    private fun read(source: String): String {
        this.builder = StringBuilder()
        listings.clear()
        ignoreCount = 0
        lastImageAlt = null
        quotes = 0
        shares.clear()
        droppedShares = false

        try {
            parser.parse(InputSource(StringReader(source)))
        } catch (e: IOException) {
            // We are reading from a string. There should not be IO problems.
            throw RuntimeException(e)
        } catch (e: SAXException) {
            // TagSoup doesn't throw parse exceptions.
            throw RuntimeException(e)
        }

        // Replace non-breaking space (160) with normal space
        return builder!!.toString().replace(160.toChar(), ' ').trim()
    }

    override fun setDocumentLocator(locator: Locator) {
    }

    @Throws(SAXException::class)
    override fun startDocument() {
    }

    @Throws(SAXException::class)
    override fun endDocument() {
        // See test mentioning XKCD
        if (builder?.isEmpty() == true) {
            lastImageAlt?.let {
                builder?.append("[$lastImageAlt]")
            }
        }
    }

    @Throws(SAXException::class)
    override fun startPrefixMapping(prefix: String, uri: String) {
    }

    @Throws(SAXException::class)
    override fun endPrefixMapping(prefix: String) {
    }

    @Throws(SAXException::class)
    override fun startElement(
        uri: String,
        localName: String,
        qName: String,
        attributes: Attributes
    ) {
        shares.push(builder!!.length.takeIf { !keepShares && holdsShareButtons(attributes) })
        handleStartTag(localName, attributes)
    }

    /**
     * Whether an element is named as a site's own share buttons are, as
     * Firefox's reader view decides it. "Share on Facebook, Tweet, Pin it"
     * was the summary on some cards (Szept 1023). FreshRSS keeps the names under
     * another attribute (Szept 1058).
     */
    private fun holdsShareButtons(attributes: Attributes): Boolean =
        SHARE_NAMES.any { name -> attributes.getValue("", name)?.let(SHARE::containsMatchIn) == true }

    private fun handleStartTag(tag: String, attributes: Attributes) {
        when {
            tag.equals("br", ignoreCase = true) -> {
                // We don't need to handle this. TagSoup will ensure that there's a </br> for each <br>
                // so we can safely emit the linebreaks when we handle the close tag.
            }

            tag.lowercase() in BLOCKS -> ensureSpace(builder)
            tag.equals("strong", ignoreCase = true) -> strong(builder)
            tag.equals("b", ignoreCase = true) -> strong(builder)
            tag.equals("em", ignoreCase = true) -> emphasize(builder)
            tag.equals("cite", ignoreCase = true) -> emphasize(builder)
            tag.equals("dfn", ignoreCase = true) -> emphasize(builder)
            tag.equals("i", ignoreCase = true) -> emphasize(builder)
            tag.equals("q", ignoreCase = true) -> builder!!.append(if (quotes++ == 0) '“' else '‘')
            tag.equals("a", ignoreCase = true) -> startA(builder, attributes)
            tag.equals("ul", ignoreCase = true) -> startUl(builder)
            tag.equals("ol", ignoreCase = true) -> startOl(builder, attributes)
            tag.equals("li", ignoreCase = true) -> startLi(builder, attributes)
            ignoredTags.contains(tag.lowercase()) -> ignoreCount++
            tag.equals("img", ignoreCase = true) -> startImg(builder, attributes)
        }
    }

    private fun startImg(text: StringBuilder?, attributes: Attributes) {
        // Ensure whitespace
        ensureSpace(text)

        // A picture with no alt text has nothing to say: GSMArena's review
        // descriptions are only <img alt="">, and showed "[IMG]" on the card
        // (Szept 452). A real alt, as xkcd's, still stands in for the text; a
        // share button's doesn't.
        if (shares.any { it != null }) return
        attributes.getValue("", "alt")?.trim()?.takeIf { it.isNotEmpty() }?.let { lastImageAlt = it }
    }

    private fun startOl(text: StringBuilder?, attributes: Attributes) {
        // Start lists with linebreak
        val len = text!!.length
        if (len > 0 && text[len - 1] != '\n') {
            text.append("\n")
        }

        // Remember list type
        val reversed = attributes.getValue("", "reversed") != null
        listings.push(Listing(true, attributes.number("start") ?: if (reversed) null else 1, if (reversed) -1 else 1))
    }

    private fun startLi(builder: StringBuilder?, attributes: Attributes) {
        builder!!.append(repeated("  ", listings.size - 1))
        if (isOrderedList) {
            val listing = listings.peek()
            attributes.number("value")?.let { listing.number = it }
            val number = listing.number
            if (number == null) listing.uncounted[listing.items] = builder.length
            builder.append(number ?: "").append(". ")
            listing.number = number?.plus(listing.step)
            listing.items++
        } else {
            builder.append("* ")
        }
    }

    /** The number a list says it starts at, or goes on from, as the reader shows it. */
    private fun Attributes.number(name: String): Int? = getValue("", name)?.trim()?.toIntOrNull()

    private fun endLi(text: StringBuilder?) {
        // Add newline
        val len = text!!.length
        if (len > 0 && text[len - 1] != '\n') {
            text.append("\n")
        }
    }

    private fun startUl(text: StringBuilder?) {
        // Start lists with linebreak
        val len = text!!.length
        if (len > 0 && text[len - 1] != '\n') {
            text.append("\n")
        }

        // Remember list type
        listings.push(Listing(false))
    }

    private fun endOl(builder: StringBuilder?) {
        val listing = listings.pop()
        // One that counts down starts at how many there are, which is only known now.
        listing.uncounted.entries.reversed().forEach { (item, place) -> builder!!.insert(place, listing.items - item) }
    }

    private fun endUl(builder: StringBuilder?) {
        listings.pop()
    }

    private fun startA(builder: StringBuilder?, attributes: Attributes) {}

    private fun endA(builder: StringBuilder?) {}

    @Throws(SAXException::class)
    override fun endElement(uri: String, localName: String, qName: String) {
        handleEndTag(localName)
        val from = shares.pop() ?: return
        // More than a row of buttons has: the article itself, on a page that names it so.
        if (builder!!.length - from >= LONGEST_SHARE_BUTTONS) return
        if (builder!!.substring(from).isNotBlank()) droppedShares = true
        builder!!.setLength(from)
        listings.forEach { it.uncounted.values.removeAll { place -> place >= from } }
    }

    private fun handleEndTag(tag: String) {
        when {
            tag.equals("br", ignoreCase = true) -> ensureSpace(builder)
            tag.lowercase() in BLOCKS -> ensureSpace(builder)
            tag.equals("strong", ignoreCase = true) -> strong(builder)
            tag.equals("b", ignoreCase = true) -> strong(builder)
            tag.equals("em", ignoreCase = true) -> emphasize(builder)
            tag.equals("cite", ignoreCase = true) -> emphasize(builder)
            tag.equals("dfn", ignoreCase = true) -> emphasize(builder)
            tag.equals("i", ignoreCase = true) -> emphasize(builder)
            tag.equals("q", ignoreCase = true) -> builder!!.append(if (--quotes == 0) '”' else '’')
            tag.equals("a", ignoreCase = true) -> endA(builder)
            tag.equals("ul", ignoreCase = true) -> endUl(builder)
            tag.equals("ol", ignoreCase = true) -> endOl(builder)
            tag.equals("li", ignoreCase = true) -> endLi(builder)
            ignoredTags.contains(tag.lowercase()) -> ignoreCount--
        }
    }

    private fun emphasize(builder: StringBuilder?) {}

    private fun strong(builder: StringBuilder?) {}

    private fun ensureSpace(text: StringBuilder?) {
        val len = text!!.length
        if (len != 0) {
            val c = text[len - 1]
            // Non-breaking space (160) is not caught by trim or whitespace identification
            if (Character.isWhitespace(c) || c.code == 160) {
                return
            }
            text.append(" ")
        }
    }

    @Throws(SAXException::class)
    override fun characters(ch: CharArray, start: Int, length: Int) {
        if (ignoreCount > 0) {
            return
        }

        val sb = StringBuilder()

        /*
         * Ignore whitespace that immediately follows other whitespace;
         * newlines count as spaces.
         *
         * TODO handle non-breaking space (character 160)
         */

        for (i in 0 until length) {
            val c = ch[i + start]

            if (c == ' ' || c == '\n') {
                var len = sb.length

                val prev: Char = if (len == 0) {
                    len = builder!!.length

                    if (len == 0) {
                        '\n'
                    } else {
                        builder!![len - 1]
                    }
                } else {
                    sb[len - 1]
                }

                if (prev != ' ' && prev != '\n') {
                    sb.append(' ')
                }
            } else {
                sb.append(c)
            }
        }

        builder!!.append(sb)
    }

    @Throws(SAXException::class)
    override fun ignorableWhitespace(ch: CharArray, start: Int, length: Int) {
    }

    @Throws(SAXException::class)
    override fun processingInstruction(target: String, data: String) {
    }

    @Throws(SAXException::class)
    override fun skippedEntity(name: String) {
    }

    private class Bold

    private class Italic

    private class Underline

    private class Big

    private class Small

    private class Monospace

    private class Blockquote

    private class Super

    private class Sub

    /** [number] is the next item's, null while it isn't known; [uncounted] is where in the text such items stand. */
    class Listing(var ordered: Boolean, var number: Int? = 1, val step: Int = 1) {
        var items = 0
        val uncounted = sortedMapOf<Int, Int>()
    }

    private open class Bullet

    private class CountBullet : Bullet()

    private class Pre

    private class Code

    private class Font(var mColor: String, var mFace: String?)

    private class Href(var mHref: String?)

    private class Header(var mLevel: Int)
}

fun repeated(string: String, count: Int): String {
    val sb = StringBuilder()

    for (i in 0 until count) {
        sb.append(string)
    }

    return sb.toString()
}