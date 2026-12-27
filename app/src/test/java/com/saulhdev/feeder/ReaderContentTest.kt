package com.saulhdev.feeder

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import com.saulhdev.feeder.manager.models.FeedParser
import com.saulhdev.feeder.ui.components.AnnotatedParagraphStringBuilder
import com.saulhdev.feeder.ui.components.TableCell
import com.saulhdev.feeder.ui.components.columnWidths
import com.saulhdev.feeder.ui.components.withSpannedRows
import com.saulhdev.feeder.ui.components.withoutBlankColumns
import com.saulhdev.feeder.utils.ReaderBody
import com.saulhdev.feeder.utils.dropCopiesOf
import com.saulhdev.feeder.utils.getVideo
import com.saulhdev.feeder.utils.readerBody
import com.saulhdev.feeder.utils.readerBodyText
import com.saulhdev.feeder.utils.storedArticle
import com.saulhdev.feeder.utils.writeBlob
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.jsoup.Jsoup
import org.junit.Test
import java.io.File
import java.net.URL
import kotlin.math.roundToInt

/**
 * Szept 1006: what the reader left out of an article, ran together or put in
 * the wrong place. Each case is from a real article, made short.
 */
class ReaderContentTest : WithPages() {
    private val page = "https://example.org/story"
    private val opened = mutableListOf<String>()
    private var body by mutableStateOf<ReaderBody?>(null)
    private var redraws by mutableIntStateOf(0)
    private val list = LazyListState()

    /** An opening picture of its own, so that none of the article's goes above the headline. */
    private val lead = "<img src=\"https://example.org/lead.jpg\" width=\"900\" height=\"500\">"

    /**
     * What the reader shows for [html], from top to bottom, a part to a line:
     * words as they are with their links in brackets, a picture as "picture"
     * and its description, a video as "video".
     */
    private fun shown(html: String): List<String> {
        val next = (lead + html).byteInputStream().use { readerBody(it, page) }
        if (body == null) {
            body = next
            show {
                LazyColumn(state = list) {
                    redraws
                    readerBodyText(body!!, page, R.drawable.placeholder_image_article_day) { opened += it }
                }
            }
        } else {
            body = next
        }
        compose.waitForIdle()
        return compose.onAllNodes(
            SemanticsMatcher("a part of the article") {
                SemanticsProperties.Text in it.config || SemanticsProperties.ContentDescription in it.config
            },
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
            .sortedWith(compareBy({ it.positionInRoot.y }, { it.positionInRoot.x }))
            .map(::describe)
            .filter { it != s(R.string.touch_to_play_video) }
    }

    private fun describe(node: SemanticsNode): String {
        val text = node.config.getOrNull(SemanticsProperties.Text)?.single()
            ?: return node.config[SemanticsProperties.ContentDescription].single()
                .let { if (it == s(R.string.touch_to_play_video)) "video" else "picture $it" }
        val marked = StringBuilder(text.text)
        text.getLinkAnnotations(0, text.length).filter { it.item is LinkAnnotation.Clickable }
            .flatMap { listOf(it.start to "[", it.end to "]") }
            .plus(breaks(text).map { it to "\n" })
            .sortedByDescending { it.first }
            .forEach { (at, mark) -> marked.insert(at, mark) }
        // The list's own no-break space, and the blank lines a block ends with.
        return marked.toString().replace('\u00A0', ' ').replace(Regex(" +\n"), "\n").trim()
    }

    /** A heading is a paragraph of its own, for its line height: drawn on lines of its own with no break in the text. */
    private fun breaks(text: AnnotatedString): List<Int> =
        text.paragraphStyles.flatMap { listOf(it.start, it.end) }.distinct().filter { it in 1 until text.length }

    private fun words(html: String) = shown(html).single()

    /** The one text on the screen as it is, white space and all. */
    private fun drawn(): String =
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .fetchSemanticsNodes().single().config[SemanticsProperties.Text].single()
            .let { text -> breaks(text).sortedDescending().fold(text.text) { all, at -> all.substring(0, at) + "\n" + all.substring(at) } }

    /** Taps the [which]th video. */
    private fun play(which: Int = 0) {
        val video = SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf(s(R.string.touch_to_play_video)))
        val node = compose.onAllNodes(video).fetchSemanticsNodes().sortedBy { it.positionInRoot.y }[which]
        compose.runOnUiThread { node.config[SemanticsActions.OnClick].action!!.invoke() }
        compose.waitForIdle()
    }

