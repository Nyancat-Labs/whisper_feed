package com.saulhdev.feeder

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.saulhdev.feeder.data.repository.ArticleRepository
import com.saulhdev.feeder.ui.pages.BlockedWordsPage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/** What changing the blocked words does to the articles already here (Szept 993). */
class BlockedWordsCleanUpTest : WithPages() {

    private fun left() = strings("SELECT uuid FROM Article ORDER BY uuid")

    @Test
    fun `only articles with that word go, and never a saved or pinned one`() = runBlocking {
        feed(1)
        feed(2, enabled = 0)
        article("chair", "New chair design")
        article("paid", "Paid leave explained")
        article("link", "Football results", link = "https://example.org/ai/1")
        article("other", "Gone fishing")
        article("ai", "AI beats a grandmaster")
        article("summary", "This week", snippet = "What AI means for you")
        article("off", "AI in a source switched off", feedId = 2)
        article("savedAi", "AI saved for later", saved = 1)
        article("pinnedAi", "AI pinned", pinned = 1)
        get<ArticleRepository>().deleteArticlesMatchingWords(setOf("ai"))
        assertEquals(listOf("chair", "link", "other", "paid", "pinnedAi", "savedAi"), left())
    }

    @Test
    fun `more articles than one statement can name`() = runBlocking {
        feed(1)
        db.runInTransaction { repeat(1_200) { article("a$it", "Sport $it") } }
        get<ArticleRepository>().deleteArticlesMatchingWords(setOf("sport"))
        assertEquals(emptyList<String>(), left())
    }

    @Test
    fun `on the page, adding a word cleans up and taking one off deletes nothing`() {
        feed(1)
        article("car", "Sports car wins")
        article("bus", "Public transport fares rise")
        article("coin", "Crypto falls")
        article("coinSaved", "Crypto explained", saved = 1)
        prefs.blockedWords.setValue(setOf("sport"))
        show { BlockedWordsPage() }
        waitForText("sport")

        compose.onNode(hasSetTextAction()).performTextInput("Crypto")
        compose.onNodeWithText(s(R.string.blocked_words_add)).performClick()
        waitFor("the clean-up") { "coin" !in left() }
        assertEquals(listOf("bus", "car", "coinSaved"), left())

        waitForText("crypto")
        compose.onAllNodesWithContentDescription(s(R.string.action_delete))[0].performClick()
        waitFor("the list") { prefs.blockedWords.getValue() == setOf("sport") }
        Thread.sleep(300)
        assertEquals(listOf("bus", "car", "coinSaved"), left())
    }
}
