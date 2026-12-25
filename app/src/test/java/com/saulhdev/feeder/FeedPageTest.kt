package com.saulhdev.feeder

import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import com.saulhdev.feeder.data.content.FeedPreferences
import com.saulhdev.feeder.ui.pages.ArticleListPage
import com.saulhdev.feeder.utils.READ_KEEP
import com.saulhdev.feeder.utils.writeBlob
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.robolectric.annotation.Config

/** The feed's own page: its lists and, on a wide screen, the article beside them. */
class FeedPageTest : WithPages() {
    private val now = System.currentTimeMillis()
    private var web: FakeWeb? = null

    @After
    fun closeWeb() {
        closePages()
        web?.close()
    }

    @Before
    fun pastTheWelcome() {
        prefs.onboardingSeen.setValue(true)
        prefs.tourSeen.setValue(true)
        prefs.whatsNewSeen.setValue(Int.MAX_VALUE.toLong())
        prefs.readVisibility.setValue(READ_KEEP)
        prefs.sortingFilter.setValue("chronological")
    }

    private fun tap(text: String) = compose.onAllNodesWithText(text).onFirst().performClick()

    @Test
    @Config(qualifiers = "w1200dp-h2000dp-mdpi")
    fun `the next article tapped beside the list opens at its top`() {
        web = FakeWeb { Answer(404) }
        feed(1)
        sql("UPDATE Feeds SET lastSync = $now")
        val titles = mapOf("a" to "Rain floods the harbour", "b" to "New museum opens doors")
        titles.forEach { (id, title) ->
            article(id, title = title, at = now, link = "https://203.0.113.1/$id")
            writeBlob(id, context.filesDir, (1..200).joinToString("") { "<pre>$id $it.</pre>" })
        }
        show { ArticleListPage() }
        waitForText(titles.getValue("a"))
        tap(titles.getValue("a"))
        waitForText("a 1.")
        compose.onNode(hasScrollToIndexAction() and hasAnyDescendant(hasText("a 1."))).performScrollToIndex(150)
        compose.waitForIdle()
        assertFalse("a 1." in texts())
        tap(titles.getValue("b"))
        compose.waitUntil(5_000) { compose.waitForIdle(); texts().any { it.startsWith("b ") } }
        assertTrue("b 1." in texts())
    }

    /** One pane, as on a phone: the list is between the two articles. */
    @Test
    fun `an article opened after another one was scrolled and closed opens at its top`() {
        web = FakeWeb { Answer(404) }
        feed(1)
        sql("UPDATE Feeds SET lastSync = $now")
        val titles = mapOf("a" to "Rain floods the harbour", "b" to "New museum opens doors")
        titles.forEach { (id, title) ->
            article(id, title = title, at = now, link = "https://203.0.113.1/$id")
            writeBlob(id, context.filesDir, (1..200).joinToString("") { "<pre>$id $it.</pre>" })
        }
        show { ArticleListPage() }
        waitForText(titles.getValue("a"))
        tap(titles.getValue("a"))
        waitForText("a 1.")
        compose.onNode(hasScrollToIndexAction() and hasAnyDescendant(hasText("a 1."))).performScrollToIndex(150)
        compose.waitForIdle()
        assertFalse("a 1." in texts())
        // Turned, it is still where the reader was.
        turn("+land")
        compose.waitUntil(5_000) { compose.waitForIdle(); texts().any { it.startsWith("a ") } }
        assertTrue("${texts()}", "a 151." in texts())
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        waitForText(titles.getValue("b"))
        tap(titles.getValue("b"))
        compose.waitUntil(5_000) { compose.waitForIdle(); texts().any { it.startsWith("b ") } }
        assertTrue("${texts()}", "b 1." in texts())
    }

    /** There is no page to hand to a browser, and the tap did nothing (Szept 1001). */
    @Test
    @Config(qualifiers = "w1200dp-h2000dp-mdpi")
    fun `an article without a link opens in the reader, also when articles open in the browser`() {
        prefs.articleOpenMode.setValue(FeedPreferences.OPEN_MODE_BROWSER)
        feed(1)
        sql("UPDATE Feeds SET lastSync = $now")
        article("a", title = "Water off in Main Street", at = now)
        writeBlob("a", context.filesDir, "<p>From nine to noon.</p>")
        show { ArticleListPage() }
        waitForText("Water off in Main Street")
        tap("Water off in Main Street")
        waitForText("From nine to noon.")
    }
}
