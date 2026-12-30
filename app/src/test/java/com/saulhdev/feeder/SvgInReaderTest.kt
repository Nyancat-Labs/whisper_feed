package com.saulhdev.feeder

import com.saulhdev.feeder.utils.dropSvgPictures
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A picture there is only an SVG of can't be drawn, and left the loading picture in the text (Szept 1167). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class SvgInReaderTest {
    private fun left(html: String) = Jsoup.parse(html, "https://example.org/a").body().also { dropSvgPictures(it, "https://example.org/a") }

    @Test
    fun `logos and drawings go, a figure with its caption`() {
        val body = left(
            "<p>One.</p><p><img src=\"/prime.svg\" width=\"55\" height=\"16\"></p><img src=\"/logo.svg?v=2\">" +
                "<img src=\"data:image/svg+xml;base64,PHN2Zz4=\"><figure><img src=\"/d.svg\"><figcaption>A drawing</figcaption></figure><p>Two.</p>"
        )
        assertEquals("One. Two.", body.text())
        assertEquals(0, body.select("img").size)
    }

    @Test
    fun `a picture that can be drawn stays`() {
        val body = left("<img src=\"/a.jpg\"><img src=\"/svg/b.png\"><img src=\"/c.svg\" srcset=\"/c.png 800w\"><p>Two.</p>")
        assertEquals(3, body.select("img").size)
    }
}
