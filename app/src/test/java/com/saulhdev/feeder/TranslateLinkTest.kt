package com.saulhdev.feeder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * "Help translate Whisper" is in every language (Szept 570).
 *
 * It is the one row a reader of a poor translation most needs to read, so it
 * may not fall back to English; TranslationCoverageTest allows a few strings
 * missing, and this one is not allowed to be among them.
 */
class TranslateLinkTest {

    private val res = File("src/main/res")
    private val names = listOf("about_translate", "about_translate_summary")

    @Test
    fun theTranslateRowIsInEveryLanguage() {
        val languages = res.listFiles().orEmpty()
            .filter { it.isDirectory && it.name.matches(Regex("""values-[a-z]{2,3}(-r[A-Z]{2})?""")) }
        assertEquals(9, languages.size)
        for (dir in languages) {
            val text = File(dir, "strings.xml").readText()
            for (name in names) {
                assertTrue("${dir.name} has no $name", text.contains("""<string name="$name">"""))
            }
        }
    }

    @Test
    fun itLeadsToWhispersWeblateProject() {
        assertEquals(
            "https://hosted.weblate.org/projects/whisper/",
            com.saulhdev.feeder.ui.pages.WEBLATE_URL,
        )
    }
}
