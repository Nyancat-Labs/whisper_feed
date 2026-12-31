package com.saulhdev.feeder

import androidx.compose.ui.test.onAllNodesWithContentDescription
import coil.request.ErrorResult
import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.intercept.Interceptor
import coil.request.SuccessResult
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.saulhdev.feeder.ui.theme.AppTheme
import com.saulhdev.feeder.utils.readerBody
import com.saulhdev.feeder.utils.readerBodyText
import kotlinx.coroutines.CompletableDeferred
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration

/** How large a picture in an article is drawn, from the moment it arrives (Szept 1166). */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w400dp-h900dp-xhdpi")
class ReaderPictureSizeTest {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val folder = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val arrived = CompletableDeferred<Unit>()

    /** The app's fade, and a picture of one colour that comes when the test says so. */
    private fun pictures(width: Int, height: Int) = Coil.setImageLoader(
        ImageLoader.Builder(context).crossfade(true).components {
            add(Interceptor { chain ->
                arrived.await()
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.MAGENTA) }
                SuccessResult(BitmapDrawable(context.resources, bitmap), chain.request, DataSource.NETWORK)
            })
        }.build()
    )

    /** The width in pixels the picture is drawn at, [afterMs] after it arrived. */
    private fun drawnWidth(img: String, afterMs: Long, alone: Boolean = false): Int {
        compose.setContent {
            AppTheme(mode = "light", dynamicColor = false, pureBlack = false, fontPref = "inter") {
                // Two paragraphs above it, or it would be the lead picture and be drawn elsewhere.
                val above = "<p>A first paragraph, long enough to count as the opening of a story.</p>".repeat(2)
                val body = readerBody((if (alone) img else "$above$img<p>After.</p>").byteInputStream(), "https://example.org/story")
                LazyColumn { readerBodyText(body, "https://example.org/story", R.drawable.placeholder_article_light) {} }
            }
        }
        compose.waitForIdle()
        // By hand from here: the fade runs on the system's clock, which stands still in a test, and would never be done.
        compose.mainClock.autoAdvance = false
        arrived.complete(Unit)
        repeat(20) { frame(); Thread.sleep(10) }
        // The fade starts with the first drawing of it.
        draw()
        ShadowSystemClock.advanceBy(Duration.ofMillis(afterMs))
        repeat(2) { frame() }
        val shot = draw()
        return (0 until shot.height).maxOf { y ->
            (0 until shot.width).count { x ->
                val c = shot.getPixel(x, y)
                Color.red(c) > 200 && Color.blue(c) > 200 && Color.green(c) < 130
            }
        }
    }

    private fun draw(): Bitmap {
        val file = folder.root.resolve("drawn.png")
        compose.onRoot().captureRoboImage(file.path, RoborazziOptions(taskType = RoborazziTaskType.Record))
        return BitmapFactory.decodeFile(file.path)
    }

    private fun frame() {
        ShadowLooper.idleMainLooper()
        compose.mainClock.advanceTimeByFrame()
    }

    @After
    fun close() = Coil.reset()

    /** It was drawn at 56 % of its width, in the shape of the loading picture, until it was drawn anew. */
    @Test
    fun `a square picture has its full width as soon as it is there`() {
        pictures(800, 800)
        assertEquals(800, drawnWidth("""<img src="https://example.org/a.jpg" width="800" height="800">""", afterMs = 80))
    }

    /** A gallery's preview: 165 of the page's pixels are 330 of this phone's, as in a browser. */
    @Test
    fun `a small picture is as large as its page says`() {
        pictures(165, 165)
        assertEquals(330, drawnWidth("""<img src="https://example.org/a.jpg" width="165" height="165">""", afterMs = 300))
    }

    /** What the page says counts up to twice the pixels the file has. */
    @Test
    fun `an avatar that claims to be a photograph stays small`() {
        pictures(96, 96)
        assertEquals(192, drawnWidth("""<img src="https://example.org/a.jpg" width="1200" height="1200">""", afterMs = 300))
    }

    @Test
    fun `without a stated size a small picture keeps its own`() {
        pictures(96, 96)
        assertEquals(96, drawnWidth("""<img src="https://example.org/a.jpg">""", afterMs = 300))
    }

    /** At its own size xkcd's words couldn't be read: a pixel of it to each of the page's, as in a browser (Szept 1167). */
    @Test
    fun `a comic is as large as a browser draws it`() {
        pictures(300, 200)
        assertEquals(600, drawnWidth("""<img src="https://example.org/a.png" title="A second joke, for the mouse.">""", afterMs = 300, alone = true))
    }

    /** What the reader shows for a picture the server refuses. */
    private fun refused(html: String): Int {
        Coil.setImageLoader(ImageLoader.Builder(context).components {
            add(Interceptor { chain -> ErrorResult(null, chain.request, IllegalStateException("BitmapFactory returned a null bitmap.")) })
        }.build())
        compose.setContent {
            AppTheme(mode = "light", dynamicColor = false, pureBlack = false, fontPref = "inter") {
                val body = readerBody("${"<p>A paragraph, long enough to count as the opening of a story.</p>".repeat(2)}$html<p>After.</p>".byteInputStream(), "https://example.org/story")
                LazyColumn { readerBodyText(body, "https://example.org/story", R.drawable.placeholder_article_light) {} }
            }
        }
        compose.waitForIdle()
        assertEquals(0, compose.onAllNodesWithContentDescription("A preview").fetchSemanticsNodes().size)
        return compose.onAllNodesWithContentDescription(context.getString(R.string.touch_to_play_video)).fetchSemanticsNodes().size
    }

    @Test
    fun `a video whose preview is refused can still be opened`() =
        assertEquals(1, refused("""<a href="https://youtu.be/dQw4w9WgXcQ"><img src="https://example.org/p.jpg" alt="A preview"></a>"""))

    @Test
    fun `another picture that is refused leaves nothing`() =
        assertEquals(0, refused("""<a href="https://example.org/shop"><img src="https://example.org/p.jpg" alt="A preview"></a>"""))

    /** A page that gives no size: the picture's own shape counts, not the loading picture's. */
    @Test
    fun `a tall picture without a stated size has its full width`() {
        pictures(800, 1000)
        assertEquals(800, drawnWidth("""<img src="https://example.org/a.jpg">""", afterMs = 80))
    }
}
