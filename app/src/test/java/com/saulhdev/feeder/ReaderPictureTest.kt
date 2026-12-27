package com.saulhdev.feeder

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.saulhdev.feeder.ui.theme.AppTheme
import com.saulhdev.feeder.ui.theme.scaled
import com.saulhdev.feeder.utils.readerBody
import com.saulhdev.feeder.utils.readerBodyText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Lists and tables as the reader draws them (Szept 1023).
 *
 *   ./gradlew recordRoborazziDebug   saves new pictures
 *   ./gradlew verifyRoborazziDebug   fails if one changed
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w400dp-h900dp-xhdpi")
class ReaderPictureTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(html: String, textScale: Float = 1f) = compose.setContent {
        AppTheme(mode = "light", dynamicColor = false, pureBlack = false, fontPref = "inter") {
            // As ArticlePage does for the reader's own text size.
            MaterialTheme(typography = MaterialTheme.typography.scaled(textScale)) {
                val body = readerBody(html.byteInputStream(), "https://example.org/story")
                LazyColumn(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(16.dp)) {
                    readerBodyText(body, "https://example.org/story", R.drawable.placeholder_image_article_day) {}
                }
            }
        }
    }

    private fun save(name: String) = compose.onRoot().captureRoboImage("src/test/screenshots/reader-$name.png")

    @Test
    fun `lists within lists`() {
        show(
            """<ul><li>Fruit, which is good for you and comes in more sorts than most people think<ul><li>Apple</li>
            <li>Pear, of which there are many, some for eating and some for cooking<ul><li>Conference</li></ul></li></ul></li><li>Bread</li></ul>
            <ol start="9"><li>Nine<ol><li>One of nine</li></ol></li><li>Ten</li></ol>""",
        )
        save("lists")
    }

    /** A long heading, a link too, has room between its lines, and the gaps around it stay one line (Szept 1102). */
    @Test
    fun `long headings`() {
        show(
            """<p>The words before it.</p><h1><a href="https://example.org/a">A long headline that is a link and goes on for three lines, with a jolly gap between them</a></h1>
            <p>The words after it.</p><h2>A smaller heading, which goes on for two lines</h2><p>More words.</p>
            <h3>The smallest of the three, which goes on for two lines as well</h3><h2>Right under another</h2><h4>One of the text's own size</h4><p>The end.</p>
            <ol><li><h3>A heading in a list, with its number, for two lines or so</h3><p>And its text.</p></li></ol>""",
        )
        save("headings")
    }

    private fun row(tag: String, vararg cells: String) = "<tr>" + cells.joinToString("") { "<$tag>$it</$tag>" } + "</tr>"

    /** Whisper's largest text, on a phone whose own is large as well: words stay whole here too. */
    @Test
    @Config(fontScale = 1.3f)
    fun `tables in large text`() {
        show(
            "<table>" + row("th", "No.", "", "Name", "Manufacturer", "What it is for") +
                row("td", "1", "", "Alpha", "Example Industries", "Reading in bed and on the train") + "</table>" +
                "<table>" + row("th", "Recommendations", "Administration") + row("td", "Internationalisation", "Responsibilities") + "</table>",
            textScale = 1.3f,
        )
        save("tables-large")
    }

    /** What fits stays as it was, a word is not broken while there is room, and more than that moves sideways. */
    @Test
    fun `tables of all widths`() {
        show(
            "<table>" + row("th", "Model", "Price") + row("td", "The small one", "199") + "</table>" +
                "<table>" + row("th", "No.", "", "Name", "Manufacturer", "What it is for") +
                row("td", "1", "", "Alpha", "Example Industries", "Reading in bed and on the train") + "</table>" +
                "<table>" + row("th", "Team", "W", "D", "L", "F", "A", "Pts") + row("td", "Rovers", "10", "2", "1", "31", "9", "32") +
                row("td", "Wanderers", "9", "3", "1", "28", "12", "30") + "</table>" +
                "<table>" + row("th", "Phone", "Processor", "Memory", "Storage", "Battery", "Screen", "Camera") +
                row("td", "Alpha 1", "Eight cores, up to 3.4 GHz", "12 GB", "256 GB", "5,000 mAh", "6.7 inches", "50 megapixels, two lenses") + "</table>",
        )
        save("tables")
        compose.onAllNodes(hasScrollAction()).let { nodes ->
            nodes[nodes.fetchSemanticsNodes().size - 1].performTouchInput { swipeLeft() }
        }
        compose.waitForIdle()
        save("tables-moved")
    }
}
