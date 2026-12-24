/*
 * This file is part of Whisper
 * Copyright (c) 2026   Whisper contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.saulhdev.feeder

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.saulhdev.feeder.data.db.models.Article
import com.saulhdev.feeder.data.entity.JsonFeed
import com.saulhdev.feeder.data.entity.SourceEditViewState
import com.saulhdev.feeder.manager.models.FeedParser
import com.saulhdev.feeder.manager.models.OPMLParser
import com.saulhdev.feeder.manager.models.SourceToRoom
import com.saulhdev.feeder.manager.models.sourcesSkipped
import com.saulhdev.feeder.ui.pages.SourceAddPage
import com.saulhdev.feeder.ui.pages.SourceEditPage
import com.saulhdev.feeder.utils.normalizeFeedUrl
import com.saulhdev.feeder.utils.preferringHttps
import com.saulhdev.feeder.utils.webAddressOrNull
import com.saulhdev.feeder.viewmodels.SourceEditViewModel
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config
import java.net.URL

/** Feed addresses as people, other readers and feeds themselves write them (Szept 1000). */
@Config(sdk = [35], qualifiers = "w411dp-h891dp")
class FeedAddressTest : WithPages() {

    private fun address(text: String) = webAddressOrNull(text)?.toString()

    @Test
    fun `an address is read however it is written`() {
        val same = "https://example.org/rss"
        for (typed in listOf(
            "https://example.org/rss", "example.org/rss", "  example.org/rss ", "feed://example.org/rss",
            "feed:https://example.org/rss", "FEED://https://example.org/rss", "https:/example.org/rss", "//example.org/rss",
        )) assertEquals("typed as '$typed'", same, address(typed))
        // A query with an address in it, a port, a sign-in, a device at home.
        for (typed in listOf(
            "https://example.org/rss?of=https://example.com/", "https://example.org:8443/rss",
            "https://reader:secret@example.org/rss", "http://nas:8080/rss", "https://example.org/@somebody.rss",
        )) assertEquals(typed, address(typed))
        assertEquals("https://example.org/@somebody", address("example.org/@somebody"))
    }

    @Test
    fun `what isn't an address is refused`() {
        for (typed in listOf(
            "", "  ", "https://", "feed:", "example.org:feed", "https://example.org:80a/feed", "https://exam ple.org/feed",
            "htp://example.org/feed", "https//example.org/feed", "somebody@example.org", "mailto:somebody@example.org",
            "javascript:alert(1)", "ftp://example.org/feed", "https://example.org:99999/feed", "nothing",
        )) assertNull("'$typed' gave ${address(typed)}", address(typed))
    }

    @Test
    fun `an address moved to https keeps its sign-in and loses only http's own port`() {
        fun moved(url: String) = URL(url).preferringHttps().toString()
        assertEquals("https://reader:secret@example.org/feed", moved("http://reader:secret@example.org:80/feed"))
        assertEquals("https://example.org/feed?a=1&b=2", moved("http://example.org:80/feed?a=1&b=2"))
        assertEquals("https://example.org:8080/feed", moved("http://example.org:8080/feed"))
        // As 1.0.8 stored it.
        assertEquals("https://example.org/feed", moved("https://example.org:80/feed"))
        assertEquals("https://example.org:443/feed", moved("https://example.org:443/feed"))
        assertEquals(normalizeFeedUrl("http://example.org:80/feed"), normalizeFeedUrl(moved("http://example.org:80/feed")))
    }

    private fun import(vararg addresses: String): Int = runBlocking {
        val parser = OPMLParser(SourceToRoom())
        parser.parseInputStream(
            ("""<?xml version="1.0"?><opml version="1.1"><body><outline text="News">""" +
                    addresses.joinToString("") { """<outline text="x" type="rss" xmlUrl="$it"/>""" } +
                    "</outline></body></opml>").byteInputStream()
        )
        parser.skipped
    }

    @Test
    fun `an odd line in an OPML file costs that line and not the import`() {
        val skipped = import(
            "https://example.org/1", "feed:https://example.org/2", "feed://example.org/3", "", "example.org:feed", "http://example.org/4",
        )
        assertEquals((1..4).map { "https://example.org/$it" }, strings("SELECT url FROM Feeds ORDER BY url"))
        // The category still ends where it should, around lines left out.
        assertEquals(listOf("News"), strings("SELECT DISTINCT tag FROM Feeds"))
        assertEquals(2, skipped)
        assertTrue(sourcesSkipped(context, skipped).startsWith("2 "))
        assertEquals("the next file starts from none", 0, import("https://example.org/5"))
    }

    private fun parse(type: String, body: String): JsonFeed = runBlocking {
        FeedParser().parseFeedResponse(URL("https://example.org/feed"), body.toResponseBody(type.toMediaType()), findIcon = false)
    }

    private fun atom(vararg links: String) = parse(
        "application/atom+xml",
        """<?xml version="1.0" encoding="utf-8"?><feed xmlns="http://www.w3.org/2005/Atom"><title>T</title><id>x</id>
        <updated>2026-12-20T10:00:00Z</updated><entry><title>E</title><id>e1</id><updated>2026-12-20T10:00:00Z</updated>
        ${links.joinToString("")}<summary>s</summary></entry></feed>""",
    ).items!!.single().url

