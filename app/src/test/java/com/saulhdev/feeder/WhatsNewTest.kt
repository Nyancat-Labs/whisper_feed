package com.saulhdev.feeder

import com.saulhdev.feeder.ui.components.WHATS_NEW_FOR
import com.saulhdev.feeder.ui.components.WHATS_NEW_NAME
import com.saulhdev.feeder.ui.components.WHATS_NEW_NOTES
import com.saulhdev.feeder.ui.components.seenOnFreshInstall
import com.saulhdev.feeder.ui.components.showWhatsNew
import com.saulhdev.feeder.ui.components.WhatsNewShape
import com.saulhdev.feeder.ui.components.whatsNewShape
import com.saulhdev.feeder.utils.LAYOUT_CARDS
import com.saulhdev.feeder.utils.LAYOUT_LIST
import com.saulhdev.feeder.utils.LAYOUT_LIST_PICTURES
import com.saulhdev.feeder.utils.LAYOUT_MAGAZINE
import com.saulhdev.feeder.utils.LAYOUT_MOSAIC
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Szept 404: a "What's new" card once after an update, never on a fresh
 * install, and never with an earlier release's news.
 */
class WhatsNewTest {

    private val gradle = File("build.gradle.kts").readText()
    private val versionName = Regex("""versionName = "([^"]+)"""").find(gradle)!!.groupValues[1]
    private val versionCode = Regex("""versionCode = (\d+)""").find(gradle)!!.groupValues[1].toInt()

    @Test
    fun `an update shows the card once`() {
        // 1.0.8 kept nothing, so an update from it starts at 0.
        assertTrue(showWhatsNew(seen = 0, onboardingSeen = true, versionCode = 10, notesFor = 10))
        // Closed: seen becomes the notes' release.
        assertFalse(showWhatsNew(seen = 10, onboardingSeen = true, versionCode = 10, notesFor = 10))
    }

    @Test
    fun `a fresh install never shows it`() {
        val seen = seenOnFreshInstall(versionCode = 10, notesFor = 10)
        assertFalse(showWhatsNew(seen, onboardingSeen = true, versionCode = 10, notesFor = 10))
        // Not before the welcome either, whatever was stored.
        assertFalse(showWhatsNew(seen = 0, onboardingSeen = false, versionCode = 10, notesFor = 10))
    }

    @Test
    fun `notes left from the last release stay away`() {
        assertFalse(showWhatsNew(seen = 0, onboardingSeen = true, versionCode = 11, notesFor = 10))
    }

    @Test
    fun `a preview shows the coming release once, and the release does not repeat it`() {
        // Preview built at 9 with 1.0.9's notes (10).
        assertTrue(showWhatsNew(seen = 0, onboardingSeen = true, versionCode = 9, notesFor = 10))
        assertFalse(showWhatsNew(seen = 10, onboardingSeen = true, versionCode = 10, notesFor = 10))
        // A fresh preview install counts the coming release as seen too.
        assertEquals(10L, seenOnFreshInstall(versionCode = 9, notesFor = 10))
    }

    @Test
    fun `the card is never older than the build`() {
        assertTrue(
            "WHATS_NEW_FOR ($WHATS_NEW_FOR) is below versionCode ($versionCode): set the card's notes for this release",
            WHATS_NEW_FOR >= versionCode,
        )
    }

    @Test
    fun `a release names its own card`() {
        if (versionName != WHATS_NEW_NAME) {
            // Between releases: versionName is still the last one, and the card the next.
            assertTrue(
                "versionName $versionName is a release the card doesn't name ($WHATS_NEW_NAME)",
                WHATS_NEW_FOR > versionCode,
            )
        } else {
            assertEquals(versionCode, WHATS_NEW_FOR)
        }
    }

    @Test
    fun `three to five lines, each in every language`() {
        assertTrue(WHATS_NEW_NOTES.size in 3..5)
        val res = File("src/main/res")
        val names = listOf("whats_new_title", "whats_new_all_changes", "whats_new_category") +
            (1..WHATS_NEW_NOTES.size).map { "whats_new_$it" }
        res.listFiles { f -> f.name == "values" || f.name.startsWith("values-") }!!
            .map { File(it, "strings.xml") }
            // The ten translated sets, not the night or size variants.
            .filter { it.exists() && it.readText().contains("account_removed_there_title") }
            .also { assertEquals(10, it.size) }
            .forEach { file ->
                val text = file.readText()
                names.forEach { n ->
                    assertTrue("$n missing in ${file.parentFile.name}", text.contains("<string name=\"$n\">"))
                }
            }
    }

    @Test
    fun `a prominent story in every layout`() {
        assertEquals(WhatsNewShape.Lead, whatsNewShape(LAYOUT_CARDS))
        assertEquals(WhatsNewShape.Lead, whatsNewShape(LAYOUT_MAGAZINE))
        // Across both columns: the header is a full-line item in the grid.
        assertEquals(WhatsNewShape.Tile, whatsNewShape(LAYOUT_MOSAIC))
        assertEquals(WhatsNewShape.Row, whatsNewShape(LAYOUT_LIST))
        assertEquals(WhatsNewShape.RowWithPicture, whatsNewShape(LAYOUT_LIST_PICTURES))
    }

    @Test
    fun `the feed shows it outside saved, and closing remembers the release`() {
        val page = File("src/main/java/com/saulhdev/feeder/ui/pages/ArticleListPage.kt").readText()
        assertTrue(page.contains("if (!showBookmarks && showWhatsNew(whatsNewSeen, onboardingSeen, BuildConfig.VERSION_CODE))"))
        // Both the tap and the × put it away for the release.
        val wiring = page.substringAfter("WhatsNewItem(").substringBefore("modifier = ").let { page.substringAfter("WhatsNewItem(").substringBefore("\n                                        )") }
        val open = wiring.substringAfter("onOpen = {").substringBefore("onClose = {")
        assertTrue(open.contains("prefs.whatsNewSeen.setValue(WHATS_NEW_FOR.toLong())"))
        assertTrue(open.contains("navController.navigate(NavRoute.Changelog)"))
        assertTrue(wiring.substringAfter("onClose = {").contains("prefs.whatsNewSeen.setValue(WHATS_NEW_FOR.toLong())"))
        // No flash before the stored value arrives.
        assertTrue(page.contains("prefs.whatsNewSeen.get().collectAsState(initial = Long.MAX_VALUE)"))
        val app = File("src/main/java/com/saulhdev/feeder/NeoApp.kt").readText()
        assertTrue(app.contains("if (prefs.whatsNewSeen.getValue() == 0L && isFreshInstall(this@NeoApp))"))
    }
}
