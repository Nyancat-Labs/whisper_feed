package com.saulhdev.feeder

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.text.style.TextDirection
import com.saulhdev.feeder.data.db.models.Article
import com.saulhdev.feeder.data.db.models.Feed
import com.saulhdev.feeder.data.db.models.FeedItem
import com.saulhdev.feeder.ui.overlay.FeedArticleItem
import com.saulhdev.feeder.ui.overlay.FeedEmphasis
import com.saulhdev.feeder.ui.pages.ArticleListPage
import com.saulhdev.feeder.ui.pages.ArticlePage
import com.saulhdev.feeder.ui.pages.BlockedWordsPage
import com.saulhdev.feeder.ui.pages.SortFilterSheet
import com.saulhdev.feeder.ui.pages.SourceListPage
import com.saulhdev.feeder.utils.LAYOUT_CARDS
import com.saulhdev.feeder.utils.LAYOUT_LIST
import com.saulhdev.feeder.utils.LAYOUT_LIST_PICTURES
import com.saulhdev.feeder.utils.LAYOUT_MAGAZINE
import com.saulhdev.feeder.utils.LAYOUT_MOSAIC
import com.saulhdev.feeder.utils.readerBody
import com.saulhdev.feeder.utils.readerBodyText
import com.saulhdev.feeder.viewmodels.ArticleListViewModel
import com.saulhdev.feeder.viewmodels.SortFilterViewModel
import com.saulhdev.feeder.viewmodels.SourceListViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.annotation.Config
import java.net.URL

/** What the last round before 1.0.9 found on a phone (Szept 1192). */
@Config(qualifiers = "w400dp-h900dp-xhdpi")
class LastRound109Test : WithFeed() {
    private val open = "w840dp-h900dp-xhdpi"

    private fun field() = compose.onNode(hasSetTextAction()).fetchSemanticsNode()
        .config.getOrNull(SemanticsProperties.EditableText)?.text