    // --- lists --------------------------------------------------------------------

    @Test
    fun `a list inside a list is drawn, in an item or beside one`() {
        assertEquals(
            "• One\n\n$within• Inner one\n\n• Two\n\n$within• Inner two",
            words("<ul><li>One</li>\n<ul><li>Inner one</li></ul>\n<li>Two<ul><li>Inner two</li></ul></li></ul>"),
        )
        assertEquals("• On its own", words("<div><li>On its own</li></div>"))
    }

    /** So that it's seen which item it belongs to (Szept 1023). */
    private val within = " ".repeat(6)

    @Test
    fun `each list within a list starts further in, up to a point`() {
        fun nested(depth: Int): String = "<ul><li>$depth${if (depth < 7) nested(depth + 1) else ""}</li></ul>"
        assertEquals(
            (1..7).joinToString("\n\n") { within.repeat(minOf(it - 1, 4)) + "• $it" },
            words(nested(1)),
        )
        assertEquals("a quotation within a list is no list", "• One\n\nTwo", words("<ul><li>One<blockquote>Two</blockquote></li></ul>"))
    }

    @Test
    fun `a list is numbered as the page numbers it`() {
        assertEquals("5. Fifth\n\n6. Sixth\n\n9. Ninth\n\n10. Tenth", words("<ol start=5><li>Fifth</li><li>Sixth</li><li value=9>Ninth</li><li>Tenth</li></ol>"))
        assertEquals("3. c\n\n2. b\n\n1. a", words("<ol reversed><li>c</li><li>b</li><li>a</li></ol>"))
        assertEquals("1. a\n\n${within}1. in\n\n2. b", words("<ol start=x><li>a<ol><li>in</li></ol></li><li>b</li></ol>"))
    }

    @Test
    fun `a bullet stands beside its item's first words`() {
        assertEquals("• First.\n\nMore of it.\n\n• Second.", words("<ul>\n<li>\n<p>First.</p>\n<p>More of it.</p></li><li><div><p>Second.</p></div></li></ul>"))
        assertEquals("not part of the link", "• [Link] and words", words("<ul><li><a href=\"/x\">Link</a> and words</li></ul>"))
        assertEquals("an item without words has none", "• One\n\n• Two", words("<ul><li>One</li><li></li><li> <span></span></li><li>Two</li></ul>Loose").removeSuffix("\n\nLoose"))
        assertEquals(listOf("picture of it", "• Its words"), shown("<ul><li><img alt=\"of it\" src=\"/a.jpg\">Its words</li></ul>"))
        assertEquals(listOf("1.", "code"), shown("<ol><li><pre>code</pre></li></ol>"))
    }

    // --- blocks and the words around them -------------------------------------------

    @Test
    fun `words after a heading, a paragraph or a list start on their own line`() {
        assertEquals("Heading\n\nLoose words", words("<h2>Heading</h2>Loose words"))
        assertEquals("Paragraph\n\nLoose [link]", words("<p>Paragraph</p>\nLoose <a href=\"/x\">link</a>"))
        assertEquals("• Item\n\nLoose", words("<ul><li>Item</li></ul><b>Loose</b>"))
        assertEquals("One\n\nTwo\n\nThree", words("<section>One</section><figure>Two</figure><address>Three</address>"))
    }

