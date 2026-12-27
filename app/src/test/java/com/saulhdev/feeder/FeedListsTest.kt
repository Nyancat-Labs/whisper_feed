package com.saulhdev.feeder

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyChild
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.saulhdev.feeder.ui.pages.ArticleListPage
import com.saulhdev.feeder.utils.READ_DIM
import com.saulhdev.feeder.utils.READ_HIDE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import com.saulhdev.feeder.data.repository.ArticleRepository
import kotlinx.coroutines.runBlocking
import androidx.compose.ui.test.onAllNodesWithText
import org.junit.Test
import org.robolectric.annotation.Config

/**
 * The feed, a search, one source's articles and Saved share a page: each has
 * its own place, its own way out and its own message when empty (Szept 1002).
 * The launcher's page: LauncherPageTest.
 */
class FeedListsTest : WithFeed() {
    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        assertFalse("Back left Whisper", compose.activity.isFinishing)
    }


    @Test
    fun `Back closes a search, then Saved, before it leaves Whisper`() {
        sixty()
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.title_bookmarks)
        wait("Saved") { rows().isNotEmpty() && rows().all { it % 2 == 0 } }
        tapIcon(R.string.action_search)
        assertTrue(searchOpen())
        back()
        assertFalse(searchOpen())
        wait("Saved again") { rows().isNotEmpty() && rows().all { it % 2 == 0 } }
        back()
        wait("the feed again") { 1 in rows() }
        assertFalse(compose.runOnIdle { compose.activity.onBackPressedDispatcher.hasEnabledCallbacks() })
    }

    /** The headlines that can be seen: the list keeps a card ready past each edge. */
    private fun onScreen(): List<Int> = compose.onAllNodesWithText("Headline ", substring = true).fetchSemanticsNodes()
        .filter { !it.boundsInRoot.isEmpty }
        .map { it.config[SemanticsProperties.Text].first { t -> t.text.startsWith("Headline ") }.text.split(' ')[1].toInt() }.sorted()

    /**
     * GitHub #41, Szept 1073: read ones go while the reader is away. Those
     * skipped stay, above. Gives the first one on screen that wasn't read.
     */
    private fun readGoes(layout: String, wholeScreen: Boolean): Int {
        prefs.readVisibility.setValue(READ_HIDE)
        prefs.feedLayout.setValue(layout)
        val articles = get<ArticleRepository>()
        sixty()
        // Enough below, or the end of the list holds the page in place.
        for (n in 61..200) article(
            "a$n", title = "Headline $n ${words[n % 60].reversed()} $n", feedId = 1L + (n * 7) % 30,
            at = now - n * 60_000L, link = "https://example.org/a/$n",
        )
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        scrollTo(40)
        val seen = onScreen()
        val skipped = listOf(seen[0] - 2, seen[0] - 1)
        val unread = if (wholeScreen) seen.last() + 1 else seen[1]
        val read = (1 until unread).toList() - skipped
        runBlocking { read.forEach { articles.markRead("a$it") } }
        waitFor("read") { articles.readHere.value.size == read.size }
        compose.waitForIdle()
        assertEquals("they stay", seen, onScreen())
        articles.letReadGo()
        wait("those read gone") { rows().isNotEmpty() && rows().none { it in read } }
        return unread
    }

    @Test
    fun `with Hide, the page stands on the first unread one once the read ones went`() {
        val unread = readGoes("cards", wholeScreen = false)
        assertEquals(unread, onScreen().first())
        scrollTo(0)
        wait("the skipped ones above") { rows().take(3).last() == unread }
    }

    @Test
    fun `also with all on the screen read`() {
        val unread = readGoes("cards", wholeScreen = true)
        assertEquals(unread, onScreen().first())
    }

    @Test
    fun `and so in Mosaic`() {
        val unread = readGoes("mosaic", wholeScreen = true)
        assertEquals(unread, onScreen().first())
    }

    @Test
    fun `Back from a search clears it`() {
        sixty()
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.action_search)
        type(words[40].substringBefore(' '))
        wait("the one") { rows() == listOf(40) }
        back()
        wait("the feed again") { 1 in rows() }
        tapIcon(R.string.action_search)
        assertEquals("", compose.onNode(hasSetTextAction()).fetchSemanticsNode().config.getOrNull(SemanticsProperties.EditableText)?.text)
    }

    /** Szept 1047: the keyboard came back too, over the results, and took one more Back. */
    @Test
    fun `Back to a search leaves the keyboard down, and a new search has it`() {
        sixty()
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.action_search)
        assertTrue(typing())
        type(words[40].substringBefore(' '))
        wait("the one") { rows() == listOf(40) }
        tapSourceOf(40)
        wait("the source's") { rows() == ofSameSource(40) }
        back()
        wait("the search again") { rows() == listOf(40) && searchOpen() }
        assertFalse(typing())
        back()
        wait("the feed again") { 1 in rows() }
        tapIcon(R.string.action_search)
        assertTrue(typing())
    }

    /** Szept 1059: All was on, out of sight. */
    @Test
    fun `Show all in Saved brings the All chip into sight`() {
        sixty()
        sql("UPDATE Feeds SET tag = 'Category ' || printf('%02d', id)")
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.title_bookmarks)
        wait("Saved") { rows().isNotEmpty() && rows().all { it % 2 == 0 } }
        val chips = compose.onNode(hasScrollToNodeAction() and hasAnyChild(hasText("Category", substring = true)))
        chips.performScrollToNode(hasText("Category 30"))
        assertFalse(all in texts())
        // Scrolled by hand with All on, the row stays where it is.
        compose.waitForIdle()
        assertFalse(all in texts())
        tap("Category 30")
        wait("nothing saved") { rows().isEmpty() && s(R.string.sources_show_all) in texts() }
        tap(s(R.string.sources_show_all))
        wait("all of Saved, and its chip") { allSaved() }
    }

    @Test
    fun `the header is back after a search, however far its results were scrolled`() {
        sixty()
        // In all but the first, or the feed itself passes for the results and
        // they arrive under the swipes, at their top (Szept 1082).
        sql("UPDATE Article SET title = title || ' harbour' WHERE uuid != 'a1'")
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.action_search)
        type("harbour")
        wait("the results") { 2 in rows() && 1 !in rows() }
        repeat(2) { compose.onRoot().performTouchInput { swipeUp() }; compose.waitForIdle() }
        assertFalse("${rows()}", 2 in rows())
        back()
        compose.onNodeWithContentDescription(s(R.string.action_search)).assertIsDisplayed()
    }

    /** Tapped, it opened an empty page. */
    @Test
    fun `in Saved a source that is switched off offers no page of its own`() {
        feed(1); feed(2, enabled = 0)
        article("a", title = "Headline 1", at = now, saved = 1)
        article("b", title = "Headline 2", at = now - 1000, saved = 1, feedId = 2)
        show { ArticleListPage() }
        tapIcon(R.string.title_bookmarks)
        wait("Saved") { rows() == listOf(1, 2) }
        val offered = compose.onAllNodes(SemanticsMatcher("opens a source") {
            it.config.getOrNull(SemanticsActions.OnClick)?.label == s(R.string.focus_on_source)
        }).fetchSemanticsNodes()
        // The icon beside the name opens it too, and has no words.
        val names = offered.flatMap { node -> node.config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } }
        assertTrue("$names", "Source 1" in names && "Source 2" !in names)
    }

    @Test
    fun `the feed and Saved each keep their place`() {
        sixty()
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        scrollTo(40)
        val feed = rows()
        tapIcon(R.string.title_bookmarks)
        wait("Saved, at its newest") { 2 in rows() && rows().all { it % 2 == 0 } }
        scrollTo(20)
        val saved = rows()
        tapIcon(R.string.title_bookmarks)
        wait("the feed, where it was") { rows() == feed }
        tapIcon(R.string.title_bookmarks)
        wait("Saved, where it was") { rows() == saved }
    }

    @Test
    fun `a search shows its best results first and gives the feed its place back`() {
        sixty()
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        scrollTo(40)
        val feed = rows()
        tapIcon(R.string.action_search)
        type("Headline")
        wait("the results from their top") { 1 in rows() }
        scrollTo(30)
        type(" 5")
        wait("the next results from their top") { rows().isNotEmpty() && rows().all { it == 5 || it in 50..59 } && 5 in rows() }
        back()
        wait("the feed, where it was") { rows() == feed }
    }

    @Test
    fun `a search from Saved looks through Saved, and can go on in all articles`() {
        sixty()
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.title_bookmarks)
        wait("Saved") { rows().isNotEmpty() && rows().all { it % 2 == 0 } }
        tapIcon(R.string.action_search)
        type(words[40].substringBefore(' '))
        wait("the saved one") { rows() == listOf(40) }
        back()
        wait("Saved again") { 2 in rows() }
        // One that isn't saved.
        tapIcon(R.string.action_search)
        type(words[41].substringBefore(' '))
        wait("no match") { s(R.string.search_no_results).format(words[41].substringBefore(' ')) in texts() }
        assertFalse(s(R.string.empty_bookmarks) in texts())
        tap(s(R.string.search_all_articles))
        wait("the one") { rows() == listOf(41) }
    }

    /** Above one source, nothing follows a chip (Szept 1012). */
    @Test
    fun `the chips stand above the feed and Saved, not above one source`() {
        sixty()
        sql("UPDATE Feeds SET tag = 'Some category'")
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        assertTrue("${texts()}", "Some category" in texts())
        tapIcon(R.string.title_bookmarks)
        wait("Saved, and the chips") { rows().isNotEmpty() && rows().all { it % 2 == 0 } && "Some category" in texts() }
        tap("Source 15")
        wait("the source's") { rows() == listOf(2, 32) }
        assertFalse("${texts()}", "Some category" in texts() || all in texts())
        back()
        wait("Saved again, and the chips") { rows().size > 2 && rows().all { it % 2 == 0 } && "Some category" in texts() }
        back()
        wait("the feed again, and its chips") { 1 in rows() && "Some category" in texts() }
        tapSourceOf(1)
        wait("that source's") { rows() == ofSameSource(1) }
        assertFalse("${texts()}", "Some category" in texts())
        back()
        wait("the chips once more") { "Some category" in texts() }
    }

    /** A chip that was tapped there lit up and changed nothing; hidden, a long list had none (Szept 1012, 1027). */
    @Test
    fun `a chip in Saved chooses among what is saved, for as long as Saved is open`() {
        sixty(); inTwoCategories()
        prefs.categoryFilter.setValue(setOf("News"))
        show { ArticleListPage() }
        wait("the feed's news") { rows().size > 1 && rows().all(::isNews) && chip() == "News" }
        tapIcon(R.string.title_bookmarks)
        wait("all that is saved, whatever the feed shows") { allSaved() }
        tap("Tech")
        wait("the saved ones of it") { rows().size > 1 && rows().none(::isNews) && rows().all { it % 2 == 0 } && chip() == "Tech" }
        tap("News")
        wait("those of the other") { rows().size > 1 && rows().all { isNews(it) && it % 2 == 0 } && chip() == "News" }
        // Tapped again: All, as in the feed.
        tap("News")
        wait("all of them again") { allSaved() }
        tap("Tech")
        // A source's articles and the way back leave it on.
        wait("the saved ones of it") { rows().size > 1 && rows().none(::isNews) }
        val tech = rows()
        tapSourceOf(tech.last())
        wait("the source's") { rows() == ofSameSource(tech.last()) }
        back()
        wait("the chip as it was") { rows() == tech && chip() == "Tech" }
        back()
        wait("the feed as it was") { rows().size > 1 && rows().all(::isNews) && chip() == "News" }
        assertEquals(setOf("News"), prefs.categoryFilter.getValue())
        tapIcon(R.string.title_bookmarks)
        wait("all that is saved, once more") { allSaved() }
    }

    @Test
    fun `Saved opens at its top after a chip was on in it`() {
        sixty(); inTwoCategories()
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.title_bookmarks)
        wait("Saved") { allSaved() }
        tap("News")
        wait("the saved news") { rows().size > 1 && rows().all(::isNews) }
        scrollTo(8)
        assertFalse("${rows()}", 2 in rows())
        tapIcon(R.string.title_bookmarks)
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.title_bookmarks)
        wait("Saved, from its top") { allSaved() }
    }

    @Test
    fun `a category with nothing saved says so, and Show all ends no more than that`() {
        feed(1, tag = "News"); feed(2, tag = "Tech"); feed(3, tag = "Tech")
        article("a", title = "Headline 1", at = now, saved = 1)
        article("b", title = "Headline 2", at = now - 1000, feedId = 2)
        article("c", title = "Headline 3", at = now - 2000, feedId = 3)
        prefs.sourcesFilter.setValue(setOf("3"))
        prefs.categoryFilter.setValue(setOf("Tech"))
        show { ArticleListPage() }
        wait("the feed") { rows() == listOf(2) }
        tapIcon(R.string.title_bookmarks)
        wait("Saved") { rows() == listOf(1) }
        tap("Tech")
        message(R.string.empty_filtered)
        tap(s(R.string.sources_show_all))
        wait("the saved one") { rows() == listOf(1) && chip() == all }
        assertEquals("the feed's chip", setOf("Tech"), prefs.categoryFilter.getValue())
        assertEquals("the muted source", setOf("3"), prefs.sourcesFilter.getValue())
        // With nothing saved at all, no category is to blame.
        tap("Tech")
        message(R.string.empty_filtered)
        sql("UPDATE Article SET bookmarked = 0")
        db.invalidationTracker.refreshVersionsAsync()
        wait("the reason to change") { s(R.string.empty_filtered) !in texts() }
        message(R.string.empty_bookmarks)
    }

    @Test
    fun `Show all in Saved shows the muted ones too when there is nothing else`() {
        feed(1, tag = "News"); feed(2, tag = "Tech")
        article("a", title = "Headline 1", at = now, saved = 1)
        article("b", title = "Headline 2", at = now - 1000, feedId = 2)
        prefs.sourcesFilter.setValue(setOf("1"))
        show { ArticleListPage() }
        wait("the feed") { rows() == listOf(2) }
        tapIcon(R.string.title_bookmarks)
        message(R.string.empty_filtered)
        tap("Tech")
        wait("the chip") { chip() == "Tech" }
        message(R.string.empty_filtered)
        tap(s(R.string.sources_show_all))
        wait("the saved one") { rows() == listOf(1) && chip() == all }
    }

    @Test
    fun `a search in Saved follows its chip, then all that is saved, then everything`() {
        sixty(); inTwoCategories()
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.title_bookmarks)
        wait("Saved") { allSaved() }
        tap("Tech")
        wait("the saved ones of it") { rows().size > 1 && rows().none(::isNews) }
        tapIcon(R.string.action_search)
        // Saved, and News.
        val word = words[40].substringBefore(' ')
        type(word)
        wait("no match") { s(R.string.search_no_results).format(word) in texts() }
        assertFalse("${texts()}", s(R.string.search_all_articles) in texts())
        tap(s(R.string.search_all_categories))
        wait("the saved one") { rows() == listOf(40) && chip() == all }
        back()
        wait("Saved again") { allSaved() }
        // Not saved.
        tapIcon(R.string.action_search)
        type(words[41].substringBefore(' '))
        wait("the wider search") { s(R.string.search_all_articles) in texts() }
        tap(s(R.string.search_all_articles))
        wait("the one") { rows() == listOf(41) }
    }

    /** Settings can ask for it while Saved is open behind them. */
    @Test
    fun `the tour is of the feed, chips and all, also when Saved was open`() {
        sixty()
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.title_bookmarks)
        wait("Saved") { rows().isNotEmpty() && rows().all { it % 2 == 0 } }
        prefs.tourSeen.setValue(false)
        wait("the feed, and the tour at its chips") { 1 in rows() && s(R.string.tour_chips_title) in texts() }
    }

    @Test
    fun `a source tapped in Saved shows its articles, and Back returns to Saved`() {
        sixty()
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.title_bookmarks)
        wait("Saved") { rows().isNotEmpty() && rows().all { it % 2 == 0 } }
        // Headlines 2 and 32 are Source 15's.
        tap("Source 15")
        wait("the source's") { rows() == listOf(2, 32) }
        back()
        wait("Saved again") { rows().size > 2 && rows().all { it % 2 == 0 } }
    }

    @Test
    fun `the feed keeps its place while one source is open`() {
        sixty()
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        scrollTo(40)
        val feed = rows()
        tapSourceOf(feed.last())
        wait("the source's") { rows() == ofSameSource(feed.last()) }
        back()
        wait("the feed, where it was") { rows() == feed }
        // The same one again, from the same article.
        tapSourceOf(feed.last())
        wait("the source's again") { rows() == ofSameSource(feed.last()) }
    }

    @Test
    fun `a source tapped in a search shows all its articles, and Back returns to the results`() {
        sixty()
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.action_search)
        // A 3 in the headline's number or the source's: some twenty of them.
        type("Headline 3")
        wait("the results") { rows().isNotEmpty() && 1 !in rows() }
        scrollTo(8)
        val results = rows()
        tapSourceOf(results.last())
        wait("the source's, all of them") { rows() == ofSameSource(results.last()) }
        back()
        wait("the results, where they were") { rows() == results }
        back()
        wait("the feed again") { 1 in rows() }
    }

    @Test
    @Config(qualifiers = "w1200dp-h800dp-mdpi")
    fun `in several columns too`() {
        prefs.feedLayout.setValue("mosaic")
        sixty()
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        scrollTo(40)
        val feed = rows()
        tapSourceOf(feed.last())
        wait("the source's") { rows() == ofSameSource(feed.last()) }
        back()
        wait("the feed, where it was") { rows() == feed }
        tapIcon(R.string.title_bookmarks)
        wait("Saved, at its newest") { 2 in rows() && rows().all { it % 2 == 0 } }
        back()
        wait("the feed, where it was") { rows() == feed }
    }

    @Test
    fun `with everything read and hidden the page says so, and shows them again`() {
        feed(1, tag = "News")
        article("a", title = "Headline 1", readAt = 1000, at = now)
        prefs.readVisibility.setValue(READ_HIDE)
        // A chip is on, and is not what hides it.
        prefs.categoryFilter.setValue(setOf("News"))
        show { ArticleListPage() }
        message(R.string.empty_all_read)
        tap(s(R.string.show_read_articles))
        wait("the article") { 1 in rows() }
        assertEquals(READ_DIM, prefs.readVisibility.getValue())
    }

    @Test
    fun `a category without articles is the filter's doing, and Show all ends it`() {
        feed(1); feed(2, tag = "News")
        article("a", title = "Headline 1", at = now)
        prefs.categoryFilter.setValue(setOf("News"))
        show { ArticleListPage() }
        message(R.string.empty_filtered)
        tap(s(R.string.sources_show_all))
        wait("the article") { 1 in rows() }
    }

    @Test
    fun `another order is not what empties a feed that never had an article`() {
        feed(1, tag = "News")
        prefs.sortingFilter.setValue("title")
        prefs.categoryFilter.setValue(setOf("News"))
        show { ArticleListPage() }
        message(R.string.empty_nothing_fetched)
    }

    @Test
    fun `without a source it asks for one`() {
        show { ArticleListPage() }
        message(R.string.empty_no_sources)
    }

    @Test
    fun `with every source kept out of All it says where they are`() {
        feed(1, tag = "News")
        article("a", title = "Headline 1", at = now)
        sql("UPDATE Feeds SET showInAll = 0")
        show { ArticleListPage() }
        message(R.string.empty_kept_out)
        prefs.categoryFilter.setValue(setOf("News"))
        wait("the article") { 1 in rows() }
    }

    @Test
    fun `Saved is empty only when nothing is saved`() {
        feed(1); feed(2)
        article("a", title = "Headline 1", at = now, saved = 1)
        article("b", title = "Headline 2", at = now, feedId = 2)
        // The saved one's source is muted.
        prefs.sourcesFilter.setValue(setOf("1"))
        show { ArticleListPage() }
        wait("the feed") { rows() == listOf(2) }
        tapIcon(R.string.title_bookmarks)
        message(R.string.empty_filtered)
        tap(s(R.string.sources_show_all))
        wait("the saved one") { rows() == listOf(1) }
        sql("UPDATE Article SET bookmarked = 0")
        db.invalidationTracker.refreshVersionsAsync()
        message(R.string.empty_bookmarks)
    }
}
