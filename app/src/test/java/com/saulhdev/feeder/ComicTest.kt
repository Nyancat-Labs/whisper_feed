package com.saulhdev.feeder

import com.saulhdev.feeder.utils.dropButtons
import com.saulhdev.feeder.utils.readerBody
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** An article that is one picture shows all of it, not the 16:9 of it that a card does (Szept 1167). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class ComicTest {
    private val comic = "https://example.org/c.png"

    private fun read(html: String, card: String? = comic) =
        readerBody(html.byteInputStream(), "https://example.org/1", "Leap", card)

    @Test
    fun `a comic stays in the text, with its second joke`() {
        for (card in listOf(comic, null)) {
            val read = read("<img src=\"$comic\" title=\"There were extra leap days as well.\" alt=\"Leap\">", card)
            assertNull(read.leadImage)
            assertEquals(1, read.body.select("img").size)
            assertEquals("There were extra leap days as well.", read.body.text())
        }
    }

    @Test
    fun `one with a line of text stays when its address says it is a comic`() {
        val tall = "https://example.org/comics/20261229.webp"
        assertNull(read("<a href=\"/1\"><img src=\"$tall\"></a><p>Hovertext: a joke.</p>", tall).leadImage)
    }

    @Test
    fun `a file's name is no joke`() =
        assertEquals("", read("<img src=\"$comic\" title=\"IMG_20261230_a_long_name\">").body.text())

    @Test
    fun `an article's picture goes on top as before`() {
        val story = "<p>${"The story goes on for a while. ".repeat(20)}</p>"
        assertEquals(comic, read("<img src=\"$comic\">$story").leadImage)
        assertEquals(comic, read("<img src=\"$comic\"><p>A short teaser.</p>").leadImage)
        // Another picture than the card's, or none in the text.
        assertEquals(comic, read("<img src=\"https://example.org/d.png\"><p>Short.</p>").leadImage)
        assertEquals(comic, read("<p>Short.</p>").leadImage)
    }

    @Test
    fun `buttons go, but not a word or a picture`() {
        val body = Jsoup.parse("<div><button>Shop Now</button></div><p>A <button>word</button> here.</p><button><img src=\"/a.jpg\"></button>").body()
        dropButtons(body)
        assertEquals("A word here.", body.text())
        assertEquals(1, body.select("img").size)
    }
}