    @Test
    fun `a dividing line stands between the words before and after it`() {
        val drawn = shown("<p>First.</p>Before the line.<hr>After the line.<p>Last.</p>")
        assertEquals(listOf("First.\n\nBefore the line.", "After the line.\n\nLast."), drawn)
        val items = compose.runOnIdle { list.layoutInfo.visibleItemsInfo.map { it.size } }
        assertEquals("words, line, words", 3, items.size)
        assertTrue("the line is the one between: $items", items[1] in 1 until items[0])
    }

    @Test
    fun `a quotation has one pair of marks`() {
        assertEquals("She said “hello there” and left.", words("<p>She said <q>hello there</q> and left.</p>"))
        assertEquals("“They called it ‘done’ too”", words("<q>They called it <q>done</q> too</q>"))
    }

    @Test
    fun `a term and its meaning are not one word`() {
        assertEquals(
            "Term\nIts meaning\n\nSecond\nAnother, [linked]\n\nAfter",
            words("<dl><dt>Term</dt><dd>Its meaning</dd> <dt>Second</dt> <dd>Another, <a href=\"/x\">linked</a></dd></dl>After"),
        )
    }

    @Test
    fun `headings keep their links, line breaks and pictures`() {
        assertEquals("A [link]\nand a second line", words("<h2>A <a href=\"https://example.org/x\">link</a><br>and a second line</h2>"))
        assertEquals(listOf("picture in the heading", "Title"), shown("<h3><img alt=\"in the heading\" src=\"/h.jpg\" width=400 height=300>Title</h3>"))
        assertEquals(listOf("picture it", "Photo: [Someone]"), shown("<figure><img alt=it src=\"/p.jpg\"><figcaption>Photo: <a href=\"/p\">Someone</a></figcaption></figure>"))
    }

    @Test
    fun `a heading's link to its own place is no link`() {
        assertEquals("Section", words("<h2>Section<a href=\"#section\">#</a></h2>"))
        assertEquals("Section", words("<h2><a href=\"$page#section\" class=anchor>¶</a> Section</h2>"))
        assertEquals("the words stay", "Section", words("<h2><a href=\"#section\">Section</a></h2>"))
        assertEquals("a note in the text is one", "Text[1]", words("<p>Text<a href=\"#note\">1</a></p>"))
        assertEquals("nor is a name or a script", "Name Button", words("<h2><a name=x>Name</a> <a href=\"javascript:go()\">Button</a></h2>"))
    }

    @Test
    fun `an icon's own name is not a word of the article`() {
        assertEquals("Share this", words("<p>Share <svg><title>Facebook</title><path d=\"M0 0\"/></svg>this</p>"))
    }

    @Test
    fun `an emoji sent as a picture is a character again`() {
        val star = "<img src=\"https://s.w.org/images/core/emoji/17.0.2/72x72/2b50.png\" alt=\"⭐\" class=\"wp-smiley\" style=\"height: 1em;\">"
        assertEquals("Whisper ⭐ goes on.", words("<p>Whisper $star goes on.</p>"))
        assertEquals(listOf("One :) two", "picture real"), shown("<p>One <img alt=\":)\" src=\"/wp-includes/images/smilies/simple-smile.png\"> two</p><img alt=real src=\"/a.jpg\">"))
    }

