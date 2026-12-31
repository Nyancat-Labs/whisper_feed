package com.saulhdev.feeder

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.performScrollToIndex
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.manager.glance.GlancePlace
import com.saulhdev.feeder.manager.glance.WeatherRepository
import com.saulhdev.feeder.ui.pages.ArticlePage
import com.saulhdev.feeder.utils.ImageCandidates
import com.saulhdev.feeder.utils.ReaderBody
import com.saulhdev.feeder.utils.blobFile
import com.saulhdev.feeder.utils.blobFullFile
import com.saulhdev.feeder.utils.orphanArticleFiles
import com.saulhdev.feeder.utils.readerBody
import com.saulhdev.feeder.utils.readerBodyText
import com.saulhdev.feeder.utils.storedArticle
import com.saulhdev.feeder.utils.writeBlob
import com.saulhdev.feeder.utils.writeBlobFull
import com.saulhdev.feeder.viewmodels.ArticleViewModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException

/**
 * Szept 999: an article whose stored file was cut off, a table cell with
 * colspan 0, a picture list with odd sizes and a forecast without a
 * temperature each crashed Whisper, the first two every time the article was
 * opened.
 */
class OddContentTest : WithPages() {
    private var web: FakeWeb? = null
    private val dir get() = context.filesDir
    private val model by lazy { ArticleViewModel(get(), get()) }

    @After
    fun closeWeb() {
        web?.close()
    }

    private fun stored(link: String? = null, summary: String? = "<p>What the feed sent.</p>", full: String? = null) {
        feed(1)
        article("a", title = "Headline", link = link)
        summary?.let { writeBlob("a", dir, it) }
        full?.let { writeBlobFull("a", dir, it) }
    }

    private fun cutOff(file: File) = file.readBytes().let { file.writeBytes(it.copyOf(it.size / 2)) }

    private val longText = "<p>" + (1..4000).joinToString(" ") { "word${it * 7919 % 10007}" } + "</p>"

    private fun waitUntilShown(text: String) = compose.waitUntil(5_000) { compose.waitForIdle(); texts().any { text in it } }

    private fun openPage() = show { ArticlePage("a", model) {} }

    // --- the stored file ----------------------------------------------------------

    @Test
    fun `an article whose full text was cut off shows what the feed sent, and is fetched again`() {
        var asked = 0
        web = FakeWeb {
            asked++
            Answer(200, "<html><body><article><h1>Headline</h1>" + (1..12).joinToString("") { n -> "<p>Fetched paragraph $n, long enough to be taken for the article itself, with commas, and more words.</p>" } + "</article></body></html>", mapOf("Content-Type" to "text/html"))
        }
        stored(link = "https://203.0.113.1/a", full = longText)
        cutOff(blobFullFile("a", dir))
        openPage()
        waitUntilShown("Fetched paragraph 1")
        assertEquals("fetched once", 1, asked)
        assertTrue(blobFullFile("a", dir).isFile)
    }

    @Test
    fun `cut off with no network, it shows what the feed sent and is asked for once`() {
        var asked = 0
        web = FakeWeb { asked++; Answer(503) }
        stored(link = "https://203.0.113.1/a", full = longText)
        cutOff(blobFullFile("a", dir))
        openPage()
        waitUntilShown("What the feed sent.")
        compose.waitUntil(5_000) { compose.waitForIdle(); model.fullText.value.state == ArticleViewModel.FullText.Failed }
        assertEquals(1, asked)
        assertTrue("What the feed sent." in texts())
    }

