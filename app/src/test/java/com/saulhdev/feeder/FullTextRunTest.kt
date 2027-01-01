package com.saulhdev.feeder

import android.app.Application
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import com.saulhdev.feeder.manager.models.FullTextWorker
import com.saulhdev.feeder.utils.FullTextAttempts
import com.saulhdev.feeder.utils.blobFullFailedFile
import com.saulhdev.feeder.utils.blobFullFile
import com.saulhdev.feeder.utils.blobFullInputStream
import com.saulhdev.feeder.utils.writeBlob
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The download of whole articles ahead of reading them, from sites that answer (Szept 1010). */
class FullTextRunTest : WithSites() {
    private val now = System.currentTimeMillis()

    @Before
    fun allowed() {
        connected(true)
        prefs.fullTextForAllFeeds.setValue(true)
        prefs.fullTextOnMobile.setValue(true)
        blobFullFile("a1", context.filesDir).parentFile?.listFiles().orEmpty().forEach { it.delete() }
    }

    /** An article of each of [count] sites, the newest first. */
    private fun articles(count: Int) = repeat(count) {
        val n = it + 1
        siteFeed(n.toLong())
        article("a$n", feedId = n.toLong(), at = now - n * 60_000L, link = "https://203.0.113.$n/a")
    }

    private fun worker() = TestListenableWorkerBuilder<FullTextWorker>(context as Application).build().also {
        // The app's own client was made for the life of the process, before these sites were there.
        FullTextWorker::class.java.getDeclaredField("okHttpClient").apply { isAccessible = true }.set(it, OkHttpClient())
    }

    private val page = Answer(
        200,
        "<html><head><title>A story</title></head><body><article><h1>A story</h1>" +
                (1..12).joinToString("") { "<p>${"Every word of it, one after another, until the end. ".repeat(8)}</p>" } +
                "</article></body></html>",
        mapOf("Content-Type" to "text/html"),
    )

    private fun counted() = strings("SELECT COUNT(*) FROM Article WHERE readingMinutes > 0").single().toInt()

    /** Each one had the whole feed loaded again, fifty times in one download. */
    @Test
    fun `reading times are written down ten at a time`() {
        articles(25)
        val seen = mutableListOf<Int>()
        sites { synchronized(seen) { seen += counted() }; page }
        assertEquals(ListenableWorker.Result.success(), runBlocking { worker().doWork() })
        assertEquals(25, seen.size)
        assertEquals(listOf(0, 10, 20), seen.distinct())
        assertEquals(25, counted())
    }

    @Test
    fun `a download that is stopped keeps the reading times it has`() {
        articles(12)
        var job: Job? = null
        var asked = 0
        sites { if (++asked == 5) job!!.cancel(); page }
        val worker = worker()
        job = CoroutineScope(Dispatchers.IO).launch(start = kotlinx.coroutines.CoroutineStart.LAZY) { worker.doWork() }
        runBlocking { job.join() }
        assertEquals(5, asked)
        assertTrue("${counted()}", counted() in 4..5)
        assertEquals(counted(), (1..12).count { blobFullFile("a$it", context.filesDir).isFile })
    }

    /**
     * Hacker News links to many. Each was stored as the article's text, in
     * signs nobody can read, and one refused is the site's answer: five of
     * them in a row are no sign of a phone without a connection.
     */
    @Test
    fun `a PDF is not taken for an article, nor for a site that does not answer`() {
        articles(8)
        val pdf = "%PDF-1.7\n1 0 obj << /Type /Catalog >> endobj\n" + "stream x\u0001\u0002 of signs ".repeat(400)
        val web = sites {
            if (it.source == 8L) page
            else Answer(200, pdf, mapOf("Content-Type" to if (it.source % 2 == 0L) "application/pdf" else "application/octet-stream"))
        }
        assertEquals(ListenableWorker.Result.success(), runBlocking { worker().doWork() })
        assertEquals(8, web.asked.size)
        assertEquals(listOf(8), (1..8).filter { blobFullFile("a$it", context.filesDir).isFile })
        for (n in 1..7) assertEquals(
            "a$n is not asked for again", true,
            FullTextAttempts.decode(blobFullFailedFile("a$n", context.filesDir).readText())?.permanent,
        )
    }