    @Test
    fun `words stay apart where a picture shown before is taken out between them`() {
        assertEquals(
            listOf("picture it", "Bicycle with a [picture]"),
            shown("<p><img alt=it src=\"/a.jpg\"></p><p>Bicycle<img src=\"/a.jpg?w=90\">with a <a href=\"/x\">picture</a><a href=\"/y\"><img src=\"/a.jpg?w=50\"></a></p>"),
        )
        val card = "<p>Bicycle<img src=\"https://example.org/card.jpg?w=9\">shop</p>".byteInputStream().use {
            readerBody(it, page, leadImageUrl = "https://example.org/card.jpg")
        }
        assertEquals("Bicycle shop", card.body.text())
        // A blank in a span of its own, as editors write them.
        assertEquals("easier to read", words("<p>easier<span>&nbsp;</span>to<span> </span><b>read</b></p>").replace('\u00A0', ' '))
        // One picture holding two copies of it, as justcreative.com has.
        val twice = Jsoup.parseBodyFragment("<p>Bicycle<picture><img src=\"/a.jpg?w=1\"><img src=\"/a.jpg?w=2\"></picture>shop</p>", page).body()
        dropCopiesOf(twice, "https://example.org/a.jpg")
        assertEquals("Bicycle shop", twice.text())
    }

    @Test
    fun `no blank is left at the end of a line`() {
        val html = "<div>\n <h2>Title</h2>\n <p>One</p>\n <ul>\n <li>Two</li>\n <li>Three</li>\n </ul>\n <p><strong><a href=\"/x\">Link</a></strong></p>\n</div>"
        shown(html)
        assertEquals("Title\n\nOne\n\n•\u00A0Two\n\n•\u00A0Three\n\nLink", drawn())
    }

    @Test
    fun `line breaks leave one empty line at most`() {
        assertEquals("One\n\nTwo\nThree", words("<p>One<br><br> <br>\u00A0<br>Two<br>Three</p>"))
        val icon = "<li><a href=\"/share\"><br />\n\t<svg><path d=\"M0 0\"/></svg><br />\n</a>\n</li>"
        assertEquals("Share\n\nDetails", words("<h2>Share</h2><ul>\n$icon\n$icon\n$icon</ul><h2>Details</h2>"))
        shown("<p><img src=\"/a.jpg\"><br>Under it</p>")
        assertEquals("Under it", drawn())
    }

    @Test
    fun `a listing keeps its own lines and indents`() {
        shown("<pre>one<br><br><br>two</pre>")
        assertEquals("one\n\n\ntwo", drawn())
        shown("<pre>\n<div><span>def</span> f():</div>\n<div><span>    </span><span>return</span> 1</div>\n</pre>")
        assertEquals("def f():\n\n    return 1", drawn().trimEnd())
        shown("<pre><code>if (a) {\n\n<span>    </span><span>b()</span>\n}</code></pre>")
        assertEquals("if (a) {\n\n    b()\n}", drawn())
        shown("<pre><code><span>return</span><span class=\"w\"> </span><span>1</span></code></pre>")
        assertEquals("return 1", drawn())
    }

    @Test
    fun `drawing a text again adds nothing to it`() {
        val text = AnnotatedParagraphStringBuilder().apply {
            val at = pushComposableStyle { SpanStyle(color = Color.Red) }
            append("Red")
            popComposableStyle(at)
            pushComposableStyle { SpanStyle(color = Color.Blue) }
            append("Blue")
        }
        val styles = mutableListOf<Int>()
        show {
            redraws
            styles += text.toComposableAnnotatedString().spanStyles.size
        }
        repeat(3) {
            compose.runOnIdle { redraws++ }
            compose.waitForIdle()
        }
        assertEquals(listOf(2, 2, 2, 2), styles)
    }

    // --- tables -----------------------------------------------------------------------

    @Test
    fun `a table's cells show their pictures, among their words`() {
        val drawn = shown("<p>Before.</p><table><tr><td>Name<img alt=it src=\"/a.jpg\">Details</td><td>Two</td></tr></table><p>After.</p>")
        assertEquals(setOf("Before.", "Name", "Two", "picture it", "Details", "After."), drawn.toSet())
        assertEquals("each once", 6, drawn.size)
        assertEquals("in its cell", listOf("Name", "picture it", "Details", "After."), drawn.filter { it != "Two" && it != "Before." })
    }

