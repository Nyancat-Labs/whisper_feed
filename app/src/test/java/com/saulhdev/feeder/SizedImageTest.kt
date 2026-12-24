package com.saulhdev.feeder

import com.saulhdev.feeder.utils.dropRepeatedImages
import com.saulhdev.feeder.utils.imageIdentity
import com.saulhdev.feeder.utils.sizedImageUrl
import org.junit.Assert.assertNotEquals
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * The Register's 800-pixel pictures, stretched blocky across a 1080-pixel
 * card (Szept 934): a server that sizes on request is asked for the card's.
 */
class SizedImageTest {

    private val register = "https://image.theregister.com/?imageId=5317911&width=800"

    @Test
    fun `a full-width card on a 1080 phone asks for 1200`() {
        assertEquals(
            "https://image.theregister.com/?imageId=5317911&width=1200",
            sizedImageUrl(register, 1080),
        )
    }

    @Test
    fun `a wider window asks for 1600`() {
        assertEquals(
            "https://image.theregister.com/?imageId=5317911&width=1600",
            sizedImageUrl(register, 1440),
        )
    }

    @Test
    fun `a slot narrower than the width asked for keeps the feed's address`() {
        assertEquals(register, sizedImageUrl(register, 540))
        assertEquals(register, sizedImageUrl(register, 252))
    }

    @Test
    fun `a width is never lowered`() {
        val big = "https://image.theregister.com/?imageId=1&width=2000"
        assertEquals(big, sizedImageUrl(big, 1080))
    }

    @Test
    fun `a stray escaped ampersand is read as one`() {
        assertEquals(
            "https://image.theregister.com/?imageId=1680907&width=1200",
            sizedImageUrl("https://image.theregister.com/?imageId=1680907&amp;width=800", 1080),
        )
    }

    @Test
    fun `width first and a fragment are handled`() {
        assertEquals(
            "https://img.example.org/?width=800&imageId=7#x",
            sizedImageUrl("https://img.example.org/?width=800&imageId=7#x", 600),
        )
        assertEquals(
            "https://img.example.org/?width=1200&imageId=7#x",
            sizedImageUrl("https://img.example.org/?width=800&imageId=7#x", 1080),
        )
    }

    @Test
    fun `other addresses are left exactly alone`() {
        listOf(
            "https://cdn.example.org/a/b.jpg?w=800",
            "https://cdn.example.org/a/b.jpg?width=800",
            "https://cdn.example.org/?id=3&width=800",
            "https://cdn.example.org/a/b.jpg",
            "https://cdn.example.org/?imageId=3",
        ).forEach { assertEquals(it, sizedImageUrl(it, 1080)) }
    }

    @Test
    fun `the feed cards and the article's lead picture use it`() {
        val card = File("src/main/java/com/saulhdev/feeder/ui/overlay/ArticleCard.kt").readText()
        assertEquals(2, Regex("sizedImageUrl\\(it, ").findAll(card).count())
        val page = File("src/main/java/com/saulhdev/feeder/ui/pages/ArticlePage.kt").readText()
        assert(page.contains("model = sizedImageUrl(picture, LocalWindowInfo.current.containerSize.width)"))
    }

    /** Szept 935: with no path, every Register picture was one picture. */
    @Test
    fun `pictures named only in the query are told apart, sizes aside`() {
        val a = "https://image.theregister.com/?imageId=5317911&width=800"
        val b = "https://image.theregister.com/?imageId=1680907&width=800"
        assertNotEquals(imageIdentity(a), imageIdentity(b))
        assertEquals(
            imageIdentity(a),
            imageIdentity("https://image.theregister.com/?width=1600&amp;imageId=5317911"),
        )
    }

    /** Szept 1006: a site may send every picture through one address, and only the first was shown. */
    @Test
    fun `pictures behind one address are told apart by what names them`() {
        val apart = listOf(
            // A resizer given the picture's own address, whole or its path.
            "https://example.org/_next/image?url=%2Fphotos%2Fa.jpg&w=828&q=75" to "https://example.org/_next/image?url=%2Fphotos%2Fb.jpg&w=828&q=75",
            "https://cdn.example.org/resize?width=300&url=https%3A%2F%2Fimg.example.org%2Fa.png" to "https://cdn.example.org/resize?width=300&url=https%3A%2F%2Fimg.example.org%2Fb.png",
            "https://example.org/imagemanager/scale?server=x&file=/images/crop/a.jpg&w=300" to "https://example.org/imagemanager/scale?server=x&file=/images/crop/b.jpg&w=300",
            // A script given a number or a code.
            "https://example.org/image.php?id=1" to "https://example.org/image.php?id=2",
            "https://example.org/Picture.ashx?c=17&w=300" to "https://example.org/Picture.ashx?c=18&w=300",
            "https://example.org/media/show?fileId=abc" to "https://example.org/media/show?fileId=abd",
        )
        for ((a, b) in apart) assertNotEquals(a, imageIdentity(a), imageIdentity(b))
        val body = Jsoup.parse(apart.joinToString("") { (a, b) -> "<img src=\"$a\"><p>Words</p><img src=\"$b\">" }, "https://example.org/").body()
        dropRepeatedImages(body)
        assertEquals(2 * apart.size, body.select("img").size)
    }

    @Test
    fun `the same picture in another size is still the same picture`() {
        val same = listOf(
            "https://example.org/_next/image?url=%2Fphotos%2Fa.jpg&w=828&q=75" to "https://example.org/_next/image?w=1920&amp;q=60&amp;url=%2Fphotos%2Fa.jpg",
            // Beside its own address, which is how the feed may have it.
            "https://cdn.example.org/resize?width=300&url=https%3A%2F%2Fimg.example.org%2Fa.png%3Fv%3D2" to "https://img.example.org/a.png",
            "https://example.org/_next/image?url=%2Fphotos%2Fa.jpg&w=828" to "https://example.org/photos/a.jpg",
            "https://example.org/image.php?id=1&w=300" to "https://example.org/image.php?width=900&id=1&quality=80",
            // Signatures, crops and counters that go with a size.
            "https://img.example.org/v2/abcdef?ixid=1&s=11&w=300" to "https://img.example.org/v2/abcdef?ixid=2&s=22&w=900",
            "https://img.example.org/7f3c?cropH=533&xPos=0" to "https://img.example.org/7f3c?cropH=300&xPos=9",
            "https://pbs.example.org/media/Gabc?format=jpg&name=small" to "https://pbs.example.org/media/Gabc?format=png&name=900x900",
        )
        for ((a, b) in same) assertEquals(imageIdentity(a), imageIdentity(b))
    }

    @Test
    fun `an address that can't be read is no crash`() {
        for (odd in listOf("https://example.org/r?url=%", "https://example.org/r?url", "https://example.org/r?&&=x&", "?", "", "https://example.org/a.php?")) {
            imageIdentity(odd)
        }
        assertEquals("example.org/r?url=%", imageIdentity("https://example.org/r?url=%"))
    }

    @Test
    fun `pictures with a path keep the old identity`() {
        assertEquals("cdn.example.org/a/stk048.png", imageIdentity("https://cdn.example.org/a/STK048.png?w=1200"))
        assertEquals("cdn.example.org", imageIdentity("https://cdn.example.org/"))
    }
}