    /**
     * Szept 1147: the Irish Independent's page for a reader without a
     * subscription, as it comes: one paragraph, and further down its podcasts,
     * each a link around a picture, a heading and a long description.
     */
    @Test
    fun `a page with one free paragraph is not read as the site's list of podcasts`() {
        articles(4)
        // The third has a picture and no text in its feed, as some of them do.
        writeBlob("a3", context.filesDir, "<img src=\"https://203.0.113.3/lead.jpg\">")
        for (n in listOf(1, 2, 4)) writeBlob("a$n", context.filesDir, "<p>As the commuter belt expands, counties that were cheaper have found they are not immune.</p>")
        val cards = (1..8).joinToString("<hr>") {
            "<div class=\"grid-item\"><article class=\"wrapper\"><a href=\"https://203.0.113.1/podcast/$it\"><figure><img src=\"https://203.0.113.1/$it.jpg\">" +
                    "<div><span>Money Talks</span><div><h3>Episode $it, about money</h3><p>${"In this one, the host talks with a guest about money, and what to do with it. ".repeat(6)}</p>" +
                    "<span>29:13</span></div></div></figure></a></article></div>"
        }
        val paywalled = "<html><head><title>What it can buy</title></head><body><main><div class=\"layout\"><h1>What it can buy</h1>" +
                "<figure><img src=\"https://203.0.113.1/house.jpg\"></figure><div class=\"text\"><section><p>The price of housing goes on rising, with many counties now beyond the reach of the average buyer.</p></section></div></div>" +
                "<section class=\"grid\"><h2>Latest Podcasts</h2><div class=\"list\">$cards</div></section></main></body></html>"
        // Links too, nearly all of it, but the reader's to have: a few words each, in a list.
        val roundup = "<html><head><title>The week</title></head><body><article><h1>The week</h1><p>What we read this week, in no order at all, and gladly.</p><ul>" +
                (1..30).joinToString("") { "<li><a href=\"https://example.org/$it\">A story worth reading, number $it, from somewhere else, on a thing that matters</a></li>" } +
                "</ul><p>That was the week, and there will be another one after it.</p></article></body></html>"
        val onlyCards = "<html><head><title>Nothing here</title></head><body><main><section class=\"grid\"><div class=\"list\">$cards</div></section></main></body></html>"
        val pages = mapOf(1L to paywalled, 2L to roundup, 3L to paywalled, 4L to onlyCards)
        sites { Answer(200, pages.getValue(it.source), mapOf("Content-Type" to "text/html")) }
        assertEquals(ListenableWorker.Result.success(), runBlocking { worker().doWork() })
        for (n in listOf(1, 3)) {
            val text = blobFullInputStream("a$n", context.filesDir).bufferedReader().use { it.readText() }
            assertTrue("a$n has the free paragraph", "beyond the reach of the average buyer" in text)
            assertFalse("a$n has no podcasts", "Money Talks" in text)
        }
        assertTrue(blobFullFile("a2", context.filesDir).isFile)
        assertFalse("nothing but cards: the feed's own text stays", blobFullFile("a4", context.filesDir).isFile)
        assertTrue("and that page is not asked for again", blobFullFailedFile("a4", context.filesDir).isFile)
    }

    private val html = mapOf("Content-Type" to "text/html")
    private fun stored(id: String) = blobFullInputStream(id, context.filesDir).bufferedReader().use { it.readText() }