    @Test
    fun `the article stays as long as it was when it's drawn again`() {
        shown("<table><tr><td><img alt=it src=\"/a.jpg\"></td><td>Two</td></tr></table>" + (1..30).joinToString("") { "<pre>Paragraph $it</pre>" })
        val lengths = List(4) {
            compose.runOnIdle { redraws++ }
            compose.waitForIdle()
            compose.runOnIdle { list.layoutInfo.totalItemsCount }
        }
        assertEquals(1, lengths.distinct().size)
    }

    @Test
    fun `a page laid out with a table is drawn as an article`() {
        val drawn = shown("<table><tr><td><h2>Title</h2><p>Words.</p><img alt=it src=\"/a.jpg\"></td></tr><tr><td>Second row.</td></tr></table>")
        assertEquals(listOf("Title\n\nWords.", "picture it", "Second row."), drawn)
        val columns = compose.runOnIdle { list.layoutInfo.totalItemsCount }
        assertEquals("each a part of the article itself", 3, columns)
    }

    @Test
    fun `a cell that reaches down keeps the next row under its own headings`() {
        fun cell(rowspan: Int = 1, colspan: Int = 1) = TableCell(content = listOf({}), colspan = colspan, rowspan = rowspan)
        fun shape(vararg rows: List<TableCell>) = withSpannedRows(rows.toList()).map { row -> row.joinToString("") { (if (it.fromAbove) "-" else "x").repeat(it.colspan) } }

        assertEquals(listOf("xx", "xx"), shape(listOf(cell(), cell()), listOf(cell(), cell())))
        assertEquals(listOf("xxx", "-xx", "xxx"), shape(listOf(cell(rowspan = 2), cell(), cell()), listOf(cell(), cell()), listOf(cell(), cell(), cell())))
        assertEquals("in the middle, two wide", listOf("xxxx", "x--x", "x--x"), shape(listOf(cell(), cell(3, 2), cell()), listOf(cell(), cell()), listOf(cell(), cell())))
        assertEquals("at the end", listOf("xx", "x-"), shape(listOf(cell(), cell(rowspan = 9)), listOf(cell())))
        assertEquals("two from different rows", listOf("xxx", "-xx", "--x"), shape(listOf(cell(3), cell(), cell()), listOf(cell(2), cell()), listOf(cell())))
        assertEquals("a row of nothing goes", listOf("xx"), shape(listOf(cell(), cell()), listOf(TableCell(), TableCell()), emptyList()))
    }

    @Test
    fun `columns that hold nothing go, and a short row stays in line with the others`() {
        fun cell(colspan: Int = 1) = TableCell(content = listOf({}), colspan = colspan)
        fun blank(colspan: Int = 1) = TableCell(colspan = colspan)
        fun shape(vararg rows: List<TableCell>) = withoutBlankColumns(rows.toList())
            .map { row -> row.joinToString("") { (if (it.content.isEmpty()) "-" else "x").repeat(it.colspan) + "|" } }

        assertEquals("nothing to do", listOf("x|-|", "-|x|"), shape(listOf(cell(), blank()), listOf(blank(), cell())))
        assertEquals("between two others", listOf("x|x|", "x|x|"), shape(listOf(cell(), blank(), cell()), listOf(cell(), blank(), cell())))
        assertEquals("under a heading over three", listOf("xx|", "x|x|"), shape(listOf(cell(3)), listOf(cell(), blank(), cell())))
        assertEquals("with a heading of its own it stays", listOf("x|x|", "x|-|"), shape(listOf(cell(), cell()), listOf(cell(), blank())))
        assertEquals("two headings over one and nothing", listOf("x|x|", "x|-|"), shape(listOf(cell(2), cell()), listOf(blank(), cell(), blank())))
        assertEquals("a row too short", listOf("x|x|x|", "x|--|"), shape(listOf(cell(), cell(), cell()), listOf(cell())))
        assertEquals("a heading wider than the table", listOf("xx|", "x|x|"), shape(listOf(cell(1000)), listOf(cell(), cell())))
        assertEquals(emptyList<String>(), shape())
    }

