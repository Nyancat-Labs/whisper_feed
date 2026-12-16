package com.saulhdev.feeder

import com.saulhdev.feeder.manager.models.withoutTrailingJunk
import com.saulhdev.feeder.utils.MarkdownLite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Szept 848 (188, 833): Regex.findAll makes a new Matcher per match, and on
 * Android each copies the whole text into native memory. Over article bodies
 * and whole feeds in a sync that was a 250-300 MB native peak.
 */
class RegexNativeCopyTest {

    @Test
    fun markdownCheckStillReadsTags() {
        assertTrue(MarkdownLite.isMarkdown("Some **bold** text<BR/>and a [link](https://example.org)"))
        assertFalse(MarkdownLite.isMarkdown("<br>**bold**<br><p>then HTML</p>"))
        assertFalse(MarkdownLite.isMarkdown("<P>**bold** in HTML</P>"))
    }

    @Test
    fun trailingJunkCutsAfterTheLastEndTag() {
        val feed = "<rss><channel><description>&lt;/rss&gt; </rss> quoted</description></channel></rss>junk"
        assertEquals(feed.removeSuffix("junk"), String(withoutTrailingJunk(feed.toByteArray())!!))
    }

    /** Sync-path code walks unbounded text: no Regex.findAll there. */
    @Test
    fun noFindAllOnTheSyncPath() {
        val main = File("src/main/java/com/saulhdev/feeder")
        val syncPath = listOf(
            File(main, "utils/MarkdownLite.kt"),
            File(main, "utils/extensions/Rome.kt"),
            File(main, "manager/models/FeedParser.kt"),
        ) + File(main, "manager/sync").walk().filter { it.extension == "kt" }
        val offenders = syncPath.filter { f ->
            f.readLines().any { "findAll(" in it && !it.trimStart().startsWith("//") }
        }
        assertTrue("Regex.findAll on the sync path: $offenders", offenders.isEmpty())
    }
}
