package com.saulhdev.feeder

import com.saulhdev.feeder.utils.stripPageChrome
import net.dankito.readability4j.extended.Readability4JExtended
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitArticleTest {

    private fun paragraphs(prefix: String, count: Int) =
        (1..count).joinToString("") { "<p>$prefix paragraph $it, long enough to read as the article's own prose and not a caption.</p>" }

    /** Ars Technica: the article in two blocks, each in its own wrapper, an advert between. */
    private val ars = """
        <html><body><header><h1>Anthropic gives outside AI watchdog access</h1></header>
        <div class="grid"><div class="relative"><div class="post-content post-content-double">
        ${paragraphs("Opening", 8)}</div></div></div>
        <div class="ad-wrapper"><div class="ad ad--mid-content"></div></div>
        <div class="grid"><div class="relative"><div class="post-content post-content-double">
        ${paragraphs("Later", 14)}</div></div></div>
        <footer><p>Comments and more stories.</p></footer></body></html>
    """.trimIndent()

    @Test
    fun `an article split around its adverts is read whole`() {
        val document = Jsoup.parse(ars, "https://arstechnica.com/ai/2026/10/watchdog/")
        stripPageChrome(document)
        val text = Readability4JExtended("https://arstechnica.com/ai/2026/10/watchdog/", document).parse().textContent.orEmpty()
        assertTrue("the opening survives", text.contains("Opening paragraph 1,"))
        assertTrue("and the rest", text.contains("Later paragraph 14,"))
        assertTrue("in page order", text.indexOf("Opening paragraph 8,") < text.indexOf("Later paragraph 1,"))
    }

    @Test
    fun `only blocks named as the article's body are joined`() {
        val document = Jsoup.parse(
            "<html><body><div class=\"card\"><p>One.</p></div><div class=\"card\"><p>Two.</p></div></body></html>",
        )
        stripPageChrome(document)
        assertEquals(2, document.select("div.card").size)
    }

    // ANSA's cards, each with an "article-content" of its own (Szept 1182).
    @Test
    fun `the teasers of other articles go`() {
        val cards = (1..30).joinToString("") { "<article><div class=\"article-content\"><h2><a href=\"/n$it\">Another story of the day, number $it, with a headline of some length</a></h2></div></article>" }
        val document = Jsoup.parse("<html><body><main><section>$cards</section><div class=\"article-body\">${paragraphs("Story", 4)}</div></main></body></html>", "https://example.org/a")
        stripPageChrome(document)
        assertEquals(0, document.select("div.article-content").size)
        val text = Readability4JExtended("https://example.org/a", document).parse().textContent.orEmpty()
        assertTrue(text, "Story paragraph 4" in text && "Another story" !in text)
    }

    @Test
    fun `the entries of a live page are its text, and stay`() {
        val entries = (1..5).joinToString("") { "<article><div class=\"post-content\">${paragraphs("Entry $it", 2)}</div></article>" }
        val document = Jsoup.parse("<html><body><main>$entries</main></body></html>", "https://example.org/a")
        stripPageChrome(document)
        (1..5).forEach { assertTrue("Entry $it paragraph 2" in document.text()) }
    }

    @Test
    fun `a body block inside another is not moved`() {
        val document = Jsoup.parse(
            "<html><body><div class=\"entry-content\"><p>Outer.</p><div class=\"entry-content\"><p>Inner.</p></div></div></body></html>",
        )
        stripPageChrome(document)
        assertEquals("Outer. Inner.", document.select("div.entry-content").first()!!.text())
        assertEquals(2, document.select("div.entry-content").size)
    }
}
