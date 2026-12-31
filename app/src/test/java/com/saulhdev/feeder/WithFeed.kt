package com.saulhdev.feeder

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.saulhdev.feeder.ui.overlay.FeedPlace
import com.saulhdev.feeder.utils.READ_DIM
import com.saulhdev.feeder.utils.READ_KEEP
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before

/** Sixty articles, and hands to use a feed page with, in the app or in the launcher. */
abstract class WithFeed : WithPages() {
    protected val now = System.currentTimeMillis()
    private val zone = java.util.TimeZone.getDefault()

    @org.junit.After
    fun ownZoneAgain() = java.util.TimeZone.setDefault(zone)

    @Before
    fun plainFeed() {
        // Always midday. In the hour after midnight "Yesterday" stood among the
        // sixty articles and moved the line a test taps off the screen.
        val ahead = 720 - (now / 60_000L % 1440L).toInt()
        val offset = "%s%02d:%02d".format(java.util.Locale.ROOT, if (ahead < 0) "-" else "+", kotlin.math.abs(ahead) / 60, kotlin.math.abs(ahead) % 60)
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("GMT$offset"))
        prefs.onboardingSeen.setValue(true)
        prefs.tourSeen.setValue(true)
        prefs.whatsNewSeen.setValue(Int.MAX_VALUE.toLong())
        prefs.readVisibility.setValue(READ_KEEP)
        prefs.readVisibilityBeforeHide.setValue(READ_DIM)
        prefs.sortingFilter.setValue("chronological")
        prefs.categoryFilter.setValue(emptySet())
        prefs.sourcesFilter.setValue(emptySet())
        prefs.tagsFilter.setValue(emptySet())
        prefs.markReadOnScroll.setValue(0f)
        prefs.feedLayout.setValue("cards")
        // Where another test left the feed. Kept for the whole process, for the
        // app and the launcher page to share.
        FeedPlace.clear()
    }

    /** So that no two headlines are taken for one story. */
    protected val words = java.util.Random(7).let { r ->
        List(61) { List(4) { (1..3).joinToString("") { "bdfgklmnprstv"[r.nextInt(13)].toString() + "aeiou"[r.nextInt(5)] } }.joinToString(" ") }
    }

    /** Sixty articles of thirty sources, a minute apart, every other one saved. */
    protected fun sixty() {
        for (f in 1..30L) feed(f)
        for (n in 1..60) article(
            "a$n", title = "Headline $n ${words[n]}", feedId = 1L + (n * 7) % 30, saved = if (n % 2 == 0) 1 else 0,
            at = now - n * 60_000L, link = "https://example.org/a/$n",
        )
        sql("UPDATE Feeds SET lastSync = $now")
    }

    /** Half of the thirty sources are News, the others Tech: sixteen of the saved articles and fourteen. */
    protected fun inTwoCategories() = sql("UPDATE Feeds SET tag = CASE WHEN id <= 15 THEN 'News' ELSE 'Tech' END")

    protected fun isNews(n: Int) = 1 + (n * 7) % 30 <= 15

    /** The category chip that is on. */
    protected fun chip(): String? = compose.onAllNodes(isSelected()).fetchSemanticsNodes()
        .firstNotNullOfOrNull { it.config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text }

    protected val all by lazy { s(R.string.all_categories) }

    /** Saved as it opens: from its newest on, of every category. */
    protected fun allSaved() = rows().take(2) == listOf(2, 4) && chip() == all

    /** The two headlines of [n]'s source. */
    protected fun ofSameSource(n: Int) = listOf(n, if (n > 30) n - 30 else n + 30).sorted()

    protected fun tapSourceOf(n: Int) = tap("Source ${1 + (n * 7) % 30}")

    /** The headlines' numbers on screen, top to bottom. */
    protected fun rows(): List<Int> = texts().filter { it.startsWith("Headline ") }.map { it.split(' ')[1].toInt() }

    protected fun wait(what: String, done: () -> Boolean) = try {
        compose.waitUntil(8_000) { compose.waitForIdle(); done() }
    } catch (_: Throwable) {
        throw AssertionError("Still waiting for: $what. On screen: ${texts()}")
    }

    protected fun scrollTo(index: Int) {
        val lists = compose.onAllNodes(hasScrollToIndexAction())
        val tallest = lists.fetchSemanticsNodes().withIndex().maxBy { it.value.size.height }.index
        lists[tallest].performScrollToIndex(index)
        compose.waitForIdle()
    }

    /** Pulls the feed down, for an update. */
    protected fun pull() {
        // Not from the very top, which is the header's.
        compose.onRoot().performTouchInput { swipeDown(startY = height * 0.3f, endY = height * 0.95f, durationMillis = 400) }
        compose.waitForIdle()
        assertTrue("nothing turns after a pull", turns())
    }

    /** Something on the screen turns, to say that it is busy. */
    protected fun turns(): Boolean = compose.onAllNodes(
        SemanticsMatcher.expectValue(SemanticsProperties.ProgressBarRangeInfo, ProgressBarRangeInfo.Indeterminate)
    ).fetchSemanticsNodes().isNotEmpty()

    protected fun tapIcon(description: Int) {
        compose.onNodeWithContentDescription(s(description)).performClick()
        compose.waitForIdle()
    }

    protected fun tap(text: String) {
        compose.onAllNodesWithText(text).onFirst().performClick()
        compose.waitForIdle()
    }

    protected fun type(text: String) {
        compose.onNode(hasSetTextAction()).performTextInput(text)
        compose.waitForIdle()
    }

    /** The search field has the keyboard. */
    protected fun typing() = compose.onAllNodes(hasSetTextAction() and isFocused()).fetchSemanticsNodes().isNotEmpty()

    protected fun searchOpen() = compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()

    private val messages by lazy {
        listOf(
            R.string.empty_all_read, R.string.empty_filtered, R.string.empty_kept_out, R.string.empty_nothing_fetched,
            R.string.empty_syncing, R.string.empty_no_sources, R.string.empty_bookmarks,
        ).map(::s)
    }

    /** The empty page says [expected], from its first word on. */
    protected fun message(expected: Int) {
        wait("a message") { texts().any { it in messages } }
        assertEquals(listOf(s(expected)), texts().filter { it in messages })
    }
}