    /** Szept 1152: one long podcast card, of which extraction takes the inside and leaves the link. */
    @Test
    fun `the inside of one card, without its link, is not the article`() {
        articles(1)
        writeBlob("a1", context.filesDir, "<p>A young woman lost her footing and was carried away.</p>")
        // Its nesting and class names are the site's: they decide what extraction picks.
        fun card(title: String, times: Int) = "<div class=\"teaser-grid-item\"><article class=\"teaser-wrapper\"><a class=\"default-teaser__link\" href=\"https://203.0.113.1/podcast\">" +
                "<div class=\"default-teaser__image\"><figure><img src=\"https://203.0.113.1/p.jpg\"></figure></div><div class=\"default-teaser__content-wrapper\"><div class=\"default-teaser__taxonomy\"><span>Daily</span></div>" +
                "<div class=\"default-teaser__content\"><div class=\"teaser-content\"><div class=\"teaser-content__title-wrapper\"><h3>$title</h3></div>" +
                "<p class=\"teaser-content__introduction\">${"Long before it was the holiday we know, people marked the darkest days of winter with feasts, gatherings and traditions. ".repeat(times)}</p>" +
                "<div class=\"teaser-content__meta\"><span>31:07</span></div></div></div></div></a></article></div>"
        val card = card("Ghosts, religion, feasts and fasting", 9) + "<hr>" + card("Another", 1) + "<hr>" + card("A third", 1)
        sites {
            Answer(
                200,
                "<html><head><title>Grief</title></head><body><main><div><h1>Grief</h1><div><section><p>The family and friends of a young woman who died in the floods are grieving.</p></section></div></div>" +
                        "<section><h2>The podcast</h2><div>$card</div></section></main></body></html>",
                html,
            )
        }
        assertEquals(ListenableWorker.Result.success(), runBlocking { worker().doWork() })
        assertTrue(stored("a1"), "who died in the floods" in stored("a1"))
        assertFalse("darkest days of winter" in stored("a1"))
    }

    /** Szept 1153: a feed that sends a picture alone, and a page whose text comes without one. */
    @Test
    fun `an article's text is taken without a picture, a comic's footer is not`() {
        articles(2)
        for (n in 1..2) writeBlob("a$n", context.filesDir, "<img src=\"https://203.0.113.$n/lead.jpg\">")
        val words = "<p>${"He is ready to give the young player more time on the pitch this season. ".repeat(4)}</p>".repeat(5)
        val comic = "<html><head><title>Comic</title></head><body><div><p>This comic is best viewed with an old browser, on a small screen, at some distance.</p></div></body></html>"
        val story = "<html><head><title>Football</title><meta property=\"og:type\" content=\"article\"/></head><body><article><h1>Football</h1>$words</article></body></html>"
        sites { Answer(200, if (it.source == 1L) story else comic, html) }
        assertEquals(ListenableWorker.Result.success(), runBlocking { worker().doWork() })
        assertTrue("more time on the pitch" in stored("a1"))
        assertTrue("the feed's picture is kept with it", "lead.jpg" in stored("a1"))
        assertFalse("the comic stays", blobFullFile("a2", context.filesDir).isFile)
    }

    /** Szept 1154: what 414 pages of 300 feeds showed; Globes gave its menu, a broker's site its interviews. */
    @Test
    fun `another part of the page is changed for the one marked as the article`() {
        articles(1)
        writeBlob("a1", context.filesDir, "<p>The bank is to be bought by a credit card company.</p>")
        val story = "<p>Isracard is buying the digital bank from its founder.</p>" + (1..6).joinToString("") { "<p>The sale, part $it, still needs the regulator.</p>" }
        val interviews = (1..12).joinToString("") { "<p>${"Our guest explains how brokers use new technology, and what clients expect from it. ".repeat(5)}</p>" }
        sites {
            Answer(
                200,
                "<html><head><title>Isracard buying One Zero Bank</title><meta property=\"og:description\" content=\"The credit card company takes over the digital bank from its founder\"></head>" +
                        "<body><article><h1>Isracard buying One Zero Bank</h1>$story</article><div class=\"content\">$interviews</div></body></html>",
                html,
            )
        }
        assertEquals(ListenableWorker.Result.success(), runBlocking { worker().doWork() })
        assertTrue(stored("a1"), "still needs the regulator" in stored("a1"))
        assertFalse("Our guest explains" in stored("a1"))
    }

