package com.saulhdev.feeder

import coil.network.HttpException
import com.saulhdev.feeder.utils.getLinkedVideo
import com.saulhdev.feeder.utils.neverComes
import com.saulhdev.feeder.utils.offerLargerPictures
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.UnknownHostException

/** Pictures the reader walk found soft, or never there (Szept 1167). */
class LargerPictureTest {
    private fun srcset(html: String) =
        Jsoup.parse(html).body().also(::offerLargerPictures).selectFirst("img")!!.attr("srcset")

    @Test
    fun `the same file's larger sizes are offered`() = assertEquals(
        "/a.jpg?width=445&dpr=1 445w, /a.jpg?width=620&dpr=2 1240w, /a.jpg?width=620&dpr=1 620w",
        srcset("<picture><source srcset=\"/a.jpg?width=620&amp;dpr=2\"><source srcset=\"/a.jpg?width=620&amp;dpr=1\">" +
            "<img src=\"/a.jpg?width=445&amp;dpr=1\"></picture>"),
    )

    @Test
    fun `another cut, a dark one and a smaller one are not`() {
        assertEquals("", srcset("<picture><source srcset=\"/tall.jpg?w=900\"><source srcset=\"/a.jpg?w=300\"><img src=\"/a.jpg?w=600\"></picture>"))
        assertEquals("", srcset("<picture><source srcset=\"/dark.png\"><img src=\"/light.png\"></picture>"))
        assertEquals("/k.jpg 9w", srcset("<picture><source srcset=\"/a.jpg 800w\"><img src=\"/a.jpg\" srcset=\"/k.jpg 9w\"></picture>"))
    }

    // BikeEXIF and Ilta-Sanomat (Szept 1182).
    @Test
    fun `a size in the address's path counts too`() {
        assertEquals("/_300x200_crop_60_line/a-1.jpg?v=1 300w, /_576x384_crop_60_line/a-1.jpg.webp?v=2 576w, /_1200x800_crop_82_line/a-1.jpg?v=3 1200w",
            srcset("<picture><source srcset=\"/_576x384_crop_60_line/a-1.jpg.webp?v=2 576w, /_1200x800_crop_82_line/a-1.jpg?v=3 1200w\"><img src=\"/_300x200_crop_60_line/a-1.jpg?v=1\"></picture>"))
        assertEquals("/k/normal/468.jpg 468w, /k/normal/978.webp 978w",
            srcset("<picture><source srcset=\"/k/normal/978.webp 978w\"><img src=\"/k/normal/468.jpg\"></picture>"))
        assertEquals("another shape", "", srcset("<picture><source srcset=\"/_600x600_crop/a.jpg 600w\"><img src=\"/_300x200_crop/a.jpg\"></picture>"))
        assertEquals("another photo", "", srcset("<picture><source srcset=\"/_600x400_crop/b.jpg 600w\"><img src=\"/_300x200_crop/a.jpg\"></picture>"))
    }

    @Test
    fun `a picture with no address of its own takes them`() = assertEquals(
        "/s.jpg 560w, /m.jpg 920w",
        srcset("<picture><source type=\"image/avif\" srcset=\"/x.avif 920w\"><source srcset=\"/s.jpg 560w, /m.jpg 920w\"><img src=\"data:image/gif;base64,R0\"></picture>"),
    )

    @Test
    fun `a link to a video is known, one to a channel is not`() {
        for (link in listOf("https://youtu.be/dQw4w9WgXcQ?t=5", "https://www.youtube.com/watch?app=m&v=dQw4w9WgXcQ", "https://youtube.com/shorts/dQw4w9WgXcQ")) {
            assertEquals("https://img.youtube.com/vi/dQw4w9WgXcQ/hqdefault.jpg", getLinkedVideo(link)?.imageUrl)
            assertEquals(link, getLinkedVideo(link)?.link)
        }
        assertEquals("https://vimeo.com/123456", getLinkedVideo("https://vimeo.com/123456")?.link)
        for (link in listOf("https://www.youtube.com/@example", "https://example.org/watch?v=dQw4w9WgXcQ", "https://vimeo.com/about")) assertEquals(null, getLinkedVideo(link))
    }

    @Test
    fun `only a lasting failure takes the picture out`() {
        fun http(code: Int) = HttpException(
            Response.Builder().request(Request.Builder().url("https://example.org/a.jpg").build())
                .protocol(Protocol.HTTP_1_1).code(code).message("").build()
        )
        assertTrue(neverComes(http(404)) && neverComes(http(403)))
        assertTrue(neverComes(IllegalStateException("BitmapFactory returned a null bitmap. Often this means…")))
        assertFalse(neverComes(http(429)) || neverComes(http(503)) || neverComes(http(504)))
        assertFalse(neverComes(UnknownHostException("example.org")) || neverComes(IOException("timeout")))
    }
}
