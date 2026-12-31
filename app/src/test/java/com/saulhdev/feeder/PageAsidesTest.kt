package com.saulhdev.feeder

import com.saulhdev.feeder.data.db.models.authorName
import com.saulhdev.feeder.utils.stripPageChrome
import net.dankito.readability4j.extended.Readability4JExtended
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the reader walk found in pages and bylines (Szept 1167). */
class PageAsidesTest {
    // Szept 1182: Golem's counter, Interaksyon's bubble, CryptoSlate's chart, Amar Ujala's record.
    @Test
    fun `pictures of the site and a script's record go, the chart around a logo stays`() {
        val body = org.jsoup.Jsoup.parse(
            "<p>Story.</p><img src=\"https://x.org/c.php\" width=\"1\" height=\"1\"><img src=\"https://x.org/assets/icons/bubble.png\" height=\"24\">" +
                "<figure><img src=\"https://x.org/wp-content/themes/x/logo.jpg\"><p>Open interest fell 7%</p></figure><img src=\"https://x.org/icons/of-the-century.jpg\" width=\"900\">" +
                "<span>{\"_id\":\"6b36\",\"slug\":\"${"a".repeat(90)}\"}</span><pre><span>{\"_id\":\"6b36\",\"slug\":\"${"a".repeat(90)}\"}</span></pre>",
        ).body()
        com.saulhdev.feeder.utils.dropDesignPictures(body)
        com.saulhdev.feeder.utils.dropRecords(body)
        assertEquals(listOf("https://x.org/icons/of-the-century.jpg"), body.select("img").map { it.attr("src") })
        assertTrue("Open interest fell 7%" in body.text())
        assertEquals("only the code", 1, body.select("span").size)
    }

    // The Onion's headlines, Reforma's hidden cross; a hidden paragraph is NZ Herald's own text (Szept 1182).
    @Test
    fun `lists of other posts and hidden drawings go, hidden words stay`() {
        val page = org.jsoup.Jsoup.parse(
            "<meta property=\"og:image\" content=\"https://x.org/w1200/card.png\"><img style=\"display: none;\" src=\"/s2048/card.png\"><div class=\"wp-block-query\"><ul><li><h3>Another headline</h3></li></ul></div><img style=\"display:none;\" src=\"/btn.png\">" +
                "<img style=\"display:none\" src=\"/photo.jpg\"><p style=\"display:none\">By Thursday she was home.</p>" +
                "<div class=\"wp-block-query\"><div class=\"wp-block-post-content\"><p>A whole post.</p></div></div>",
        )
        com.saulhdev.feeder.utils.stripPageChrome(page)
        assertEquals(listOf("/s2048/card.png", "/photo.jpg"), page.select("img").map { it.attr("src") })
        assertEquals("By Thursday she was home. A whole post.", page.body().text())
    }
    private val story = "<p>${"The story goes on and on for a good while. ".repeat(30)}</p>"

    private fun left(html: String) = Jsoup.parse(html, "https://example.org/a").also(::stripPageChrome).body()

    @Test
    fun `a player's words for old browsers go and its sound stays`() {
        val body = left("<main>$story<audio><source src=\"/a.mp3\"><p>Your browser does not support the audio element.</p></audio>" +
            "<video poster=\"/p.jpg\"><source src=\"/v.mp4\">Your browser can't play this.</video></main>")
        assertFalse("browser" in body.text())
        assertEquals(2, body.select("source").size)
    }

    @Test
    fun `closed menus and newsletter boxes go`() {
        val body = left("<main>$story<div class=\"summary__dropdown\"><p>In short, one.</p></div><section class=\"article-newsletter\"><p>Get our news.</p></section></main>")
        assertTrue("goes on and on" in body.text())
        assertFalse("In short" in body.text() || "Get our news" in body.text())
    }

    @Test
    fun `a heading about newsletters and an article in such a box stay`() {
        assertTrue("The boom" in left("<main>$story<h2 id=\"the-newsletter-boom\" class=\"newsletter\">The boom</h2></main>").text())
        assertTrue("goes on and on" in left("<main><div class=\"newsletter\">$story</div></main>").text())
    }

    @Test
    fun `what the page doesn't show goes, and a hidden article stays`() {
        val body = left("<main>$story<span class=\"screen-reader-text\">list 1 of 3</span><div hidden=\"true\"><p>No longer yours.</p></div>" +
            "<div hidden id=\"S:1\"><p>Streamed.</p></div><p class=\"sr-only md:not-sr-only\">Shown.</p></main>")
        assertFalse("list 1" in body.text() || "No longer" in body.text())
        assertTrue("Streamed." in body.text() && "Shown." in body.text())
        assertTrue("goes on and on" in left("<main><div hidden>$story</div></main>").text())
    }

