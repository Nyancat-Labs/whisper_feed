package com.saulhdev.feeder.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import java.text.Bidi

@Composable
inline fun WithBidiDeterminedLayoutDirection(
    paragraph: String,
    crossinline content: @Composable () -> Unit,
) {
    val bidi = Bidi(paragraph, Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT)

    if (bidi.baseIsLeftToRight()) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            content()
        }
    } else {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            content()
        }
    }
}

/**
 * Each paragraph in the direction of its own first letter.
 *
 * Without it Compose sets the whole text in the direction of the screen: an
 * Arabic headline on an English phone stood at the left, its closing quotation
 * mark at the wrong end, and a reader's text that opened with one English line
 * was all set from left to right (Szept 1192). For one short line, give the
 * text the full width as well, or it stays at the left.
 */
fun TextStyle.asWritten(): TextStyle = copy(textDirection = TextDirection.Content)