    @Test
    fun `a column is as wide as its words need, and the table wider than the page only for that`() {
        fun row(vararg texts: String) = texts.map { TableCell(content = listOf({}), text = it) }
        // Ten to a character, and 8 on either side of a cell.
        fun widths(room: Int, vararg rows: List<TableCell>) = columnWidths(rows.toList(), room.toFloat()) { it.length * 10f / 1.1f }.map { it.roundToInt() }

        assertEquals("room for all: equally wide", listOf(100, 100, 100), widths(300, row("a", "bb cc dd ee", "c"), row("d", "e", "f")))
        assertEquals("a long word gets what it needs", listOf(34, 126), widths(160, row("a b", "engineering")))
        assertEquals("the rest goes to who has more to say", listOf(26, 126, 148), widths(300, row("a", "engineering", "of all the sorts there are and more")))
        assertEquals("more than the page has", listOf(126, 126, 126, 26), widths(300, row("engineering", "engineering", "engineering", "a")))
        assertEquals("sentences are not squeezed to a word", listOf(198, 126, 126, 126), widths(300, row("Words enough for a line or two", "engineering", "engineering", "engineering")))
        assertEquals("an address does not go on for ever", listOf(198, 26), widths(200, row("https://example.org/" + "a".repeat(200), "a")))
        assertEquals("nor past the page", listOf(100, 26), widths(100, row("https://example.org/" + "a".repeat(200), "a")))
        assertEquals("larger letters need more", listOf(236, 236, 36), columnWidths(listOf(row("engineering", "engineering", "a")), 300f) { it.length * 20f / 1.1f }.map { it.roundToInt() })
        assertEquals("Japanese is broken anywhere", listOf(100, 100), widths(200, row("\u6f22\u5b57\u6f22\u5b57\u6f22\u5b57\u6f22\u5b57\u6f22\u5b57\u6f22\u5b57", "a")))
        assertEquals("a picture needs room as well", listOf(96, 104), columnWidths(listOf(listOf(TableCell(picture = 80f), TableCell(text = "engineer"))), 200f) { it.length * 10f }.map { it.roundToInt() })
        assertEquals("not laid out yet", listOf(1, 1), widths(0, row("a", "b")))
        assertEquals(emptyList<Int>(), widths(300))
    }

    @Test
    fun `a table laid out around the article is not drawn as one`() {
        val gap = "<td width=20>&nbsp;</td>"
        assertEquals(
            listOf("Letter\n\nTitle\n\nWords.", "picture it", "Second row."),
            shown(
                "<table><tr><td colspan=3>Letter</td></tr><tr>$gap<td><h2>Title</h2><p>Words.</p><img alt=it src=\"/a.jpg\"></td>$gap</tr>" +
                    "<tr>$gap<td>Second row.</td>$gap</tr></table>"
            ),
        )
    }

    // --- videos -------------------------------------------------------------------------

    @Test
    fun `a video plays the file its source names`() {
        assertEquals(listOf("Before.", "video", "After."), shown("<p>Before.</p><video poster=\"/poster.jpg\"><source src=\"/clip.webm\" type=\"video/webm\"><source src=\"/clip.mp4\" type=\"video/mp4\"></video><p>After.</p>"))
        play()
        shown("<video src=\"/own.mp4\"></video>")
        play()
        shown("<p>One.</p><video data-src=\"https://stream.example.org/lazy.m3u8\" src=\"\"></video>")
        play()
        assertEquals(listOf("https://example.org/clip.mp4", "https://example.org/own.mp4", "https://stream.example.org/lazy.m3u8"), opened)
    }

    @Test
    fun `a video that names no file opens its page`() {
        shown("<p>One.</p><video poster=\"/poster.jpg\"></video><video src=\"blob:https://example.org/1\"></video>")
        play()
        play(1)
        assertEquals(listOf(page, page), opened)
    }