    @Test
    fun `a full text with nothing left in it is fetched again, a short one stays`() {
        fun read(full: String, sent: String?): String {
            blobFile("b", dir).delete()
            sent?.let { writeBlob("b", dir, it) }
            writeBlobFull("b", dir, full)
            return storedArticle("b", dir, full = true) { readerBody(it, "https://example.org/b") }!!.body.text()
        }
        val empty = "<div><div></div><hr><div></div><hr></div>"
        for ((sent, shown) in listOf("<p>What the feed sent.</p>" to "What the feed sent.", "" to "", null to "")) {
            assertEquals(shown, read(empty, sent))
            assertFalse("thrown away, whatever the feed sent", blobFullFile("b", dir).isFile)
        }
        // The feed's line and its photo's long caption are more text than the page's one sentence.
        val feed = "<p>A line.</p><figure><img src=\"https://example.org/a.jpg\"><figcaption>${"A long caption. ".repeat(20)}</figcaption></figure>"
        for ((page, shown) in listOf("<p>The one sentence the site gives.</p>" to "The one sentence the site gives.", "<img src=\"https://example.org/a.jpg\"><img src=\"https://example.org/b.jpg\">" to "")) {
            assertEquals(shown, read(page, feed))
            assertTrue("kept", blobFullFile("b", dir).isFile)
        }
        // Only a photo, which goes on top: the page's own, or the card's in its place.
        writeBlobFull("b", dir, "<img src=\"https://example.org/a.jpg\" width=\"900\" height=\"600\">")
        for (card in listOf(null, "https://example.org/other.jpg")) {
            storedArticle("b", dir, full = true) { readerBody(it, "https://example.org/b", leadImageUrl = card) }
            assertTrue("a photo is something", blobFullFile("b", dir).isFile)
        }
    }

    @Test
    fun `an empty or cut off file of what the feed sent is thrown away, not a crash`() {
        for (damage in listOf<(File) -> Unit>({ it.writeBytes(ByteArray(0)) }, ::cutOff, { it.writeText("no gzip") })) {
            writeBlob("b", dir, longText)
            damage(blobFile("b", dir))
            assertNull(storedArticle("b", dir, full = true) { readerBody(it, "") })
            assertFalse(blobFile("b", dir).isFile)
        }
        writeBlob("b", dir, "<p>Fine</p>")
        assertNull("not a damaged file", storedArticle("b", dir, full = false) { error("some other fault") })
        assertTrue("so it is kept", blobFile("b", dir).isFile)
    }

    @Test
    fun `an article with nothing stored says so, and one that is gone too`() {
        stored(summary = null)
        openPage()
        waitForText(s(R.string.article_not_found))
        assertTrue("Headline" in texts())
        assertEquals(1, texts().count { it == s(R.string.article_not_found) })
    }

    @Test
    fun `an article that isn't there says so`() {
        show { ArticlePage("gone", model) {} }
        waitForText(s(R.string.article_not_found))
        assertEquals(1, texts().count { it == s(R.string.article_not_found) })
    }

    @Test
    fun `a write that fails leaves the file that was there, and no other`() {
        writeBlob("c", dir, "first")
        val before = dir.list().orEmpty().toSet()
        // A folder in its place can't be replaced by a file.
        val taken = blobFullFile("c", dir).apply { mkdirs(); File(this, "x").writeText("x") }
        assertNotNull(runCatching { writeBlobFull("c", dir, "second") }.exceptionOrNull() as? IOException)
        assertEquals(before + taken.name, dir.list().orEmpty().toSet())
        taken.deleteRecursively()
        val hour = 3_600_000L
        val left = File.createTempFile("c.txt.gz", ".part", dir)
        assertEquals(
            "one left half written goes, though its article is here",
            listOf(left.name),
            orphanArticleFiles(listOf(left.name to 0L, "c.txt.gz" to 0L), setOf("c"), nowMs = 2 * hour, minAgeMs = hour),
        )
        assertEquals(emptyList<String>(), orphanArticleFiles(listOf(left.name to 0L), setOf("c"), nowMs = hour / 2, minAgeMs = hour))
        left.delete()
    }

    // --- read once ------------------------------------------------------------------

    @Test
    fun `the text isn't read again when the reading time is saved`() {
        stored()
        openPage()
        waitUntilShown("What the feed sent.")
        writeBlob("a", dir, "<p>Another text.</p>")
        runBlocking { get<ArticleRepository>().addReading("a", 5_000) }
        val minutes = { strings("SELECT readMs FROM Article") }
        waitFor("the reading time") { minutes().single() != "0" }
        repeat(20) { compose.waitForIdle(); Thread.sleep(20) }
        assertTrue("What the feed sent." in texts())
    }

