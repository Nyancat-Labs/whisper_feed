package com.saulhdev.feeder

import com.rometools.rome.io.SyndFeedInput
import com.saulhdev.feeder.data.db.MIGRATION_34_35
import com.saulhdev.feeder.data.db.models.Article
import com.saulhdev.feeder.manager.sync.greader.SERVER_FULL_TEXT_MIN_CHARS
import com.saulhdev.feeder.manager.sync.greader.ServerArticle
import com.saulhdev.feeder.manager.sync.greader.ServerText
import com.saulhdev.feeder.manager.sync.greader.StreamLink
import com.saulhdev.feeder.manager.sync.greader.ownWords
import com.saulhdev.feeder.manager.sync.greader.serverFeed
import com.saulhdev.feeder.utils.extensions.asItem
import com.saulhdev.feeder.utils.readerBody
import com.saulhdev.feeder.utils.withoutMarkup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.StringReader
import java.net.URL

/**
 * Szept 1015: a Slate card read "He's going about this all wrong. © Photo
 * illustration by Slate Photo by <a href=...". The sync server puts a photo's
 * credit under the article, and its link comes written out.
 */
class ServerCreditsTest : WithAppData() {

    /** A picture as FreshRSS puts it under an article. */
    private fun picture(credit: String, description: String = "Woman looking off to the side.") =
        "\n<figure class=\"enclosure\"><p class=\"enclosure-content\"><img src=\"https://example.org/photo.gif\" alt=\"\" title=\"\" /></p>" +
            "<p class=\"enclosure-credits\">© $credit</p><figcaption class=\"enclosure-description\">$description</figcaption></figure>\n"

    private val slate = "Photo illustration by Slate Photo by &lt;a href=&quot;https://stock.example.org/contributor/293582/new-africa" +
        "?load_type=author&amp;prev_url=detail&quot;&gt;New Africa&lt;/a&gt;/Adobe Stock."

    /** The article Whisper makes of what the server sends. */
    private fun stored(html: String): Article {
        val feed = serverFeed(
            "Slate", "https://example.org/feed",
            listOf(ServerArticle(id = "1", title = "A question", canonical = listOf(StreamLink("https://example.org/1")), summary = ServerText(html))),
        )
        return Article().updateFromParsedEntry(feed.items!!.single(), "server:https://example.org/1", feed, 1L)
    }

    @Test
    fun `a card, search and the blocked words get the article's own words, not the photo's`() {
        val article = stored("He's going about this all wrong." + picture(slate))
        assertEquals("He's going about this all wrong.", article.description)
        assertEquals("He's going about this all wrong.", article.plainSnippet)
        assertEquals("https://example.org/photo.gif", article.imageUrl)
        // The article itself is kept as it came: the reader shows the photo's credit.
        assertEquals("one", ownWords("<p>one</p><div class=\"enclosure\"><p class=\"enclosure-title\">two</p></div>"))
        assertEquals("one two", ownWords("<p>one</p><p>two</p>"))
        assertEquals("about an enclosure of trees", ownWords("<p>about an enclosure of trees</p>"))
    }

    /** Szept 1057: the credit and its link went with the picture. */
    @Test
    fun `the reader keeps the credit of a picture it shows above the headline`() {
        val url = "https://example.org/1"
        fun reader(html: String, card: String? = "https://example.org/photo.gif") = readerBody(html.byteInputStream(), url, leadImageUrl = card)
        val long = "<p>" + "He's going about this all wrong. ".repeat(60) + "</p>"
        for (words in listOf("<p>He's going about this all wrong.</p>", long)) {
            for (card in listOf("https://example.org/photo.gif", null)) {
                val read = reader(words + picture(slate), card)
                if (card != null || words != long) {
                    assertEquals("https://example.org/photo.gif", read.leadImage)
                    assertTrue(read.body.select("img").isEmpty())
                    assertFalse(read.body.text(), "Woman looking" in read.body.text())
                }
                assertTrue(read.body.text(), "New Africa/Adobe Stock." in read.body.text())
                assertEquals("New Africa", read.body.select(".enclosure-credits a").text())
            }
        }
        // It looks like a stray credit, near the top of a short article.
        assertTrue("Getty Images" in reader("<p>Short.</p>" + picture("Jane Doe/Getty Images")).body.text())
        // With nothing else to read, the description stays.
        assertTrue("A walk" in reader(picture("", "A walk through the old town.")).body.text())
        // No credit, nothing left behind.
        assertEquals("Short.", reader("<p>Short.</p><figure class=\"enclosure\"><img src=\"https://example.org/photo.gif\"></figure>").body.text())
    }