    @Test
    fun `numbered code becomes the code, and other tables stay`() {
        val body = left("<main>$story<table><tr><td><div><div>1</div><div>2</div></div></td><td><div><div><span>cd </span><span>a</span></div>" +
            "<div>  ls</div></div></td></tr></table><table><tr><td>1</td><td>First</td></tr></table></main>")
        assertEquals("cd a\n  ls", body.selectFirst("pre")?.wholeText())
        assertEquals(1, body.select("table").size)
    }

    @Test
    fun `what only a wide window shows goes when it stands there twice`() {
        val body = left("<main>$story<div class=\"hidden md:flex\">$10 at a shop</div><div class=\"md:hidden\">$10 at a shop</div>" +
            "<div class=\"hidden md:block\">Only here.</div></main>")
        assertEquals(1, body.text().split("$10 at a shop").size - 1)
        assertTrue("Only here." in body.text())
    }

    @Test
    fun `a label is set apart from its text`() {
        assertTrue("Image credits The library" in left("<main>$story<p><span class=\"x__label\">Image credits</span><span class=\"x__text\">The library</span></p></main>").text())
    }

    @Test
    fun `a closed box and a poll go, an open one stays`() {
        val body = left("<main><div x-data=\"{ open: false }\"><a>Jane Roe</a><div x-show=\"open\">Her life.</div></div>$story" +
            "<div x-data=\"{ more: true }\"><p x-show=\"more\">Shown.</p></div>" +
            "<div role=\"group\"><b>1</b>Pick<div role=\"progressbar\"></div><p>One; Two; Three</p></div></main>")
        assertFalse("Her life" in body.text() || "One; Two" in body.text())
        assertTrue("Shown." in body.text() && "Jane Roe" in body.text())
    }

    @Test
    fun `a photo in a button or with a clutter's name stays, an icon's button doesn't matter`() {
        val body = left("<main>$story<figure class=\"share\"><button class=\"x\"><div class=\"popup\" id=\"img\"><picture><img class=\"img-share\" src=\"https://example.org/a.jpg\"></picture></div><span>view larger image</span></button>" +
            "<figcaption>A house.</figcaption></figure><figure><img src=\"https://example.org/b.jpg\"><button id=\"full\">View in full screen</button></figure><button id=\"b\"><img src=\"https://example.org/icon.png\"></button></main>")
        val figure = body.selectFirst("figure")!!
        assertEquals("A house.", figure.text())
        assertTrue(figure.select("button, .share, .popup, .img-share").isEmpty() && figure.selectFirst("img[src]") != null)
        assertTrue(body.selectFirst("button#b img") != null && body.selectFirst("figure button#full") != null)
    }

    // Built as the pages are that lost theirs: ESA, The Reporter, VnExpress, Love and Olive Oil (Szept 1182).
    private fun read(html: String) =
        Readability4JExtended("https://example.org/a", Jsoup.parse("<html><body>$html</body></html>", "https://example.org/a").also(::stripPageChrome))
            .parse().articleContent!!

    private val photo = { n: Int -> "<figure><div><div><div><div><img src=\"https://example.org/$n.jpg\"></div></div></div></div><figcaption>Photo $n</figcaption></figure>" }

    @Test
    fun `a photo keeps the boxes it stands in, a gallery all of its photos`() {
        val read = read("<main><div class=\"text\">$story<div class=\"media\"><div class=\"image image--has-modal\" role=\"button\" tabindex=\"0\">${photo(1)}</div></div>$story" +
            "<div class=\"gallery\"><div>${photo(2)}</div><div>${photo(3)}</div><div>${photo(4)}</div><nav>1 of 3</nav></div>" +
            "<figure><a href=\"javascript:;\"><img src=\"https://example.org/5.jpg\"></a></figure>$story</div></main>")
        assertEquals(listOf(1, 2, 3, 4, 5).map { "https://example.org/$it.jpg" }, read.select("img").map { it.attr("src") })
    }

    @Test
    fun `a part of the story with photos and a list of links stays, another article's card doesn't`() {
        val links = "<ol>" + (1..8).joinToString("") { "<li><a href=\"/r$it\">Recipe number $it, with pistachio</a></li>" } + "</ol>"
        val group = "<div class=\"wp-block-group\"><div><h2>Your favourites</h2><p>These were the recipes that most people made this year, and pistachio won by a mile.</p>" +
            "${photo(1)}$links${photo(2)}$links</div></div>"
        val card = "<div class=\"card\"><a href=\"/other\">${photo(9)}</a><a href=\"/other\">Read this one as well</a></div>"
        val read = read("<main><div class=\"post-content\">$story$group$story$card</div></main>")
        assertTrue(read.text(), "pistachio won by a mile" in read.text() && "Recipe number 8" in read.text())
        assertEquals(listOf("https://example.org/1.jpg", "https://example.org/2.jpg"), read.select("img").map { it.attr("src") })
    }