    @Test
    fun `a full text left ready by another article says nothing of this one`() {
        stored(link = "https://203.0.113.1/a")
        web = FakeWeb { Answer(503) }
        writeBlobFull("other", dir, "<p>Other.</p>")
        model.loadFullText("other", "https://203.0.113.1/other", dir)
        assertEquals(ArticleViewModel.FullText.Ready, model.fullText.value.state)
        openPage()
        waitUntilShown("What the feed sent.")
    }

    @Test
    fun `turning the phone keeps the place in the article`() {
        stored(link = "https://203.0.113.1/a", full = (1..80).joinToString("") { "<pre>Paragraph $it.</pre>" })
        val turning = StateRestorationTester(compose)
        turning.setContent { App { ArticlePage("a", model) {} } }
        waitForText("Paragraph 1.")
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(50)
        compose.waitForIdle()
        fun top() = texts().first { it.startsWith("Paragraph ") }
        val place = top()
        assertEquals("Paragraph 50.", place)
        turning.emulateSavedInstanceStateRestore()
        waitUntilShown("Paragraph ")
        assertEquals(place, top())
    }

    // --- the content ------------------------------------------------------------------

    private fun body(html: String): ReaderBody = html.byteInputStream().use { readerBody(it, "https://example.org/story") }

    private fun showBody(html: String) = show {
        LazyColumn { readerBodyText(body(html), "https://example.org/story", R.drawable.placeholder_image_article_day) { } }
    }

    @Test
    fun `a table cell with an odd colspan is one column wide`() {
        showBody("<p>Before.</p>" + listOf("0", "-2", "", "x", "99999999999", "5000").joinToString("") {
            "<table><tr><td colspan=\"$it\">Span $it</td><td>Two</td></tr></table>"
        } + "<p>After.</p>")
        assertTrue(texts().containsAll(listOf("Before.", "Span 0", "Span -2", "After.")))
    }

    @Test
    fun `a picture list with odd sizes is no crash, and the fitting one is chosen`() {
        for (odd in listOf("640W", "w", "1X", "x", "NaNw", "-3x", "1e2w", "abcw", "640")) {
            val picture = ImageCandidates("https://example.org/", "a.jpg $odd, b.jpg 400w", "https://example.org/src.jpg")
            val best = picture.getBestImageForMaxSize(maxWidth = 400, pixelDensity = 1f)
            assertEquals(odd, if (odd == "1X") "https://example.org/a.jpg" else "https://example.org/b.jpg", best)
            picture.largestUrl()
        }
        val only = ImageCandidates("https://example.org/", "a.jpg w", "https://example.org/src.jpg")
        assertEquals("https://example.org/src.jpg", only.getBestImageForMaxSize(400, 1f))
        showBody("<img src=\"https://example.org/lead.jpg\" width=900 height=500><p>Before.</p><img alt=pic src=\"https://example.org/a.jpg\" width=900 height=300 srcset=\"https://example.org/a.jpg 640W, https://example.org/b.jpg 1280W\"><p>After.</p>")
        assertEquals(listOf("Before.", "After."), texts().map { it.trim() })
    }

    // --- the weather ------------------------------------------------------------------

    @Test
    fun `a forecast without a temperature is no weather, and a place without coordinates no place`() {
        web = FakeWeb {
            val json = if ("search" in it.path) """{"results":[{"name":"Nowhere"},{"name":"Town","latitude":1.5,"longitude":2.5}]}"""
            else """{"utc_offset_seconds":0,"current":{"temperature_2m":null,"weather_code":1},"daily":{}}"""
            Answer(200, json, mapOf("Content-Type" to "application/json"))
        }
        val weather = WeatherRepository()
        assertNull(runBlocking { weather.fetch(GlancePlace("Town", 1.0, 1.0)) })
        assertEquals(listOf("Town"), runBlocking { weather.searchPlaces("Town") }.map { it.name })
    }
}