    /** Le Monde's answer to a reader it takes for a robot, stored over the feed's own summary. */
    @Test
    fun `a notice in place of the page is not the article, and Japanese is not judged by its words`() {
        articles(4)
        writeBlob("a1", context.filesDir, "<p>During an emergency meeting the council heard both sides about the strikes.</p>")
        writeBlob("a2", context.filesDir, "<p>\u6771\u4eac\u3067\u5927\u96ea\u3001\u96fb\u8eca\u304c\u6b62\u307e\u308b\u3002</p>")
        val notice = "<html><head><title>Client Challenge</title></head><body><div><p>${"JavaScript is disabled in your browser. Please enable JavaScript to proceed. ".repeat(4)}</p></div></body></html>"
        val japanese = "<html><head><title>\u6771\u4eac\u3067\u5927\u96ea</title></head><body><article>" +
                "<p>${"\u4eca\u671d\u306e\u96ea\u3067\u591a\u304f\u306e\u4eba\u304c\u99c5\u3067\u5f85\u3063\u305f\u3002".repeat(20)}</p></article></body></html>"
        // Golem's and iDNES's, longer than many an article; and an article about cookies, which is one.
        writeBlob("a3", context.filesDir, "<p>Windows keeps a history of every file, and hardly anybody knows about the feature.</p>")
        writeBlob("a4", context.filesDir, "<p>Browsers will soon refuse third-party cookies, and publishers are worried.</p>")
        val consent = "<html><head><title>Consent</title></head><body><div><p>${"Accept cookies and visit us as usual with advertising and tracking, or subscribe instead. ".repeat(40)}</p></div></body></html>"
        val aboutCookies = "<html><head><title>Browsers refuse third-party cookies</title></head><body><article>" +
                "<p>${"Publishers are worried, because browsers will soon refuse third-party cookies. ".repeat(20)}</p></article></body></html>"
        val pages = mapOf(1L to notice, 2L to japanese, 3L to consent, 4L to aboutCookies)
        sites { Answer(200, pages.getValue(it.source), mapOf("Content-Type" to "text/html; charset=utf-8")) }
        assertEquals(ListenableWorker.Result.success(), runBlocking { worker().doWork() })
        assertFalse(runCatching { stored("a1") }.toString(), blobFullFile("a1", context.filesDir).isFile)
        assertTrue(blobFullFile("a2", context.filesDir).isFile)
        assertFalse(runCatching { stored("a3").take(400) }.toString(), blobFullFile("a3", context.filesDir).isFile)
        assertTrue(blobFullFile("a4", context.filesDir).isFile)
    }

    // iDNES asks in Czech and never says "cookie"; The Oatmeal's comics are pictures alone (Szept 1182).
    @Test
    fun `a request for consent in another language is no article, and a comic keeps its pictures`() {
        articles(2)
        writeBlob("a1", context.filesDir, "<p>Sydney celebrated the new year with fireworks above the harbour bridge tonight.</p>")
        writeBlob("a2", context.filesDir, "<p>Who did it?</p>")
        val asks = "<html><head><title>Sydney celebrates the new year with fireworks</title></head><body><div>" +
                "<p>${"V\u00e1\u0161 souhlas m\u016f\u017eete kdykoliv odvolat, bez reklamy a bez placen\u00ed. ".repeat(40)}</p></div></body></html>"
        val strip = (1..12).joinToString("<br>") { "<img src=\"https://example.org/comic/$it.png\" alt=\"\">" }
        val comic = "<html><head><title>The therapist is dead</title></head><body><div class=\"ghost\"><img src=\"https://example.org/small.png\"><h1>The therapist is dead</h1>" +
                "<p>Can you figure out who did it, before the last page?</p></div><div><div><p>$strip</p></div></div></body></html>"
        val pages = mapOf(1L to asks, 2L to comic)
        sites { Answer(200, pages.getValue(it.source), mapOf("Content-Type" to "text/html; charset=utf-8")) }
        assertEquals(ListenableWorker.Result.success(), runBlocking { worker().doWork() })
        assertFalse(blobFullFile("a1", context.filesDir).isFile)
        assertTrue(stored("a2"), (1..12).all { "comic/$it.png" in stored("a2") })
    }

