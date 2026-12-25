package com.saulhdev.feeder

import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.utils.READ_HIDE
import com.saulhdev.feeder.utils.READ_KEEP
import com.saulhdev.feeder.viewmodels.ArticleListViewModel
import com.saulhdev.feeder.viewmodels.LearnedViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Which articles the feed holds: none is left out because another took its
 * place, its link or the top (Szept 1001).
 */
class FeedHoldsTest : WithAppData() {
    private val articles get() = get<ArticleRepository>()
    private val list by lazy { get<ArticleListViewModel>() }

    @Before
    fun plainFeed() {
        prefs.readVisibility.setValue(READ_KEEP)
        prefs.sortingFilter.setValue("chronological")
        prefs.categoryFilter.setValue(emptySet())
        prefs.removeDuplicates.setValue(true)
    }

    private fun shown(): List<String> = list.articleListState.value.articles.map { it.id }

    private fun waitForFeed(what: String, holds: (List<String>) -> Boolean) = waitFor(what) { holds(shown()) }

    /** [count] articles of source 1 above everything the test adds itself. */
    private fun newest(count: Int, readAt: Long = 0) = db.runInTransaction {
        repeat(count) { article("n$it", readAt = readAt, at = 100_000L + it) }
    }

    private val unread = (0 until 20).map { "u$it" }

    private fun unreadBelow() = unread.forEachIndexed { n, id -> article(id, at = 5_000L + n) }

    @Test
    fun `with read articles hidden, the unread ones below 500 read ones are there`() {
        feed(1, tag = "Tech")
        newest(500, readAt = 5)
        unreadBelow()
        prefs.readVisibility.setValue(READ_HIDE)
        waitForFeed("all twenty in All") { it.sorted() == unread.sorted() }
        prefs.categoryFilter.setValue(setOf("Tech"))
        waitForFeed("the chip's list") { list.articleListState.value.loaded && it.sorted() == unread.sorted() }
        prefs.categoryFilter.setValue(emptySet())
        prefs.sortingFilter.setValue("source")
        waitForFeed("sorted by source") { list.articleListState.value.loaded && it.sorted() == unread.sorted() }
    }

    @Test
    fun `articles read on the server first take no places either`() {
        feed(1)
        newest(500, readAt = 5)
        sql("UPDATE Article SET readOnServerFirst = 1")
        unreadBelow()
        waitForFeed("all twenty") { it.sorted() == unread.sorted() }
    }

    @Test
    fun `sorted by source, each source's newest unread ones are there`() {
        feed(1); feed(2)
        newest(500)
        repeat(10) { article("r$it", feedId = 2, readAt = 5, at = 2_000L + it) }
        article("older", feedId = 2, at = 1_000)
        prefs.readVisibility.setValue(READ_HIDE)
        prefs.sortingFilter.setValue("source")
        waitForFeed("the quiet source") { it.size == 501 && "older" in it }
    }

    @Test
    fun `a pinned article stays at the top however many come after it`() {
        feed(1); feed(2)
        sql("UPDATE Feeds SET showInAll = 0 WHERE id = 2")
        newest(500)
        article("pinned", pinned = 1, readAt = 5, at = 10)
        article("elsewhere", feedId = 2, pinned = 1, at = 20)
        waitForFeed("the pinned one first") { it.size == 501 && it.first() == "pinned" }
        // Not from a source kept out of All.
        assertTrue("elsewhere" !in shown())
        prefs.readVisibility.setValue(READ_HIDE)
        waitForFeed("still first") { it.size == 501 && it.first() == "pinned" }
    }

    /** Two sources with the same story at the same address. */
    private fun twoCopies(first: Long = 2_000, second: Long = 2_000) {
        feed(1); feed(2)
        article("a", feedId = 1, at = first, link = "https://example.org/story")
        article("b", feedId = 2, at = second, link = "https://example.org/story")
        article("other", feedId = 1, at = 1_000, link = "https://example.org/other")
    }

    @Test
    fun `reading a story doesn't bring up its copy from another source`() {
        for (hidden in listOf(READ_HIDE, READ_KEEP)) {
            sql("DELETE FROM Feeds")
            twoCopies()
            prefs.readVisibility.setValue(hidden)
            waitForFeed("one of the two") { it.size == 2 && "other" in it }
            val read = shown().first { it != "other" }
            runBlocking { articles.markRead(read) }
            waitFor("read") { list.articleListState.value.articles.any { it.id == read && it.article.readAt != 0L } }
            assertEquals(listOf(read, "other"), shown())
            articles.letReadGo()
            if (hidden == READ_HIDE) waitForFeed("gone") { read !in it }
            assertEquals(if (hidden == READ_HIDE) listOf("other") else listOf(read, "other"), shown())
        }
    }

