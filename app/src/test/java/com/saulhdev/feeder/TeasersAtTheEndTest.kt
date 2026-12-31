package com.saulhdev.feeder

import com.saulhdev.feeder.utils.dropTeasersAtTheEnd
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Cards for a site's other articles, left under the text without their heading (Szept 1167). */
class TeasersAtTheEndTest {
    private val site = "https://example.org/news/a"
    private val text = "<section><p>${"The article itself goes on for a while. ".repeat(20)}</p></section>"

    private fun card(n: Int, host: String = "https://example.org", button: String = "Read Article") =
        """<div><div><p><span>Features</span></p><h2><a href="$host/$n">Another story $n</a></h2><p>What number $n is about.</p>
            <p><span>$button</span></p></div><figure><img src="https://example.org/$n.jpg"><figcaption>(Someone)</figcaption></figure></div>"""

    private fun left(html: String) = Jsoup.parse(html, site).body().also { dropTeasersAtTheEnd(it, site) }

    @Test
    fun `cards for other articles go`() {
        val body = left("<article>$text<div><div>${(1..4).joinToString("") { card(it) }}</div></div></article>")
        assertTrue("goes on for a while" in body.text())
        assertEquals(0, body.select("h2, img").size)
    }

    @Test
    fun `two rows of them go`() {
        val more = (5..8).joinToString("") { "<li>${card(it)}</li>" }
        assertEquals(0, left("<article>$text<div>${(1..4).joinToString("") { card(it) }}</div><ul>$more</ul></article>").select("h2").size)
    }

    @Test
    fun `a list that is the article stays`() {
        val cards = (1..4).joinToString("") { card(it) }
        // Little text above it, other sites' addresses, text after it, and no button they share.
        assertEquals(4, left("<p>Our best of the year.</p><div>$cards</div>").select("h2").size)
        assertEquals(4, left("$text<div>${(1..4).joinToString("") { card(it, host = "https://example.com") }}</div>").select("h2").size)
        assertEquals(4, left("$text<div>$cards</div><p>And that was the year.</p>").select("h2").size)
        assertEquals(4, left("$text<div>${(1..4).joinToString("") { card(it, button = "Price $it").replace("Features", "Kind $it") }}</div>".replace("(Someone)", "")).select("h2").size)
    }

    // Love and Lemons' 25 dishes under a short introduction (Szept 1182).
    @Test
    fun `cards that say more than the text above them are the article`() {
        val dishes = (1..12).joinToString("") { card(it).replace("What number $it is about.", "What number $it is about. ${"How it tastes and what goes with it. ".repeat(5)}") }
        assertEquals(12, left("<article>$text<div>$dishes</div></article>").select("h2").size)
    }

    @Test
    fun `two are left alone`() {
        assertEquals(2, left("$text<div>${card(1)}${card(2)}</div>").select("h2").size)
    }
}