    // Business News shows who has no subscription a teaser and its questions and answers; a news page whose
    // longest part is links has its story in the part it names so (Szept 1182).
    @Test
    fun `questions about a subscription are no article, and lists of links give way to the named text`() {
        articles(2)
        writeBlob("a1", context.filesDir, "<p>A disability services provider comes out on top after risky play.</p>")
        writeBlob("a2", context.filesDir, "<p>The harbour bridge closes in January.</p>")
        val sells = "<html><head><title>Workpower pushes for purpose</title></head><body><div>" +
                "<p>${"Yes. Corporate subscriptions are available for teams, and you can cancel your subscription at any time. ".repeat(30)}</p></div></body></html>"
        val links = (1..40).joinToString("") { "<p><a href=\"/n$it\">The harbour bridge closes in January, says report number $it, and so do others</a></p>" }
        val news = "<html><head><title>The harbour bridge closes in January</title></head><body><div><div>$links</div></div>" +
                "<div><div class=\"article-body\"><p>The harbour bridge closes for repairs in January.</p><p>${"Ferries run instead, the city said. ".repeat(8)}</p></div></div></body></html>"
        val pages = mapOf(1L to sells, 2L to news)
        sites { Answer(200, pages.getValue(it.source), mapOf("Content-Type" to "text/html; charset=utf-8")) }
        assertEquals(ListenableWorker.Result.success(), runBlocking { worker().doWork() })
        assertFalse(blobFullFile("a1", context.filesDir).isFile)
        assertTrue(stored("a2"), "Ferries run instead" in stored("a2") && "report number" !in stored("a2"))
    }

    // Every episode of Sawbones links to the show's page, which is about the show; Der Spiegel offers its
    // subscription in the article's place (Szept 1182).
    @Test
    fun `neither a show's page nor an offer takes the place of the feed's text`() {
        articles(2)
        val episode = "Doctor Sydnee talks about the most common Christmas injuries, hospital visits and precautions, " +
                "so that nobody swallows ornaments, burns fingers roasting chestnuts or tumbles from ladders hanging lights this winter season."
        writeBlob("a1", context.filesDir, "<p>$episode</p>")
        writeBlob("a2", context.filesDir, "<p>Gebrochene Knochen hielten ihn kaum vom Eis fern.</p>")
        val show = "<html><head><title>Sawbones: a marital tour of misguided medicine</title><meta property=\"og:type\" content=\"article\"></head><body><div>" +
                "<p>${"Sawbones is a marital tour of misguided medicine, a podcast by a couple. ".repeat(20)}</p></div></body></html>"
        val offer = "<html><head><title>Otto Schneitberger ist tot: Er war Mister DEG</title></head><body><div>" +
                "<p>${"Sie haben bereits ein Digital-Abo? Laufzeit zwölf Wochen, jederzeit online kündigen. ".repeat(25)}</p></div></body></html>"
        val pages = mapOf(1L to show, 2L to offer)
        sites { Answer(200, pages.getValue(it.source), mapOf("Content-Type" to "text/html; charset=utf-8")) }
        assertEquals(ListenableWorker.Result.success(), runBlocking { worker().doWork() })
        assertFalse(blobFullFile("a1", context.filesDir).isFile)
        assertFalse(blobFullFile("a2", context.filesDir).isFile)
    }

