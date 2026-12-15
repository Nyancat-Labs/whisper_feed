package com.saulhdev.feeder

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import com.github.takahirom.roborazzi.captureRoboImage
import com.saulhdev.feeder.data.db.models.Article
import com.saulhdev.feeder.data.db.models.Feed
import com.saulhdev.feeder.data.db.models.FeedItem
import com.saulhdev.feeder.ui.components.BasePreference
import com.saulhdev.feeder.ui.components.BookmarksEmptyState
import com.saulhdev.feeder.ui.components.SearchEmptyState
import com.saulhdev.feeder.ui.components.SourceItem
import com.saulhdev.feeder.ui.components.WhatsNewItem
import com.saulhdev.feeder.utils.LAYOUT_CARDS
import com.saulhdev.feeder.ui.overlay.ArticleCard
import com.saulhdev.feeder.ui.overlay.CategoryChipRow
import com.saulhdev.feeder.ui.overlay.DayHeading
import com.saulhdev.feeder.ui.pages.SettingsSection
import com.saulhdev.feeder.ui.theme.AppTheme
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.net.URL
import java.time.LocalDate
import kotlin.time.Instant

/**
 * The parts of the main screens, in every language and at normal and larger
 * text: the Settings list, category chips, the What's new card, day
 * headings, an article card, a
 * source row and the empty states (owner, 7 December 2026: the device
 * checklists for languages were too monotonous to keep doing by hand).
 *
 * Two checks, both on what Compose actually laid out:
 *  - nothing cut short with "…";
 *  - no English left on screen: a text that is an English string and is not
 *    also that language's own wording.
 * At normal text size each language is also saved as a picture
 * (`screens-<language>.png`), compared by verifyRoborazziDebug, so a layout
 * change in one language shows up even when nothing is cut off. After a
 * redesign you meant, re-record with ./gradlew recordRoborazziDebug.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class ScreensInEveryLanguageTest(private val language: String, private val fontScale: Float) {

    companion object {
        val LANGUAGES = listOf("en", "fr", "pl", "es", "pt-rPT", "de", "pt-rBR", "it", "uk", "ru")

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} at {1}")
        fun cases(): List<Array<Any>> =
            LANGUAGES.flatMap { listOf(arrayOf<Any>(it, 1.0f), arrayOf<Any>(it, 1.3f)) }

        /** Every string value in one strings.xml, unescaped the way Android reads them. */
        fun stringValues(folder: String): Set<String> {
            val file = File("src/main/res/$folder/strings.xml")
            if (!file.exists()) return emptySet()
            return Regex("""<string name="[^"]+"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
                .findAll(file.readText())
                .map { it.groupValues[1].replace("\\'", "'").replace("\\\"", "\"").replace("\\n", "\n").trim() }
                .filter { it.isNotEmpty() && !it.contains('%') && !it.startsWith("@") }
                .toSet()
        }
    }

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun language() {
        RuntimeEnvironment.setQualifiers("$language-w400dp-h1900dp-xhdpi")
        RuntimeEnvironment.setFontScale(fontScale)
    }

    /**
     * A fixed day for the headings (a Wednesday), so "five days ago" is always
     * the same weekday: from the real date, the pictures changed every day.
     */
    private val today = LocalDate.of(2026, 12, 9)

    private val now = Instant.fromEpochMilliseconds(System.currentTimeMillis() - 20 * 60_000)

    private val item = FeedItem(
        article = Article(
            uuid = "a",
            title = "Storm Darragh brings red warnings to the west coast",
            description = "Met Éireann has issued its highest warning level as gusts reach 130 km/h.",
            primarySortTime = now,
        ),
        feed = Feed(id = 1, title = "The Irish Times", tag = "News", url = URL("https://news.example.org/feed")),
    )

    private val source = Feed(id = 2, title = "Ars Technica", tag = "Tech", url = URL("https://tech.example.org/feed"))

    /**
     * The test's own data, not the app's wording: category names are the
     * reader's, and a source's address line is meant to shorten with "…".
     */
    private fun isSampleData(text: String) =
        text in setOf("News", "Tech", "Misc") || "example.org" in text

    @Test
    fun `main screen parts fit and are translated`() {
        compose.setContent {
            AppTheme(mode = "light", dynamicColor = false, pureBlack = false, fontPref = "inter") {
                Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
                    CategoryChipRow(
                        categories = listOf("News", "Tech", "Misc"),
                        selected = emptySet(),
                        onSelectedChange = {},
                    )
                    WhatsNewItem(layout = LAYOUT_CARDS, onOpen = {}, onClose = {})
                    DayHeading(day = today, first = true, today = today)
                    ArticleCard(item = item, onClick = {}, onBookmark = {}, onShare = {})
                    DayHeading(day = today.minusDays(1), today = today)
                    DayHeading(day = today.minusDays(5), today = today)
                    SourceItem(source = source)
                    SettingsSection.entries.forEachIndexed { i, section ->
                        BasePreference(
                            titleId = section.title,
                            summaryId = section.summary,
                            index = i,
                            groupSize = SettingsSection.entries.size,
                            onClick = {},
                        )
                    }
                    BookmarksEmptyState()
                    SearchEmptyState(query = "Darragh")
                }
            }
        }
        compose.waitForIdle()

        val cut = cutOff()
        val english = englishLeft()
        println("Screens $language at $fontScale: cut ${cut.ifEmpty { "none" }}, English ${english.ifEmpty { "none" }}")
        if (fontScale == 1.0f) compose.onRoot().captureRoboImage("src/test/screenshots/screens-$language.png")

        assertTrue("Cut off in $language at ${fontScale}x: $cut", cut.isEmpty())
        assertTrue("English left in $language: $english", english.isEmpty())
    }

    private fun texts(): List<String> =
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .flatMap { node -> node.config[SemanticsProperties.Text].map { it.text.trim() } }
            .filter { it.isNotEmpty() }

    /**
     * A text that is one of the English strings, in a language whose own file
     * does not use the same words. Names that read the same in every language
     * (Whisper, RSS, a source's title) are in both sets and pass.
     */
    private fun englishLeft(): List<String> {
        if (language == "en") return emptyList()
        val englishOnly = stringValues("values") - stringValues("values-$language")
        return texts().filter { it in englishOnly && !isSampleData(it) }.distinct()
    }

    private fun cutOff(): List<String> =
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes().mapNotNull { node ->
                val results = mutableListOf<TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
                results.firstOrNull()?.takeIf { r ->
                    (0 until r.lineCount).any { r.isLineEllipsized(it) }
                }?.layoutInput?.text?.text
            }.filterNot(::isSampleData).distinct()
}
