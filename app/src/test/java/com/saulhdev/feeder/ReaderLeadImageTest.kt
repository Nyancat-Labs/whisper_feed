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
package com.saulhdev.feeder

import com.saulhdev.feeder.utils.liftLeadImage
import com.saulhdev.feeder.utils.readerBody
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The reader carries the cards' style: the article's picture first and edge
 * to edge, then the headline, then the card's own byline. So the opening
 * picture comes out of the body to go on top, and is never drawn twice.
 */
class ReaderLeadImageTest {

    private val base = "https://example.org/story"
    private fun body(html: String) = Jsoup.parse(html, base).body()
    private fun read(html: String, card: String? = null) =
        readerBody(html.byteInputStream(), base, articleTitle = "A headline", leadImageUrl = card)

    @Test
    fun `the opening picture goes on top, with its figure and caption`() {
        val b = body("""<figure><img src="https://cdn.example.org/lead.jpg"><figcaption>Photo: someone</figcaption></figure><p>Text.</p>""")
        assertEquals("https://cdn.example.org/lead.jpg", liftLeadImage(b))
        assertTrue(b.select("img, figure, figcaption").isEmpty())
        assertEquals("Text.", b.text())
    }

    @Test
    fun `a picture after the opening paragraphs stays in the article`() {
        val long = "This paragraph is long enough to count as the article's text and not a dek."
        val b = body("<p>$long</p><p>$long</p><img src=\"https://cdn.example.org/later.jpg\">")
        assertNull(liftLeadImage(b))
        assertEquals(1, b.select("img").size)
    }

    @Test
    fun `an address the app would not load is left where it is`() {
        val b = body("""<img src="data:image/png;base64,AAAA"><p>Text.</p>""")
        assertNull(liftLeadImage(b))
        assertEquals(1, b.select("img").size)
    }

    @Test
    fun `with no picture of its own, the card's goes on top`() {
        val article = read("<p>Only text.</p>", card = "https://cdn.example.org/card.jpg")
        assertEquals("https://cdn.example.org/card.jpg", article.leadImage)
    }

    @Test
    fun `the card's picture at another size is one picture, drawn once`() {
        val article = read(
            """<img src="https://cdn.example.org/lead.jpg?w=1200"><p>Text.</p><p><img src="https://cdn.example.org/lead.jpg?w=400"></p>""",
            card = "https://cdn.example.org/lead.jpg?w=560",
        )
        assertTrue(article.leadImage!!.startsWith("https://cdn.example.org/lead.jpg"))
        assertTrue("not again in the article", article.body.select("img").isEmpty())
        assertEquals("Text.", article.body.text())
    }

    @Test
    fun `the card's picture goes on top, not the page's opening one`() {
        // Investing.com opens its Reuters stories with the Reuters logo.
        val article = read(
            """<p><img src="https://i-invdn-com.investing.com/news/LYNXMPEB0H0A8_L.jpg?reuters"></p><p>By</p><p>Oct 4 (Reuters) - Spanish police on Sunday cleared a migrant camp.</p>""",
            card = "https://cdn.example.org/ceuta-camp.jpg",
        )
        assertEquals("https://cdn.example.org/ceuta-camp.jpg", article.leadImage)
        assertTrue("the logo is not left in the text either", article.body.select("img").isEmpty())
    }

    @Test
    fun `another picture after a paragraph or a heading stays, the same one and a portrait go`() {
        val card = "https://cdn.example.org/cape-town-view.jpg"
        val dek = "<p>Where to eat in the city, from a noodle bar to a bakery by the sea.</p>"
        fun pictures(html: String) = read(html + "<p>The first place is in the old town, and the second one isn't.</p>", card = card).body.select("img").size
        assertEquals(1, pictures("$dek<h2>Bodega Ramen</h2><figure><img src=\"https://cdn.example.org/bodega-ramen.jpg\"><figcaption>Ramen.</figcaption></figure>"))
        assertEquals(1, pictures("$dek<img src=\"https://cdn.example.org/bodega-ramen.jpg\">"))
        assertEquals(0, pictures("$dek<img src=\"https://cdn.example.org/l-cape-town-view-800x600.jpg\">"))
        assertEquals(0, pictures("$dek<a href=\"https://example.org/author/jo/\"><img src=\"https://cdn.example.org/jo.jpg\"></a>"))
    }

    @Test
    fun `one photograph under two names`() {
        fun same(a: String, b: String) = com.saulhdev.feeder.utils.samePhoto("https://example.org/x/$a", "https://example.org/y/$b")
        assertTrue(same("l-intro-1789.jpg", "intro-1789.webp") && same("IMG_0094.png", "IMG_0094-1024x576.png"))
        assertTrue(same("eth-disproved-cr.Nash-Default.webp", "eth-disproved-cr.Nash-Lede-scaled.webp"))
        assertFalse(same("Design_Angies_Web_-2-1500x1000.jpg", "Design_Angies_Web_-5-800x1000.jpg") || same("DSC2371.jpg", "DSC1814.jpg") || same("5000.jpg", "6000.jpg"))
    }

