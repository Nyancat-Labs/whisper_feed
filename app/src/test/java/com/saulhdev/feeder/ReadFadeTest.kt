package com.saulhdev.feeder

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.materialkolor.dynamicColorScheme
import com.saulhdev.feeder.ui.overlay.PICTURE_FADE
import com.saulhdev.feeder.ui.overlay.READ_ALPHA
import com.saulhdev.feeder.ui.overlay.isCardFaded
import com.saulhdev.feeder.ui.overlay.isHeadlineMuted
import java.io.File
import org.junit.Assert.assertFalse
import com.saulhdev.feeder.ui.theme.WhisperCobalt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A read card fades, but its text stays readable: 4.5:1 or better, what
 * Android asks of small text. At 55% for the whole card it was not.
 */
class ReadFadeTest {

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance() + 0.05
        val lb = b.luminance() + 0.05
        return maxOf(la, lb) / minOf(la, lb)
    }

    /** The card drawn at [READ_ALPHA] over the feed's background. */
    private fun faded(c: Color, bg: Color) = c.copy(alpha = READ_ALPHA).compositeOver(bg)

    @Test
    fun `a read card's headline and summary pass contrast, light, dark and black`() {
        listOf(false, true).forEach { dark ->
            val scheme = dynamicColorScheme(seedColor = WhisperCobalt, isDark = dark, isAmoled = false)
            val backgrounds = if (dark) listOf(scheme.background, Color.Black) else listOf(scheme.background)
            backgrounds.forEach { bg ->
                val panel = faded(scheme.surfaceContainer, bg)
                listOf("headline" to scheme.onSurface, "summary" to scheme.onSurfaceVariant).forEach { (what, text) ->
                    val ratio = contrast(faded(text.compositeOver(scheme.surfaceContainer), bg), panel)
                    assertTrue("$what, dark=$dark, bg=$bg: $ratio", ratio >= 4.5)
                }
            }
        }
    }

    @Test
    fun `the picture fades to about half, further than the text`() {
        val picture = READ_ALPHA * PICTURE_FADE
        assertTrue(picture in 0.45f..0.55f)
        assertTrue(READ_ALPHA >= 0.75f)
    }

    @Test
    fun `a read headline is muted, and passes contrast with and without a skipped source's fade`() {
        // Szept 832: read mutes the headline to onSurfaceVariant; a skipped
        // source fades the card. Both can apply at once.
        listOf(false, true).forEach { dark ->
            val scheme = dynamicColorScheme(seedColor = WhisperCobalt, isDark = dark, isAmoled = false)
            val backgrounds = if (dark) listOf(scheme.background, Color.Black) else listOf(scheme.background)
            backgrounds.forEach { bg ->
                // List and Mosaic: straight on the background.
                val plain = contrast(scheme.onSurfaceVariant, scheme.background)
                assertTrue("muted headline on the background, dark=$dark: $plain", plain >= 4.5)
                // Cards and Magazine: on the panel, unfaded.
                val panel = contrast(scheme.onSurfaceVariant, scheme.surfaceContainer)
                assertTrue("muted headline on the panel, dark=$dark: $panel", panel >= 4.5)
                // Read and from a skipped source: muted and faded.
                val both = contrast(
                    faded(scheme.onSurfaceVariant.compositeOver(scheme.surfaceContainer), bg),
                    faded(scheme.surfaceContainer, bg),
                )
                assertTrue("muted and faded, dark=$dark, bg=$bg: $both", both >= 4.5)
                // And still told apart from an unread headline.
                assertTrue(scheme.onSurfaceVariant != scheme.onSurface)
            }
        }
    }

    @Test
    fun `read mutes the headline and leaves the card, skipped fades the card`() {
        val card = File("src/main/java/com/saulhdev/feeder/ui/overlay/ArticleCard.kt").readText()
        assertTrue("the card fade is back on read articles", card.contains("val faded = dimSource\n"))
        assertTrue(card.contains("isHeadlineMuted(dimRead && item.article.readAt != 0L, pinned = item.pinned)"))
        // Every shape's headline takes the muted colour.
        assertEquals(4, Regex("""text = item.contentTitle,""").findAll(card).count())
        assertEquals(4, Regex("""color = headlineColor\(\),""").findAll(card).count())
        assertTrue(isHeadlineMuted(read = true, pinned = false))
        assertFalse("a pin mutes for having been seen", isHeadlineMuted(read = true, pinned = true))
        assertFalse(isHeadlineMuted(read = false, pinned = false))
        assertTrue(isCardFaded(faded = true, pinned = false))
    }
}