    @Test
    fun `privacy-mode YouTube, Vimeo and other players are shown`() {
        val frames = listOf(
            "src=\"https://www.youtube-nocookie.com/embed/abc123def45?rel=0\"",
            "data-src=\"https://www.youtube.com/embed/xyz-_123456\"",
            "src=\"https://player.vimeo.com/video/123456\"",
            "src=\"https://ads.example.org/frame\"",
        )
        assertEquals(listOf("Before.", "video", "video", "video", "After."), shown("<p>Before.</p>" + frames.joinToString("") { "<iframe $it></iframe>" } + "<p>After.</p>"))
        repeat(3) { play(it) }
        assertEquals(
            listOf("https://www.youtube.com/watch?v=abc123def45", "https://www.youtube.com/watch?v=xyz-_123456", "https://player.vimeo.com/video/123456"),
            opened,
        )
    }

    @Test
    fun `only YouTube is asked for a video's picture, and only for a video`() {
        assertEquals("https://img.youtube.com/vi/abc123def45/hqdefault.jpg", getVideo("https://www.youtube.com/embed/abc123def45")!!.imageUrl)
        for (player in listOf(
            "https://player.vimeo.com/video/123456",
            "https://cdn.jwplayer.com/players/AbCd1234-XyZ.html",
            "https://content.jwplatform.com/players/AbCd1234-XyZ.html",
            "https://www.dailymotion.com/embed/video/x8abc",
            "https://www.youtube.com/embed/videoseries?list=PL123",
            "https://www.youtube.com/embed/live_stream?channel=UC123",
            "https://www.youtube.com/embed/?listType=playlist&list=UU123",
        )) {
            assertEquals(player, player, getVideo(player)!!.link)
            assertNull(player, getVideo(player)!!.imageUrl)
        }
        for (other in listOf(null, "", "https://example.org/embed/abc", "https://www.google.com/maps/embed?pb=1", "https://example.org/?u=https://player.vimeo.com/video/1")) {
            assertNull(other, getVideo(other))
        }
    }

    // --- pictures from the sync server ---------------------------------------------------

    @Test
    fun `a photo credit from the sync server is text, with its link a link`() {
        fun picture(credit: String, description: String) = "<p>Words.</p><figure class=\"enclosure\"><p class=\"enclosure-content\"><img src=\"/b.jpg\" alt=\"\"></p>" +
            "<p class=\"enclosure-credits\">© $credit</p><figcaption class=\"enclosure-description\">$description</figcaption></figure>"
        assertEquals(
            listOf("Words.", "© Photo by [New Africa]/Adobe Stock.\n\nWoman looking off to the side."),
            shown(picture("Photo by &lt;a href=&quot;https://stock.example.org/293582?a=1&amp;b=2&quot;&gt;New Africa&lt;/a&gt;/Adobe Stock.", "Woman looking off to the side."))
                .filterNot { it.startsWith("picture") },
        )
        assertEquals("https://stock.example.org/293582?a=1&b=2", body!!.body.selectFirst(".enclosure-credits a")!!.attr("href"))
        // One without code in it is left as it is.
        assertEquals("© A <3 B C", readerBody((lead + picture("A &lt;3 B<br>C", "")).byteInputStream(), page).body.selectFirst(".enclosure-credits")!!.text())
    }

    // --- the test phone's own feed --------------------------------------------------------

