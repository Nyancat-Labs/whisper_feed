package com.saulhdev.feeder

import com.saulhdev.feeder.utils.imageIdentity
import com.saulhdev.feeder.utils.sizedImageUrl
import org.junit.Assert.assertNotEquals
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

    @Test
    fun `pictures with a path keep the old identity`() {
        assertEquals("cdn.example.org/a/stk048.png", imageIdentity("https://cdn.example.org/a/STK048.png?w=1200"))
        assertEquals("cdn.example.org", imageIdentity("https://cdn.example.org/"))
    }
}
