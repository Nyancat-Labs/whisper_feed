package com.saulhdev.feeder

import com.saulhdev.feeder.utils.HtmlToPlainTextConverter
import org.junit.Assert.assertEquals
import org.junit.Test

/** The words a card shows of an article (Szept 1023); those of the test phone's articles are in ReaderContentTest. */
class CardTextTest {
    private fun text(html: String) = HtmlToPlainTextConverter().convert(html)

    @Test
    fun `the words of share buttons are not the article's`() {
        assertEquals(
            "First words. Last words.",
            text(
                """<div class="social-share"><a href="#">Share on Facebook</a> <a href="#">Tweet</a></div>
                <p>First words.</p><p>Last words.</p>
                <div class="sharedaddy sd-sharing-enabled"><div class="robots-nocontent sd-block"><h3 class="sd-title">Share this:</h3>
                <ul><li class="share-x"><a>Click to share on X (Opens in new window)</a></li><li class="share-end"></li></ul></div></div>""",
            ),
        )
        assertEquals("One two", text("One <span id=share_tools>Share <b>Save</b></span> two"))
        assertEquals("One two", text("One <ul class=\"job-sharing\"><li>Email</li></ul> two"))
        assertEquals("the word itself is not a button", "Shareholders share", text("<p class=\"shareholders\">Shareholders <i>share</i></p>"))
        // Too long for a row of buttons: a page that names its article so.
        val long = "Words ".repeat(100).trim()
        assertEquals(long, text("<div class=\"post share\"><p>$long</p></div>"))
        assertEquals("nor when there is nothing else", "All there is", text("<div class=\"post share\"><p>All there is</p></div>"))
        assertEquals("a button's icon stands in for nothing", "", text("<img src=a.png><div class=share><img src=b.png alt=Facebook></div>"))
        assertEquals("[It]", text("<img src=a.png alt=It><div class=share><img src=b.png alt=Facebook></div>"))
    }

    /** As FreshRSS sends them on: Szept 1058. */
    @Test
    fun `nor are they in an article from the sync server`() {
        assertEquals("Before the table.", text("<div data-sanitized-class=\"share-buttons\"><a>Share this</a></div><p>Before the table.</p>"))
        assertEquals("Before the table.", text("<div data-sanitized-id=\"share\"><a>Share this</a></div><p>Before the table.</p>"))
    }

    @Test
    fun `an icon's own name is not a word of the article`() {
        assertEquals("One two", text("<p>One <svg viewBox=\"0 0 1 1\"><title>Loader</title><path d=\"M0 0\"/></svg>two</p>"))
    }

    @Test
    fun `a short quotation has its marks, as in the reader`() {
        assertEquals("She said “hello there” and left.", text("<p>She said <q>hello there</q> and left.</p>"))
        assertEquals("“They called it ‘done’ too”", text("<q>They called it <q>done</q> too</q>"))
    }

    @Test
    fun `a list that counts down does so`() {
        assertEquals("3. c\n2. b\n1. a", text("<ol reversed><li>c</li><li> b</li><li>a</li></ol>"))
        assertEquals("10. c\n9. b", text("<ol reversed start=10><li>c</li><li>b</li></ol>"))
        assertEquals("4. d\n9. c\n8. b\n7. a", text("<ol reversed><li>d</li><li value=9>c</li><li>b</li><li>a</li></ol>"))
        assertEquals("2. b\n  2. y\n  1. x\n1. a", text("<ol reversed><li>b<ol reversed><li>y</li><li>x</li></ol></li><li>a</li></ol>"))
        assertEquals("1. a\n2. b", text("<ol><li>a</li><li>b</li></ol>"))
        // With a share button among them, first or last.
        assertEquals("2. b\n1. a", text("<ol reversed><li class=share>Share</li><li>b</li><li>a</li></ol>"))
        assertEquals("3. b\n2. a", text("<ol reversed><li>b</li><li>a</li><li class=share>Share</li></ol>"))
    }
}
