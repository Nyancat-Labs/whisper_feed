package com.saulhdev.feeder

import com.saulhdev.feeder.utils.BlockedWords
import com.saulhdev.feeder.utils.parseSettingsKey
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Blocked words match whole words in what the reader sees (Szept 789, 743). */
class BlockedWordsTest {

    private val owner = BlockedWords(listOf("cricket", "football", "rugby", "sport"))

    @Test
    fun `a whole word, its plural and possessive are blocked`() {
        assertTrue(owner.blocks("Sport on the weekend"))
        assertTrue(owner.blocks("The best sports bars"))
        assertTrue(owner.blocks("Sport's biggest night"))
        assertTrue(owner.blocks("Rugby: Ireland win"))
        assertTrue(owner.blocks(null, "A summary about football.", null))
        assertTrue(owner.blocks("Title", "Summary", "Sport desk"))
    }

    @Test
    fun `a longer word that only contains it is not`() {
        assertFalse(owner.blocks("Public transport fares rise"))
        assertFalse(owner.blocks("New passport rules from January"))
        assertFalse(owner.blocks("Sportswear brand cuts jobs"))
        assertFalse(owner.blocks("Footballer's charity"))
    }

    @Test
    fun `the link is not looked at - CBS Sports items about other things stay`() {
        // Only text is passed in; the address cbssports.com never is.
        assertFalse(owner.blocks("Manchester City appeal, explained", "The latest stage of the case", "James Benge"))
    }

    @Test
    fun `phrases, case and spacing`() {
        val words = BlockedWords(listOf("  Premier League ", "", "AI"))
        assertTrue(words.blocks("Premier League table"))
        assertFalse(words.blocks("Premier sports league"))
        assertTrue(words.blocks("What AI means for you"))
        assertFalse(words.blocks("Paint and air"))
        assertTrue(BlockedWords(emptyList()).isEmpty)
        assertFalse(BlockedWords(listOf(" ")).blocks("anything"))
    }

    @Test
    fun `other alphabets`() {
        val words = BlockedWords(listOf("футбол", "Fußball"))
        assertTrue(words.blocks("Новости: футбол сегодня"))
        assertTrue(words.blocks("Fußball heute"))
        assertFalse(words.blocks("Fußballer des Jahres"))
    }

    @Test
    fun `the new rule makes every feed read once more`() {
        assertTrue(parseSettingsKey(25, 7, setOf("sport")).contains("|${BlockedWords.RULE}|"))
        val sync = File("src/main/java/com/saulhdev/feeder/manager/sync/RssLocalSync.kt").readText()
        val filter = sync.substringAfter("fun List<Pair<Article, String>>.filterBlockedWords()").substringBefore("\n}\n")
        assertTrue(filter.contains("blocked.blocks(article.plainTitle, article.plainSnippet, article.author)"))
        assertFalse("no link", filter.contains("link"))
    }
}