    /** What docs/ADB_PLAN_<hash>.md tells the test phone to look for. */
    @Test
    fun `the articles made for the test phone show as they should`() {
        val file = File("../docs/adb/reader-test.xml")
        val articles = runBlocking {
            FeedParser().parseFeedResponse(URL("https://example.org/feed"), file.readBytes().toResponseBody("text/plain; charset=utf-8".toMediaType()), findIcon = false)
        }.items.orEmpty()
        assertEquals((1..10).toList(), articles.map { it.title!!.removePrefix("Reader test ").substringBefore(':').toInt() })
        fun shows(which: Int, card: String, vararg reader: String) {
            assertEquals("the card of $which", card, articles[which - 1].content_text)
            assertEquals("the reader on $which", reader.toList(), shown(articles[which - 1].content_html.orEmpty()))
        }
        shows(
            1, "Before the lists. \n* Fruit\n  * Apple\n  * Pear\n    * Conference\n* Bread\n5. Five\n6. Six\n9. Nine\nTerm What it means. After the lists.",
            "Before the lists.\n\n• Fruit\n\n$within• Apple\n\n$within• Pear\n\n$within$within• Conference\n\n• Bread\n\n5. Five\n\n6. Six\n\n9. Nine\n\nTerm\nWhat it means.\n\nAfter the lists.",
        )
        shows(
            2, "Before the table. Heading Picture Cell one Across both After the table.",
            "Before the table.", "Heading", "Picture", "Cell one", "picture The icon in a cell", "Across both", "After the table.",
        )
        shows(
            3, "A heading on two lines Words after the heading, enough of them to be the first paragraph. Words after the line, enough of them for a second one. They said “just this” and left. A quotation in a block. A caption with a link and a second line",
            "A heading\non two lines\n\nWords after the heading, enough of them to be the first paragraph.", "Words after the line, enough of them for a second one. They said “just this” and left.\n\nA quotation in a block.",
            "picture The dark icon", "A caption with a [link]\nand a second line",
        )
        shows(4, "Before the videos. Between the videos. After the videos.", "Before the videos.", "video", "Between the videos.", "video", "After the videos.")
        val plain = listOf(
            "The page of this article is a PDF.", "This article has no page of its own.",
            "The first of two with one link.", "The second of two with one link.", "Only these words belong on the card.",
        )
        plain.forEachIndexed { at, text -> shows(at + 5, text, text) }
        val specifications = arrayOf(
            "Phone", "Processor", "Memory", "Storage", "Battery", "Camera",
            "Alpha", "Eight cores, up to 3.4 GHz", "12 GB", "256 GB", "5,000 mAh", "50 megapixels, two lenses",
        )
        shows(
            10, "Before the wide table. ${specifications.joinToString(" ")} \n3. Three\n2. Two\n1. One\nAfter the list.",
            "[Share this]\n\nBefore the wide table.", *specifications, "3. Three\n\n2. Two\n\n1. One\n\nAfter the list.",
        )
        assertNull("no link", articles[5].url)
        assertEquals("one link", articles[6].url, articles[7].url)
        assertTrue("a picture", articles[8].image.toString().endsWith("board.png"))
        // With the picture their cards show, as on the phone.
        fun left(which: Int) = articles[which - 1].let { readerBody(it.content_html!!.byteInputStream(), page, leadImageUrl = it.image.toString()).body }
        assertTrue("the table's own picture is the card's", articles[1].image.toString().endsWith("01_app_icon_default.png"))
        assertEquals("and stays in its cell", 1, left(2).select("td img").size)
        assertTrue("another one on the card", articles[2].image.toString().endsWith("board.png"))
        assertEquals("and the figure stays, caption and all", 1 to 1, left(3).let { it.select("figure img").size to it.select("figcaption").size })
    }

    // --- accents ------------------------------------------------------------------------

    @Test
    fun `accents are right when the text names an older character set`() {
        val html = "<html><head><meta http-equiv=\"Content-Type\" content=\"text/html; charset=iso-8859-1\"></head><body><p>Café “quote”</p></body></html>"
        writeBlob("a", context.filesDir, html)
        val body = storedArticle("a", context.filesDir, full = false) { readerBody(it, page) }
        assertEquals("Café “quote”", body!!.body.text())
    }
}