    /** Android closed the app in the background: what the page saved is back, its view model is a new one. */
    @Test
    fun `a search is still there after Android closed the app`() {
        sixty()
        var model = get<ArticleListViewModel>()
        show { ArticleListPage(viewModel = model) }
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.action_search)
        val word = words[40].substringBefore(' ')
        type(word)
        wait("the one") { rows() == listOf(40) }
        model = get()
        turn("w400dp-h900dp-xhdpi")
        assertEquals(word, field())
        wait("the one again") { rows() == listOf(40) }
    }

    /** The field took the focus, and with it the keyboard, each time the phone was turned. */
    @Test
    fun `a turn brings no keyboard over the results, and typing goes on at the end`() {
        // A phone in the hand; Robolectric starts as if a keyboard with keys were in use.
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(true)
        sixty()
        val model = get<ArticleListViewModel>()
        show { ArticleListPage(viewModel = model) }
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.action_search)
        fun focused() = compose.onNode(hasSetTextAction()).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused)
        fun cursor() = compose.onNode(hasSetTextAction()).fetchSemanticsNode().config.getOrNull(SemanticsProperties.TextSelectionRange)
        assertEquals("a new search is ready to type in", true, focused())
        val word = words[40].substringBefore(' ')
        type(word)
        wait("the one") { rows() == listOf(40) }
        turn("w900dp-h400dp-land-xhdpi")
        assertEquals(word, field())
        assertEquals("the keyboard stays away", false, focused())
        assertEquals("the cursor is behind the word", androidx.compose.ui.text.TextRange(word.length), cursor())
        compose.onNode(hasSetTextAction()).performClick()
        compose.waitForIdle()
        assertEquals("a tap in the box brings it", true, focused())
    }

    /** The keyboard stayed over half of the results while they were looked through. */
    @Test
    fun `scrolling the results puts the keyboard away until the box is tapped`() {
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(true)
        sixty()
        val model = get<ArticleListViewModel>()
        show { ArticleListPage(viewModel = model) }
        wait("the feed") { 1 in rows() }
        tapIcon(R.string.action_search)
        type("a")
        wait("results") { rows().size > 2 }
        assertTrue("new results leave the keyboard alone", typing())
        compose.onRoot().performTouchInput { down(center); moveBy(Offset(0f, -60f)); moveBy(Offset(0f, -200f)); up() }
        compose.waitForIdle()
        assertEquals("the keyboard is away", false, typing())
        assertEquals("the word stays", "a", field())
        compose.onNode(hasSetTextAction()).performClick()
        compose.waitForIdle()
        assertTrue("a tap in the box brings it", typing())
    }

    @Test
    fun `the same in the list of sources`() {
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().setInTouchMode(true)
        sixty()
        show { SourceListPage(viewModel = get<SourceListViewModel>()) }
        wait("the field") { searchOpen() }
        compose.onNode(hasSetTextAction()).performClick()
        type("Source")
        assertTrue("typing", typing())
        compose.onRoot().performTouchInput { down(center); moveBy(Offset(0f, -60f)); moveBy(Offset(0f, -40f)); up() }
        compose.waitForIdle()
        assertEquals("the keyboard is away", false, typing())
    }

    /** Only what is typed while the phone is turned keeps its keyboard. */
    @Test
    fun `a keyboard that is up comes back after a turn`() {
        val scope = androidx.compose.runtime.saveable.SaverScope { true }
        fun after(wanted: Boolean, up: Boolean) = with(com.saulhdev.feeder.ui.components.SearchFocus.Saver) {
            restore(scope.save(com.saulhdev.feeder.ui.components.SearchFocus(wanted).apply { keyboardUp = up })!!)!!.wanted
        }
        assertEquals(listOf(true, true, false), listOf(after(true, false), after(false, true), after(false, false)))
    }

    @Test
    fun `and so is what was typed to find a source`() {
        sixty()
        var model = get<SourceListViewModel>()
        show { SourceListPage(viewModel = model) }
        wait("the field") { searchOpen() }
        type("Source 17")
        model = get()
        turn("w400dp-h900dp-xhdpi")
        assertEquals("Source 17", field())
    }

    @Test
    fun `a word being typed is still there when the phone is unfolded`() {
        show { BlockedWordsPage() }
        type("football")
        turn(open)
        assertEquals("football", field())
    }

    @Test
    fun `choices in the filter sheet wait for Apply through a fold`() {
        for (f in 1..3L) feed(f)
        prefs.sortingAsc.setValue(false)
        prefs.sourcesFilter.setValue(setOf("2"))
        val model = get<SortFilterViewModel>()
        waitFor("the sources") { model.sheetState.value.let { it.activeSources.size == 3 && it.sortFilter.sourcesFilter == setOf("2") } }
        show { SortFilterSheet(viewModel = model, onDismiss = {}) }
        tap(s(R.string.sort_oldest_first))
        // All of them on again: an empty list of what is off is a choice too.
        compose.onAllNodes(androidx.compose.ui.test.hasScrollToIndexAction()).onFirst().let {
            it.fetchSemanticsNode()
            it.performScrollToNode(hasText(s(R.string.title_sources)))
        }
        tap(s(R.string.select_all))
        turn(open)
        tap(s(R.string.action_apply))
        waitFor("both kept") { prefs.sortingAsc.getValue() && prefs.sourcesFilter.getValue().isEmpty() }
    }

    @Test
    fun `a picture stays open through a fold`() {
        feed(1)
        article("a", title = "A story", at = now, link = "https://example.org/a")
        sql("UPDATE Article SET imageUrl = 'https://example.org/a.jpg'")
        show { ArticlePage("a", get()) {} }
        fun closes() = compose.onAllNodesWithContentDescription(s(R.string.picture_close)).fetchSemanticsNodes().size
        wait("the picture") { compose.onAllNodesWithContentDescription("A story").fetchSemanticsNodes().isNotEmpty() }
        compose.onAllNodesWithContentDescription("A story").onFirst().performClick()
        wait("it, full screen") { closes() == 1 }
        turn(open)
        wait("it still") { closes() == 1 }
    }

    // --- Right to left ---

    private val arabic = "قال «مرحبا بالعالم»."
    private val urdu = "یہ ایک چھوٹی خبر ہے۔"

    /** Of every text that holds [part]: the direction of its paragraph, and whether it stands at the right. */
    private fun set(part: String): List<Pair<ResolvedTextDirection, Boolean>> =
        compose.onAllNodes(hasText(part, substring = true), useUnmergedTree = true).fetchSemanticsNodes().map { node ->
            val found = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action!!(found)
            val layout = found.single()
            val at = layout.layoutInput.text.text.indexOf(part)
            val line = layout.getLineForOffset(at)
            layout.getParagraphDirection(at) to (layout.getLineRight(line) > layout.size.width - 2 && layout.getLineLeft(line) > 2)
        }

    private val right = ResolvedTextDirection.Rtl to true

    @Test
    fun `an Arabic card stands at the right, in every shape`() {
        fun item(id: String) = FeedItem(
            article = Article(uuid = id, title = arabic, description = urdu, plainSnippet = urdu),
            feed = Feed(id = 1, title = "Source 1", url = URL("https://example.org/feed")),
        )
        val shapes = listOf(LAYOUT_CARDS, LAYOUT_MAGAZINE, LAYOUT_MOSAIC, LAYOUT_LIST, LAYOUT_LIST_PICTURES)
            .flatMap { layout -> FeedEmphasis.entries.map { layout to it } }
        show {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                shapes.forEachIndexed { n, (layout, size) ->
                    FeedArticleItem(
                        item = item("$n"), index = 5, onClick = {}, onBookmark = {}, onShare = {},
                        layout = layout, emphasis = size,
                    )
                }
            }
        }
        assertEquals(List(shapes.size) { true to true }, asWritten(arabic))
        val summaries = asWritten(urdu)
        assertTrue("no summaries", summaries.isNotEmpty())
        assertEquals(List(summaries.size) { true to true }, summaries)
    }

    /**
     * Of every text that is [text]: whether it goes by its own first letter,
     * and has the width to stand at the right.
     *
     * Not [set]: for a plain text Compose makes the layout anew for a test,
     * and leaves out the screen's direction. That said "right" of cards that
     * stood at the left on a phone.
     */
    private fun asWritten(text: String): List<Pair<Boolean, Boolean>> =
        compose.onAllNodes(hasText(text), useUnmergedTree = true).fetchSemanticsNodes().map { node ->
            val found = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action!!(found)
            val input = found.single().layoutInput
            (input.style.textDirection == TextDirection.Content) to (node.size.width == input.constraints.maxWidth)
        }

    /** BBC Arabic's articles open with a line in English. */
    @Test
    fun `each paragraph in the reader goes its own way`() {
        show {
            val body = readerBody(
                "<p>The BBC Arabic service wrote this story</p><p>$arabic</p><ul><li>$urdu</li></ul><p>And some English to end with.</p>".byteInputStream(),
                "https://example.org/story",
            )
            LazyColumn(Modifier.fillMaxWidth()) {
                readerBodyText(body, "https://example.org/story", R.drawable.placeholder_image_article_day) {}
            }
        }
        assertEquals(listOf(right), set(arabic))
        assertEquals(listOf(right), set(urdu))
        assertEquals(listOf(ResolvedTextDirection.Ltr to false), set("The BBC Arabic"))
        assertEquals(listOf(ResolvedTextDirection.Ltr to false), set("And some English"))
    }

    // --- Words for a screen reader ---

    @Test
    fun `a source's switch says whose it is`() {
        feed(1, "The Example")
        show { SourceListPage(viewModel = get()) }
        wait("the source") { "The Example" in texts() }
        val named = compose.onAllNodes(isToggleable()).fetchSemanticsNodes()
            .map { it.config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull() }
        assertTrue("$named", "The Example" in named)
    }

    /** The source's mark and category on a card do what its name does, and only the name says so. */
    @Test
    fun `nothing on a card can be tapped without a name`() {
        sixty()
        inTwoCategories()
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        val nameless = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes().filter { node ->
            node.config.getOrNull(SemanticsProperties.Text).isNullOrEmpty() &&
                node.config.getOrNull(SemanticsProperties.ContentDescription).isNullOrEmpty() &&
                node.config.getOrNull(SemanticsProperties.EditableText) == null
        }
        assertEquals(emptyList<String>(), nameless.map { "${it.boundsInRoot} ${it.config}" })
    }

    /** Left out for a screen reader, not for a finger. */
    @Test
    fun `a touch on the source's mark still opens the source`() {
        sixty()
        show { ArticleListPage() }
        wait("the feed") { 1 in rows() }
        val name = compose.onAllNodesWithText("Source 8").onFirst().fetchSemanticsNode().boundsInRoot
        val mark = Offset(name.left - with(compose.density) { 14.dp.toPx() }, name.center.y)
        compose.onRoot().performTouchInput { click(mark) }
        wait("the source's") { rows() == ofSameSource(1) }
    }
}