    // Every article of Finance Magnates was there twice (Szept 1158).
    @Test
    fun `an article the page carries once for a phone and once for a wide screen is stored once`() {
        articles(1)
        writeBlob("a1", context.filesDir, "<p>A Danish broker says new investors prefer funds.</p>")
        val story = (1..8).joinToString("") {
            "<p>Paragraph $it says that new investors in Denmark, more than ever before, start with funds rather than single shares.</p>"
        }
        val page = "<html><head><title>New investors in Denmark prefer funds to shares</title></head><body><h1>New investors in Denmark prefer funds to shares</h1>" +
                "<article><div class=\"hide-on-mobile\"><div>$story</div></div><div class=\"hide-on-tablet\"><div>$story</div></div></article></body></html>"
        sites { Answer(200, page, mapOf("Content-Type" to "text/html; charset=utf-8")) }
        assertEquals(ListenableWorker.Result.success(), runBlocking { worker().doWork() })
        val text = stored("a1")
        (1..8).forEach { assertEquals(text, 2, text.split("Paragraph $it says").size) }
    }

    @Test
    fun `a short block said twice stays, and a wrapper is no copy of what it holds`() {
        val refrain = "<div><p>And the band played on.</p></div>"
        val verse = "<div><section><p>${"A long verse about the sea and the harbour. ".repeat(20)}</p></section></div>"
        val content = org.jsoup.Jsoup.parseBodyFragment("$refrain$verse$refrain").body()
        val before = content.html()
        com.saulhdev.feeder.manager.models.dropSecondCopies(content)
        assertEquals(before, content.html())
    }

    private val words = "Officials in the harbour town of Exampleton say that the bridge will open again in the spring"

    /** What is stored for a page with [body], whose feed gives [feed]; null when the feed's text is kept. */
    private fun storedOf(body: String, title: String = "The bridge of Exampleton opens again in the spring", feed: String = "$words.", path: String = "/a"): String? {
        siteFeed(1L)
        article("a1", feedId = 1L, at = now, link = "https://203.0.113.1$path")
        writeBlob("a1", context.filesDir, "<p>$feed</p>")
        val page = "<html><head><title>$title</title><meta property=\"og:description\" content=\"$words\"></head><body>$body</body></html>"
        sites { Answer(200, page, mapOf("Content-Type" to "text/html; charset=utf-8")) }
        runBlocking { worker().doWork() }
        return if (blobFullFile("a1", context.filesDir).isFile) stored("a1") else null
    }

    private fun part(n: Int, of: Int, name: String = "text") = "<div class=\"wrap\"><div class=\"space\"><div><div class=\"$name\">" +
            (1..of).joinToString("") { "<p class=\"par\">Part $n, line $it: $words, after the work on it, which took years, is done.</p>" } + "</div></div></div></div>"

    // Fourteen BBC articles of 1,921 had half their text or less (Szept 1182).
    @Test
    fun `a story set in boxes within boxes is stored whole`() {
        val boxes = part(1, 4) + "<div class=\"wrap\"><h2>What next</h2></div>" + part(2, 8) + part(3, 3) + part(4, 13)
        val text = storedOf("<main><article><div class=\"stack\"><h1>The bridge of Exampleton opens again in the spring</h1>$boxes</div></article></main>").orEmpty()
        listOf("Part 1, line 1:", "Part 2, line 8:", "Part 3, line 2:", "Part 4, line 13:").forEach { assertTrue(it, it in text) }
    }

    private fun headed(top: String) = storedOf("<main><article><header><h1>The bridge of Exampleton opens again in the spring</h1>$top</header>" +
            "<div class=\"col\">${part(2, 12)}</div></article></main>").orEmpty()

    // Quanta Magazine and the Cheezburger sites (Szept 1182).
    @Test
    fun `an opening set in the page's header is stored too`() {
        val text = headed(part(1, 3))
        assertTrue(text, "Part 1, line 1:" in text && "Part 2, line 12:" in text)
    }

    @Test
    fun `an opening the page hides is not fetched`() {
        val text = headed("<div style=\"display: none\">${part(1, 3)}</div>")
        assertTrue(text, "Part 1" !in text && "Part 2, line 12:" in text)
    }