    @Test
    fun `an Atom entry opens the article and not the entry's own file`() {
        val self = """<link rel="self" href="https://example.org/api/1.atom"/>"""
        assertEquals("https://example.org/story", atom(self, """<link rel="alternate" href="/story"/>"""))
        assertEquals("https://example.org/story", atom(self, """<link href="https://example.org/story"/>"""))
        assertEquals(
            "https://example.org/story",
            atom(
                self, """<link rel="alternate" type="application/json" href="https://example.org/1.json"/>""",
                """<link rel="alternate" type="text/html" href="https://example.org/story"/>""",
            ),
        )
        assertEquals("with nothing better, it is still a link", "https://example.org/api/1.atom", atom(self))
    }

    @Test
    fun `a feed with a malformed address of its own is still read`() {
        val feed = parse(
            "application/rss+xml",
            """<?xml version="1.0"?><rss version="2.0" xmlns:atom="http://www.w3.org/2005/Atom"><channel><title>T</title>
            <link>htp:/example</link><atom:link rel="self" href="https://example.org:x/feed"/><description>d</description>
            <item><title>E</title><link>https://example.org/1</link>
            <description>&lt;img src="/picture.jpg"&gt; Text</description></item></channel></rss>""",
        )
        assertEquals("the address that answered stands in for its own", "https://example.org/feed", feed.feed_url)
        val article = Article().updateFromParsedEntry(feed.items!!.single(), "guid", feed, 1)
        assertEquals("https://example.org/picture.jpg", article.imageUrl)
    }

    @Test
    fun `a JSON feed's list of authors is shown, and a wrong one costs only the names`() {
        fun author(item: String, feed: String = "\"x\": 1") = parse(
            "application/feed+json",
            """{"version": "https://jsonfeed.org/version/1.1", "title": "T", $feed, "items": [{"id": "1", "url": "https://example.org/1", "content_text": "Text", $item}]}""",
        ).let { Article().updateFromParsedEntry(it.items!!.single(), "1", it, 1).author }
        assertEquals("Ada, Grace", author(""""authors": [{"name": "Ada"}, {"name": " Grace "}, {"url": "https://example.org"}]"""))
        assertEquals("Ada", author(""""author": {"name": "Ada"}"""))
        assertEquals("the feed's own, when the article names none", "The desk", author("\"y\": 1", """"authors": [{"name": "The desk"}]"""))
        assertNull(author(""""authors": {"name": "Ada"}"""))
        assertNull(author(""""authors": "Ada""""))
    }

    @Test
    fun `a save with an address that isn't one keeps the address and saves the rest`() {
        feed(1)
        val failed = mutableListOf<Throwable>()
        val before = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { _, e -> failed += e }
        try {
            for ((n, typed) in listOf("feed:https//example.org", "example.org:feed", "").withIndex()) {
                val model = SourceEditViewModel()
                model.setFeedId(1)
                model.updateFeed(SourceEditViewState(title = "Name $n", url = typed))
                waitFor("the save of '$typed'") { strings("SELECT title FROM Feeds") == listOf("Name $n") }
                assertEquals(listOf("https://example.org/1"), strings("SELECT url FROM Feeds"))
            }
        } finally {
            Thread.setDefaultUncaughtExceptionHandler(before)
        }
        assertEquals(emptyList<Throwable>(), failed)
    }

    @Test
    fun `Edit source says so and stays open`() {
        feed(1)
        var closed = false
        show { SourceEditPage(feedId = 1) { closed = true } }
        compose.waitUntil(5_000) { compose.waitForIdle(); "https://example.org/1" in editable() }
        compose.onNode(hasText("https://example.org/1")).performTextReplacement("example.org:feed")
        compose.onNodeWithText(s(R.string.action_save)).performClick()
        waitForText(s(R.string.source_address_invalid))
        assertFalse(closed)
        assertEquals(listOf("https://example.org/1"), strings("SELECT url FROM Feeds"))

        compose.onNode(hasText("example.org:feed")).performTextReplacement("feed://example.org/new")
        compose.waitForIdle()
        assertFalse("the note goes as soon as the address is changed", s(R.string.source_address_invalid) in texts())
        compose.onNodeWithText(s(R.string.action_save)).performClick()
        compose.waitUntil(5_000) { closed }
        waitFor("the save") { strings("SELECT url FROM Feeds") == listOf("https://example.org/new") }
        closePages()
    }

    /** What stands in the fields that can be typed in. */
    private fun editable(): List<String> = compose.onAllNodes(
        androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.EditableText)
    ).fetchSemanticsNodes().map { it.config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text }

    @Test
    fun `Add source says so at once`() {
        show { SourceAddPage(query = "example.org:feed") }
        waitForText(s(R.string.source_address_invalid))
        assertTrue(context.getString(R.string.failed_to_parse, "example.org:feed") in texts())
        closePages()
    }
}
