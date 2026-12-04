package com.saulhdev.feeder

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.saulhdev.feeder.manager.glance.GlanceState
import com.saulhdev.feeder.manager.glance.GlanceWeather
import com.saulhdev.feeder.ui.components.ChoiceButtons
import com.saulhdev.feeder.ui.overlay.GlanceRow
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
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Every label in the glance row and every choice row, in every language, at
 * normal and at larger text: none may be cut off (owner, 4 December 2026,
 * before 1.0.8: "make sure all the translations survive, no cropping").
 *
 * Compose reports a text that does not fit its space as visual overflow, so
 * this checks what the screen would actually draw, not a guess from lengths.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class LabelsFitTest(private val language: String, private val fontScale: Float) {

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0} at {1}")
        fun cases(): List<Array<Any>> =
            listOf("en", "fr", "pl", "es", "pt-rPT", "de", "pt-rBR", "it", "uk", "ru")
                .flatMap { listOf(arrayOf<Any>(it, 1.0f), arrayOf<Any>(it, 1.3f)) }

        /** One code per weather label, from weatherLook. */
        private val CODES = listOf(0, 1, 3, 45, 51, 61, 71, 80, 85, 95, 999)
    }

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun language() {
        RuntimeEnvironment.setQualifiers("$language-w400dp-h800dp-xhdpi")
        RuntimeEnvironment.setFontScale(fontScale)
    }

    private fun weather(code: Int, day: Boolean): GlanceWeather {
        val now = LocalDateTime.now(ZoneOffset.UTC)
        val f = DateTimeFormatter.ISO_LOCAL_DATE_TIME
        val soon = now.plusHours(2).format(f)
        val later = now.plusHours(10).format(f)
        return GlanceWeather(
            place = "Dún Laoghaire, Ireland",
            temperatureC = -12.0,
            weatherCode = code,
            utcOffsetSeconds = 0,
            sunrises = listOf(if (day) later else soon),
            sunsets = listOf(if (day) soon else later),
            fetchedAt = System.currentTimeMillis(),
            precipitationChance = 80,
        )
    }

    private fun cutOff(): List<String> =
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes().mapNotNull { node ->
                val results = mutableListOf<TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
                // Cut short: every label here ends in "…" when it does not fit.
                // Compose's own overflow flags fire for every chip label, even
                // "0", so they cannot be used.
                results.firstOrNull()?.takeIf { r ->
                    (0 until r.lineCount).any { r.isLineEllipsized(it) }
                }?.layoutInput?.text?.text
            }.distinct()

    @Test
    fun `glance row and choice rows fit`() {
        compose.setContent {
            AppTheme(mode = "light", dynamicColor = false, pureBlack = false, fontPref = "inter") {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    GlanceRow(GlanceState(enabled = true), onSetLocation = {})
                    CODES.forEachIndexed { i, code ->
                        GlanceRow(
                            GlanceState(enabled = true, placeName = "Dún Laoghaire", weather = weather(code, day = i % 2 == 0), readToday = 128),
                            onSetLocation = {},
                        )
                    }
                    Column(Modifier.width(290.dp)) {
                        listOf(
                            listOf(R.string.choice_theme_system, R.string.choice_theme_light, R.string.choice_theme_dark),
                            listOf(R.string.choice_font_inter, R.string.choice_font_system),
                            listOf(R.string.choice_time_relative, R.string.choice_time_clock, R.string.choice_time_both),
                            listOf(R.string.reader_text_small, R.string.reader_text_default, R.string.reader_text_large, R.string.reader_text_larger),
                            listOf(R.string.choice_open_reader, R.string.choice_open_tab, R.string.choice_open_browser),
                            listOf(R.string.choice_read_keep, R.string.choice_read_fade, R.string.choice_read_hide),
                        ).forEach { ids ->
                            ChoiceButtons(
                                options = ids.associate { it.toString() to stringResource(it) },
                                selected = ids.first().toString(),
                                onSelect = {},
                            )
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val cut = cutOff()
        println("LabelsFit $language at $fontScale: ${if (cut.isEmpty()) "all fit" else cut.joinToString(" | ")}")
        assertTrue("Cut off in $language at ${fontScale}x: $cut", cut.isEmpty())
    }
}
