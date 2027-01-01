package com.saulhdev.feeder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Tapping a source narrows the feed to it, and the way back is obvious.
 *
 * The idea arrived as "make it act like the search" — same bar, same back
 * arrow and X — and the chrome is exactly right. Reusing the *search* for it
 * would not have been, for two reasons that are invisible until they bite:
 *
 *  - `matchesSearch` compares substrings across the headline, the feed title
 *    and the body, so "slate" also returns "tran*slate*", "*slate*d for
 *    release" and every article that merely mentions Slate;
 *  - a search deliberately widens the query from FEED_WINDOW to every article
 *    ever stored, which is the cost a day of work had just removed from the
 *    feed.
 *
 * So the bar is the search bar's sibling and the filter is not the search.
 */
class SourceFilterTest {

    private fun read(path: String) = File("src/main/java/com/saulhdev/feeder/$path").readText()

    private val viewModel = read("viewmodels/ArticleListViewModel.kt")
    private val page = read("ui/pages/ArticleListPage.kt")
    private val card = read("ui/overlay/ArticleCard.kt")

    @Test
    fun `the filter matches a source's id, not its name`() {
        assertTrue(
            "the source filter is gone, or matches on something other than the id",
            viewModel.contains("focusedSource != null && item.sourceId != focusedSource"),
        )
    }

    @Test
    fun `focusing a source does not widen the query`() {
        // Only a search may look past the window. If the focused source ever
        // joins that condition, tapping a name loads every article stored.
        val limit = viewModel.substringAfter("val limit =").substringBefore('\n').trim()
        assertEquals("the feed's window is no longer fixed", "FEED_WINDOW", limit)
        assertTrue("something other than a search now looks past the window",
            viewModel.contains("if (scope.searchKey != null) articleRepo.searchFeedItems("))
        assertTrue("the search no longer comes from the search field alone",
            viewModel.contains("settledQuery.map(::searchKey).distinctUntilChanged(),"))
    }

    @Test
    fun `a focused source is newest first, whatever the feed is sorted by`() {
        val at = viewModel.indexOf("if (focusedSource != null) {")
        assertTrue("the ordering override is gone", at > 0)
        val body = viewModel.substring(at, at + 200)
        assertTrue(
            "a focused source no longer sorts by time",
            body.contains("sortedByDescending { it.timeMillis }"),
        )
        // Before the comparator, or the sort settings would win.
        assertTrue("the override comes after the feed's own sort", at < viewModel.indexOf("val comparator ="))
    }

    @Test
    fun `focusing a source ignores the selected category`() {
        // The tap named a source, not a source within whichever chip happens
        // to be selected. Left in force, tapping a Tech source while the News
        // chip was active opens an empty screen that has obediently done what
        // both instructions said.
        assertTrue(
            "a category selection still narrows a focused source",
            viewModel.contains("(if (focused != null) emptySet() else categories)"),
        )
    }

    @Test
    fun `a search keeps the selected category`() {
        // Szept 764: the owner wants search results to follow the chip.
        assertFalse(
            "a search sets the chip aside again",
            viewModel.contains("(if (searching || focused != null) emptySet() else categories)"),
        )
    }

    @Test
    fun `the narrowing is not persisted`() {
        // The filter sheet's own settings are preferences and survive a
        // restart. This must not: a feed that came back still narrowed, with
        // nothing on screen explaining why, is a feed that has lost most of
        // itself.
        val at = viewModel.indexOf("private val _focusedSource")
        assertTrue("the focused source is gone", at > 0)
        val declaration = viewModel.substring(at, viewModel.indexOf('\n', at))
        assertTrue("the focused source is stored in a preference", "prefs" !in declaration)
        assertTrue(declaration.contains("MutableStateFlow<String?>(null)"))
    }

    @Test
    fun `there are two ways out, and the gesture is one of them`() {
        assertTrue(
            "the back gesture no longer clears the filter",
            page.contains("BackHandler(enabled = focusedSource != null)"),
        )
        assertTrue("the bar is gone", page.contains("SourceFilterBar("))
        assertTrue(
            "the bar no longer clears the filter",
            page.contains("onClear = viewModel::clearFocusedSource"),
        )
    }