    @Test
    fun `a different picture further down the article stays`() {
        val long = "This paragraph is long enough to count as the article's text and not a dek."
        val article = read(
            "<p>$long</p><p>$long</p><img src=\"https://cdn.example.org/map.png\">",
            card = "https://cdn.example.org/card.jpg",
        )
        assertEquals("https://cdn.example.org/card.jpg", article.leadImage)
        assertEquals(1, article.body.select("img").size)
    }

    private val card = "https://cdn.example.org/card.jpg"
    private val copy = """<img src="$card?w=1200">"""

    @Test
    fun `the card's picture stays in a table, beside its words`() {
        val table = "<table><tr><th>Model</th><th>Picture</th></tr><tr><td>One</td><td>$copy</td></tr></table>"
        val article = read("<p>Short.</p>$table<p>After.</p>", card = card)
        assertEquals(card, article.leadImage)
        assertEquals("the cell isn't left empty", 1, article.body.select("td img").size)
        val alone = read("<p>Short.</p>$table<p>After.</p>")
        assertNull("nor is it the article's own picture", alone.leadImage)
        assertEquals(1, alone.body.select("td img").size)
        // One cell to a row is a frame around the article.
        val framed = read("<table><tr><td>$copy</td></tr><tr><td><p>Text.</p></td></tr></table>", card = card)
        assertTrue(framed.body.select("img").isEmpty())
    }

    @Test
    fun `the same tick in every row of a table stays, a photograph shown twice does not`() {
        val tick = """<img src="https://cdn.example.org/tick.png">"""
        val rows = listOf("Water", "Dust", "Heat").joinToString("") { "<tr><td>$it</td><td>$tick</td></tr>" }
        val photo = """<p><img src="https://cdn.example.org/photo.jpg"></p>"""
        val long = "<p>${"This paragraph is the article's own text. ".repeat(3)}</p>"
        for (picture in listOf(card, null)) {
            val article = read("$long$long<table>$rows</table>$photo$long$photo", card = picture)
            assertEquals(3, article.body.select("td img").size)
            assertEquals(1, article.body.select("p img").size)
        }
    }

    @Test
    fun `the card's picture stays far down the text with its caption, and goes near the top or without one`() {
        val screen = "<p>${"This paragraph is the article's own text. ".repeat(30)}</p>"
        val captioned = "<figure>$copy<figcaption>Figure 1. How it works.</figcaption></figure>"
        fun left(html: String) = read(html, card = card).body.let { it.select("img").size to it.text().contains("Figure 1") }
        assertEquals("far down", 1 to true, left("$screen$screen$captioned$screen"))
        assertEquals("at the top", 0 to false, left("$captioned$screen"))
        assertEquals("near it", 0 to false, left("<p>${"Two of these make an opening. ".repeat(3)}</p>".repeat(3) + captioned + screen))
        assertEquals("no caption", 0 to false, left("$screen$screen$copy$screen"))
    }

    @Test
    fun `no picture anywhere, none on top`() {
        assertNull(read("<p>Only text.</p>").leadImage)
    }

    @Test
    fun `a video's preview at the start stays in the text, with its link`() {
        val html = "<a href=\"https://youtu.be/dQw4w9WgXcQ\"><img src=\"https://cdn.example.org/v.jpg\"></a><p>${"Words. ".repeat(60)}</p>"
        for (card in listOf(null, "https://cdn.example.org/v.jpg")) {
            val read = com.saulhdev.feeder.utils.readerBody(html.byteInputStream(), "https://example.org/a", leadImageUrl = card)
            assertEquals(card, read.leadImage)
            assertEquals(1, read.body.select("a > img").size)
        }
    }

    @Test
    fun `the reader draws the picture first, then the headline and the card's byline`() {
        val page = File("src/main/java/com/saulhdev/feeder/ui/pages/ArticlePage.kt").readText()
        val picture = page.indexOf("if (picture != null && picture != neverCame) {")
        val headline = page.indexOf("text = title,")
        val byline = page.indexOf("ArticleMeta(")
        assertTrue(picture in 1 until headline && headline < byline)
        assertTrue(page.contains(".bleed(CARD_MARGIN)"))
        assertTrue(page.contains("fontWeight = FontWeight.SemiBold,"))
        // Either side of the line break, whatever the indentation.
        assertTrue("the date line is quiet", Regex("""style = MaterialTheme\.typography\.bodySmall,\s+color = MaterialTheme\.colorScheme\.onSurfaceVariant,""").containsMatchIn(page))
        assertTrue("the body is read once, for both", Regex("""readerBodyText\(\s+article = article,""").containsMatchIn(page))
        assertFalse(page.contains("htmlFormattedText("))
    }
}