    @Test
    fun `a quiz within a story goes, a page that is a quiz keeps it`() {
        fun ask(n: Int) = "<h3>Question $n?</h3>" + (1..4).joinToString("") { "<input type=\"radio\" name=\"q$n\"><label>Answer $it</label>" }
        val quiz = "<div class=\"cq\"><b>Which one are you?</b>${ask(1)}${ask(2)}${ask(3)}</div>"
        val text = "<p>${"A story of some length, told in words. ".repeat(20)}</p>"
        val body = left("<main>$text$quiz<p>The end.</p></main>")
        assertFalse("Which one" in body.text() || "Answer" in body.text())
        assertTrue("The end." in body.text())
        assertTrue("Which one" in left("<main><p>Take it.</p>$quiz</main>").text())
        val poll = { n: Int -> "<div>" + (1..5).joinToString("") { "<input type=\"radio\" name=\"p$n\">" } + "</div>" }
        assertTrue("told in words" in left("<main><p>${"The page's foot. ".repeat(40)}</p><div>$text$text${poll(1)}$text${poll(2)}</div></main>").text())
        assertTrue("Yes" in left("<main>$text<form><input type=\"radio\" name=\"a\">Yes<input type=\"radio\" name=\"a\">No</form></main>").text())
    }

    @Test
    fun `an author's line holds names only`() {
        assertEquals("Jane Roe | Editor", authorName("Jane Roe &#124; Editor"))
        assertEquals("Jane Roe", authorName("jane@example.org (Jane Roe); Jane Roe"))
        assertEquals("Jane Roe, The Example Post", authorName("Jane Roe; (c) 2026; The Example Post"))
        assertEquals("Jane Roe, John Doe", authorName(" Jane Roe, John Doe "))
        assertEquals("staff@example.org", authorName("staff@example.org"))
        assertEquals("Example News", authorName("&lt;a href=&quot;//example&quot; hreflang=&quot;en&quot;&gt;Example News&lt;/a&gt;"))
        assertEquals("Jane Roe", authorName("Jane Roe <jane@example.org>"))
    }

    // DR's short news and Afford Anything's offer (Szept 1182).
    @Test
    fun `of several articles in full, the one with the page's title stays`() {
        fun item(name: String, tag: String) = "<article class=\"news\"><$tag>$name</$tag><p>$name. ${"More of what happened there, in a few words. ".repeat(4)}</p></article>"
        val names = listOf("The king gives his speech tonight", "A fire in a flat by the harbour", "Snow is on its way to the north")
        val list = names.mapIndexed { i, n -> item(n, if (i == 1) "h1" else "h3") }.joinToString("")
        val body = left("<title>A fire in a flat by the harbour | News</title><main>$list</main>")
        assertTrue(body.text(), "A fire in a flat" in body.text() && "speech" !in body.text() && "Snow" !in body.text())
        // A teaser further down with the same name is not the story.
        val page = "<title>A fire in a flat by the harbour | News</title><article id=\"post\"><h1>A fire in a flat by the harbour</h1><p>${"The whole story. ".repeat(20)}</p></article>"
        assertTrue("The whole story" in left(page + "<div>$list</div>").text())
    }

    @Test
    fun `a box to sign up by email goes with its words, a form in a story leaves the story`() {
        val offer = "<div><h2>Get smarter in five minutes.</h2><p>Two pages, free.</p><form><input type=\"email\"><button>Send me the pages</button></form></div>"
        val text = "<p>${"A story of some length, told in words. ".repeat(80)}</p>"
        val body = left("<main><div>$offer$text<p>The end.</p></div></main>")
        assertFalse(body.text(), "smarter" in body.text() || "Two pages" in body.text())
        assertTrue("told in words" in body.text() && "The end." in body.text())
    }

    @Test
    fun `an empty picture or a stand-in goes, the photo beside it stays`() {
        val html = "<p>Text.</p><img src=\"data:image/gif;base64,R0lGODlhAQABAAAAACH5BAEKAAEALAAAAAABAAEAAAICTAEAOw==\"><img src=\"https://x.org/p.jpg\"><img src=\"https://x.org/static/article-placeholder.7ee1b1ea.jpg\">"
        val body = org.jsoup.Jsoup.parse(html).body().also { com.saulhdev.feeder.utils.dropDesignPictures(it) }
        assertEquals(listOf("https://x.org/p.jpg"), body.select("img").map { it.attr("src") })
    }
}