    @Test
    fun `the tap target is the source's identity, not the whole row`() {
        // This row sits directly under the headline. A target covering it
        // would take taps meant for the article, and the age and the buttons
        // beside it belong to nobody.
        val at = card.indexOf("val identity =")
        assertTrue("the tappable identity is gone", at > 0)
        assertTrue(
            "the identity is no longer clickable",
            card.substring(at, at + 200).contains("Modifier.clickable"),
        )

        // The mark, the category and the name each carry the identity's
        // tap (the byline is laid out by hand since review 43); the age does
        // not.
        assertTrue("the mark left the target", card.contains("Box(Modifier.clearAndSetSemantics { }.then(identity)) {\n                SourceMark("))
        assertTrue("the source name left the target", Regex("""text = name,[\s\S]{0,160}modifier = identity,""").containsMatchIn(card))
        assertTrue(
            "the age was pulled into the target",
            card.contains("Text(text = \" · \$age\", style = style, color = color, maxLines = 1, softWrap = false)"),
        )
    }

    @Test
    fun `both surfaces offer it, and neither is offered it by default`() {
        // Null by default, so a surface has to opt in. The launcher panel was
        // withheld at first on the reasoning that its back gesture belongs to
        // the launcher — which was wrong: OverlayView.onBackPressed already
        // intercepts back for the filter sheet and for search.
        assertTrue(
            "the default is no longer 'cannot focus'",
            // Two arguments now: the source to narrow to, and the article to
            // land on at both edges of the narrowing. See FocusAnchorTest.
            card.contains("compositionLocalOf<((String, String) -> Unit)?> { null }"),
        )
        assertTrue("the app no longer offers it", page.contains("LocalFocusSource provides"))
        assertTrue(
            "the launcher panel no longer offers it",
            read("ui/overlay/FeedScaffold.kt").contains("LocalFocusSource provides onFocusSource"),
        )
    }

    @Test
    fun `the launcher panel takes back before the launcher does`() {
        val overlay = read("manager/service/OverlayView.kt")
        val at = overlay.indexOf("override fun onBackPressed()")
        assertTrue("the panel no longer handles back", at > 0)
        val body = overlay.substring(at, overlay.indexOf("\n    }", at))

        assertTrue(
            "back no longer clears the narrowed feed",
            body.contains("viewModel.clearFocusedSource()"),
        )
        // Above the fall-through, or the panel closes with the filter still on
        // and the reader comes back to a feed missing most of itself.
        assertTrue(
            "the filter is cleared after back has already reached the launcher",
            body.indexOf("clearFocusedSource") < body.indexOf("super.onBackPressed()"),
        )
        // The last one opened first: a source is tapped among a search's
        // results, never a search started from a source, whose bar has no
        // button for it (Szept 1002).
        val order = listOf("filterSheetOpen.value = false", "clearFocusedSource", "setSearchQuery", "showSaved(false)", "super.onBackPressed()")
        assertEquals("back no longer closes the last one opened first", order.sortedBy { body.indexOf(it) }, order)
        assertTrue("$body", order.all { it in body })
    }

    @Test
    fun `the two surfaces do not share a filter`() {
        // They resolve separate ArticleListViewModel instances — see
        // ViewModelSharingTest, which asks Koin rather than assuming. If that
        // ever changes, a filter set in the app would silently narrow
        // somebody's home screen.
        val overlay = read("manager/service/OverlayView.kt")
        assertTrue(
            "the panel no longer follows its own view model's focused source",
            overlay.contains("viewModel.focusedSource.collect"),
        )
    }

    @Test
    fun `the pipeline still takes five flows`() {
        // The sixth silently selects the Array<Any?> overload, where the
        // positions are checked by nobody — which is how the feed once
        // crashed on every launch. The new state travels with the sort model.
        assertTrue(
            "the focused source no longer travels with the sort settings",
            viewModel.contains("combine(sortFilterState, _focusedSource, ::FeedFilter)"),
        )
    }

    @Test
    fun `in the List rows the source opens only from a tap on what is drawn`() {
        // GitHub #34: in List with pictures, the 48dp touch area Compose
        // gives a small target reached up over a short headline, so quick
        // taps meant for the article opened the source.
        val row = card.substring(card.indexOf("fun ArticleTextRow("), card.indexOf("fun ArticleMosaicTile("))
        assertTrue("the List rows widen the source's target again", row.contains("exactTarget = true"))
        assertTrue(
            "the exact target no longer drops the minimum touch size",
            card.contains("override val minimumTouchTargetSize: DpSize get() = DpSize.Zero"),
        )
        // Cards, Magazine and Mosaic keep the widened target.
        assertEquals("only the List rows ask for an exact target", 1, Regex("exactTarget = true").findAll(card).count())
    }
}