    @Test
    fun `an article with nothing but a picture or a video has its description`() {
        assertEquals("A walk through the old town.", stored(picture("Hulu", "A walk through the old town.")).description)
        assertEquals("Out now. Listen", stored(picture("Hulu", "Out &lt;b&gt;now&lt;/b&gt;.<br />\n&lt;a href=&quot;https://example.org&quot;&gt;Listen&lt;/a&gt;")).description)
        assertEquals("", stored(picture("Hulu", "")).description)
    }

    @Test
    fun `what is said of a picture counts neither for the whole article nor for its reading time`() {
        val words = (1..300).joinToString(" ") { "word$it" }
        assertTrue(stored("Short." + picture("Hulu", words)).description.length < SERVER_FULL_TEXT_MIN_CHARS)
        assertEquals(0, stored("Short." + picture("Hulu", words)).readingMinutes)
        assertEquals("a teaser", 0, stored("$words Read more" + picture("Hulu")).readingMinutes)
        assertEquals(1, stored(words + picture("Hulu")).readingMinutes)
    }

    @Test
    fun `summaries already stored with a credit's link code lose it once`() {
        feed(1)
        val long = "Long. ".repeat(33)
        val credit = "© Photo by <a href=\"https://example.org\">N</a>/Stock."
        fun row(id: String, guid: String, text: String) = sql(
            "INSERT INTO Article (uuid, guid, title, plainTitle, plainSnippet, description, feedId, firstSyncedTime, primarySortTime, categories, pinned, bookmarked, readAt) " +
                "VALUES ('$id', '$guid', '', '', '${text.take(200)}', '$text', 1, 0, 0, '[]', 0, 0, 0)"
        )
        row("a", "server:1", "All wrong. $credit")
        // Cut off in the middle of the credit, as a snippet can be.
        row("b", "server:2", "$long$credit")
        row("c", "server:3", "$long$long$credit")
        row("d", "server:4", credit)
        row("e", "server:5", "© 2026 Example. All of it stays.")
        row("f", "phone-1", "Write © and <a href=x> yourself.")
        MIGRATION_34_35.migrate(db.openHelper.writableDatabase)
        assertEquals(
            listOf("All wrong.", long.trim(), (long + long).trim(), "", "© 2026 Example. All of it stays.", "Write © and <a href=x> yourself."),
            strings("SELECT description FROM Article ORDER BY uuid"),
        )
        assertEquals(
            listOf("All wrong. ", long, (long + long).take(200), "", "© 2026 Example. All of it stays.", "Write © and <a href=x> yourself."),
            strings("SELECT plainSnippet FROM Article ORDER BY uuid"),
        )
    }

    @Test
    fun `a description that holds HTML reads as text when the phone fetches the feed too`() {
        fun summary(description: String) = SyndFeedInput().build(
            StringReader(
                """<rss version="2.0" xmlns:media="http://search.yahoo.com/mrss/"><channel><title>t</title><link>https://example.org/</link><description>d</description>
                <item><title>A film</title><link>https://example.org/1</link><media:content url="https://example.org/1.mp4" medium="video">
                <media:description type="html">$description</media:description></media:content></item></channel></rss>""",
            ),
        ).entries.single().asItem(URL("https://example.org/feed")).summary
        assertEquals("Out now. More", summary("&lt;p&gt;Out now.&lt;/p&gt;&lt;p&gt;&lt;a href=\"https://example.org\"&gt;More&lt;/a&gt;&lt;/p&gt;"))
        assertEquals("Mail <me@example.org>, a <b and c> d", summary("Mail &lt;me@example.org&gt;, a &lt;b and c&gt; d"))
    }

    @Test
    fun `only real tags are taken out`() {
        for (plain in listOf("a <b and c> d", "<name@example.org>", "I <3 it", "x < y > z", "List<String>", "&amp; <http://example.org>")) {
            assertEquals(plain, withoutMarkup(plain))
        }
        assertEquals("one two", withoutMarkup("one<br/>two"))
        assertEquals("by N", withoutMarkup("by <A HREF='https://example.org'>N</A>"))
    }
}
