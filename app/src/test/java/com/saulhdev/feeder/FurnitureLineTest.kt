package com.saulhdev.feeder

import com.saulhdev.feeder.utils.dropFurnitureLines
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FurnitureLineTest {

    private fun cleaned(html: String) = Jsoup.parse(html).body().also(::dropFurnitureLines).text()

    @Test
    fun `labels left by emptied ad slots and sign-up boxes go`() {
        // Darknet, 404 Media, New Scientist, JetBrains, The Portugal News, Lifehacker.
        val text = cleaned(
            "<p>First.</p><div><span>Advertisement</span></div><p>Second.</p>" +
                "<h3>Sign up to newsletter</h3><p>Sign up to Health Check</p><p>Subscriber-only newsletter</p>" +
                "<p>Subscribe to JetBrains Blog updates</p><h2>Related articles</h2>" +
                "<a><span>Add as a preferred source on Google</span></a><p>Third.</p>"
        )
        assertEquals("First. Second. Third.", text)
    }

    /** TechRadar, Tom's Hardware, Space and their sister sites; the note is RTÉ's. */
    @Test
    fun `a row of buttons and a player's cookie note go`() {
        val text = cleaned(
            "<p>First.</p><div><span><div><p><span>Add us as a preferred source on Google</span></p></div></span>" +
                "<span><div><p><span>Subscribe to our newsletter</span></p></div></span></div>" +
                "<p><span><span>We need your consent to load this player</span><span>We use it to manage extra content " +
                "that can set cookies on your device.</span>Manage Preferences</span></p><p>Second.</p>" +
                "<p>We need your consent, the minister said, and went on to explain why.</p>"
        )
        assertEquals("First. Second. We need your consent, the minister said, and went on to explain why.", text)
    }

    @Test
    fun `a date written once for a screen reader and once for the eye is shown once`() {
        assertEquals("Published On 30 Dec 2026", cleaned("<p><span>Published On 30 Dec 2026</span><span aria-hidden=\"true\">30 Dec 2026</span></p>"))
        assertEquals("A formula x = 12", cleaned("<p><span>A formula</span> <span aria-hidden=\"true\">x = 12</span></p>"))
    }

    @Test
    fun `lines about scrolling past an advert and listening go`() {
        assertEquals("One. Two.", cleaned(
            "<p>One.</p><p>Advertisement - scroll for more content</p><p>Advertisement · Scroll to continue</p><div><span>Advertisement. Scroll to continue reading.</span></div><p>·</p>" +
                "<a href=\"#skip-16\">skip past newsletter promotion</a><span>Listen to article</span><div>[[duration]] minutes</div><p>Link copied to clipboard</p><p>Two.</p>"))
        assertEquals("Advertisement spending rose in May", cleaned("<p>Advertisement spending rose in May</p>"))
    }

    @Test
    fun `a sentence that mentions them stays`() {
        val text = cleaned(
            "<p>The advertisement ran for a week before it was pulled.</p>" +
                "<p>Sign up to vote by Friday, the council said, or lose your say in the matter.</p>"
        )
        assertTrue(text.contains("The advertisement ran"))
        assertTrue(text.contains("Sign up to vote by Friday"))
    }

    @Test
    fun `a gated story keeps the line that says why it stops`() {
        assertTrue(cleaned("<p>Sign up for free access to this post</p>").contains("free access"))
    }

    @Test
    fun `a line holding a picture is not furniture`() {
        assertFalse(
            Jsoup.parse("<p><img src=\"https://example.com/ad.png\">Advertisement</p>").body()
                .also(::dropFurnitureLines).select("img").isEmpty()
        )
    }
}