    @Test
    fun `a story turned down doesn't come back as its copy`() {
        twoCopies()
        waitForFeed("one of the two") { it.size == 2 && "other" in it }
        val refused = shown().first { it != "other" }
        runBlocking { articles.hideArticle(refused, if (refused == "a") 1 else 2) }
        waitForFeed("refused") { refused !in it }
        assertEquals(listOf("other"), shown())
    }

    @Test
    fun `a pinned story stays when another source brings a newer copy`() {
        twoCopies(first = 1_500, second = 3_000)
        sql("UPDATE Article SET pinned = 1 WHERE uuid = 'a'")
        waitForFeed("the pinned copy, once") { it == listOf("a", "other") }
    }

    @Test
    fun `articles without a link are nobody's copy`() {
        feed(1); feed(2)
        article("none", feedId = 1, at = 4_000)
        article("none too", feedId = 2, at = 3_000)
        article("empty", feedId = 1, at = 2_000, link = "")
        article("empty too", feedId = 2, at = 1_000, link = "")
        waitForFeed("all four") { it.sorted() == listOf("empty", "empty too", "none", "none too") }
    }

    @Test
    fun `the episodes of a podcast that all link to its page are all there`() {
        feed(1); feed(2)
        for (n in 1..4) article("e$n", at = 1_000L * n, link = "https://example.org/show")
        // The same show, by another address.
        article("again", title = "Title e4", feedId = 2, at = 500, link = "https://example.org/show")
        waitForFeed("four episodes") { it == listOf("e4", "e3", "e2", "e1") }
        prefs.readVisibility.setValue(READ_HIDE)
        waitForFeed("still four") { it.size == 4 }
        runBlocking { articles.markRead("e4") }
        articles.letReadGo()
        waitForFeed("the other three") { it == listOf("e3", "e2", "e1") }
    }

    @Test
    fun `a story sent again under a new headline is there once, and gone once read`() {
        feed(1)
        for (n in 1..3) article("s$n", at = 1_000L * n, link = "https://example.org/story?from=rss")
        sql("UPDATE Article SET guid = 'https://example.org/story#' || substr(uuid, 2)")
        article("other", at = 10, link = "https://example.org/other")
        waitForFeed("the newest") { it == listOf("s3", "other") }
        prefs.readVisibility.setValue(READ_HIDE)
        runBlocking { articles.markRead("s3") }
        articles.letReadGo()
        waitForFeed("read") { "s3" !in it }
        assertEquals(listOf("other"), shown())
    }

    @Test
    fun `Forget everything shows the hidden sources again, as it says`() {
        feed(1); feed(2, enabled = 0); feed(3); feed(4)
        sql("UPDATE Feeds SET showInAll = 0 WHERE id = 3")
        sql("UPDATE Feeds SET isEnabled = 0, removedAt = 5 WHERE id = 4")
        val learned = get<LearnedViewModel>()
        waitFor("the page") { learned.sources.value.size == 3 }
        assertEquals(setOf(2L, 3L), learned.sources.value.filter { it.hidden }.map { it.id }.toSet())
        learned.resetAll()
        waitFor("shown again") { strings("SELECT id FROM Feeds WHERE isEnabled = 1 AND showInAll = 1 ORDER BY id") == listOf("1", "2", "3") }
        // One that was removed stays removed.
        assertEquals(listOf("0"), strings("SELECT isEnabled FROM Feeds WHERE id = 4"))
    }

    @Test
    fun `one hidden source is shown again from the same page`() {
        feed(1); feed(2, enabled = 0); feed(3)
        sql("UPDATE Feeds SET showInAll = 0 WHERE id = 3")
        val learned = get<LearnedViewModel>()
        learned.unhide(3)
        waitFor("3 in All") { strings("SELECT id FROM Feeds WHERE showInAll = 1 ORDER BY id") == listOf("1", "2", "3") }
        assertEquals(listOf("2"), strings("SELECT id FROM Feeds WHERE isEnabled = 0"))
    }
}