    @Test
    fun `the site's next stories are not added to it`() {
        val other = "<section><div><article><h2 class=\"t\">Another story altogether from here</h2></article>${part(9, 3)}</div></section>"
        val h = { it: String -> "<h3 class=\"title\">$it</h3>" }
        val own = part(1, 4) + part(2, 9)
        val stored = storedOf("<main><div><h1>The bridge of Exampleton opens again in the spring</h1>$own</div>$other$other</main>").orEmpty()
        assertTrue(stored, "Part 1, line 1:" in stored && "Part 2, line 9:" in stored && "Part 9" !in stored)
        blobFullFile("a1", context.filesDir).delete()
        val run = "<main><div>${h("The bridge of Exampleton opens again in the spring")}${part(2, 9)}${h("Another story altogether from here")}${part(9, 9)}</div></main>"
        val page = com.saulhdev.feeder.manager.models.Page("<title>The bridge of Exampleton opens again in the spring</title>$run".toByteArray(), Charsets.UTF_8)
        val text = com.saulhdev.feeder.manager.models.readPage(page, "https://example.org/a", "").how
        assertFalse(text, "together" in text)
    }

    @Test
    fun `a link to a site's front page keeps the feed's text`() {
        val feed = (1..4).joinToString(" ") { "$words." }
        assertEquals(null, storedOf("<main><h1>The show</h1>${part(1, 9)}</main>", feed = feed, path = "/"))
        assertTrue(com.saulhdev.feeder.manager.models.isFrontPage("https://example.org"))
        assertFalse(com.saulhdev.feeder.manager.models.isFrontPage("https://example.org/?p=12"))
        assertFalse(com.saulhdev.feeder.manager.models.isFrontPage("https://example.org/a"))
    }

    // Malaysiakini's first two, and PopSugar's two gifts (Szept 1182).
    @Test
    fun `a long paragraph said before goes, two lost in the middle come back`() {
        val long = "<p>$words, which took far longer than anybody in the town had thought when the work on it began.</p>"
        val content = org.jsoup.Jsoup.parseBodyFragment("<div>$long<p>Yes.</p></div><div>$long<p>Yes.</p><p>More.</p></div>").body()
        com.saulhdev.feeder.manager.models.dropSecondCopies(content)
        assertEquals(1, content.text().split("which took far longer").size - 1)
        assertEquals(3, content.text().split("Yes.").size)
        fun gift(n: Int) = "<div class=\"slide\"><div class=\"body\"><p><a href=\"/$n\">Gift number $n with a name</a></p><p>Gift $n: $words, so they say.</p></div></div>"
        val text = storedOf("<main><div><h1>The bridge of Exampleton opens again in the spring</h1>${(1..20).joinToString("") { gift(it) }}</div></main>").orEmpty()
        (1..20).forEach { assertTrue("$it", "Gift $it: " in text) }
    }

    @Test
    fun `sentences in boxes of their own have a space between them`() {
        val content = org.jsoup.Jsoup.parseBodyFragment("<p><span>Poliisi tutkii surmaa.</span><span>56-vuotiaan miehen.</span><span>Teon syy</span><span>tä ei tiedetä. A.</span><span>b</span></p>").body()
        com.saulhdev.feeder.manager.models.spaceSentences(content)
        assertEquals("Poliisi tutkii surmaa. 56-vuotiaan miehen. Teon syytä ei tiedetä. A.b", content.text())
    }

    @Test
    fun `a feed's text escaped once too often is no code`() {
        val html = com.saulhdev.feeder.utils.MarkdownLite::htmlIfMarkdown
        assertEquals("<p>He told <em>Al Example</em> so.</p>", html("&lt;p&gt;He told &lt;em&gt;Al Example&lt;/em&gt; so.&lt;/p&gt;"))
        listOf("Use &lt;p&gt; for a paragraph.", "<p>Write &lt;p&gt;text&lt;/p&gt;</p>", "&lt;p&gt; opens one").forEach { assertEquals(it, html(it)) }
    }
}
