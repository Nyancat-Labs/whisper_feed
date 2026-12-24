package com.saulhdev.feeder

import android.content.pm.PackageManager
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import com.saulhdev.feeder.ui.pages.AboutPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Szept 1009: PRIVACY.md calls its list of requests complete, and four
 * pictures, YouTube's previews and five permissions were missing from it.
 */
class PrivacyListTest : WithPages() {

    private val privacy = File("../PRIVACY.md").readText()

    @Test
    fun `every permission is in the table, with a reason`() {
        val table = privacy.substringAfter("## Permissions, and why").substringBefore("\n## ")
        val asked = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions!!.map { it.substringAfterLast('.') }
        assertTrue("the libraries' own are in it: $asked", "WAKE_LOCK" in asked && "INTERNET" in asked)
        assertEquals(emptyList<String>(), asked.filterNot { "`$it`" in table })
    }

    /**
     * Every address written into the source is either in PRIVACY.md or known
     * not to be asked by Whisper itself: a page a tap opens in the browser, a
     * name inside a file format, an example, or a source on offer.
     */
    @Test
    fun `every address the app asks by itself is in the list`() {
        val notAsked = setOf(
            "github.com", "nyancatlabs.com", "ko-fi.com", "hosted.weblate.org",
            "apache.org", "xml.org", "jsonfeed.org",
            "example.com", "example.org", "freshrss.example.com", "cowboyprogrammer.org",
            // A channel's own feed, once the reader adds the channel, and a video opened by a tap.
            "www.youtube.com",
        )
        val comments = Regex("""/\*[\s\S]*?\*/|(?<!:)//[^\n]*""")
        val address = Regex("""https?://([a-z0-9.-]+\.[a-z]+)""")
        val asked = File("src/main/java").walkTopDown().filter { it.extension == "kt" && it.name != "StarterSources.kt" }
            .flatMap { address.findAll(it.readText().replace(comments, "")) }
            .map { it.groupValues[1] }.toSet() - notAsked
        assertEquals(setOf("api.github.com", "api.open-meteo.com", "geocoding-api.open-meteo.com", "img.youtube.com"), asked)
        assertEquals(emptyList<String>(), asked.filterNot { "`$it`" in privacy })
    }

    @Test
    fun `the authors on the About page are letters the app draws`() {
        show { AboutPage() }
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(s(R.string.about_origin)))
        val drawn = texts()
        assertTrue(drawn.toString(), drawn.containsAll(listOf("S", "A", "N", "H")))
    }
}
