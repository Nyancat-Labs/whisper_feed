package com.saulhdev.feeder.ui.components

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp

/**
 * One line of text that shrinks rather than being cut off.
 *
 * Text that fits is drawn at its normal size, so English and anything short
 * look exactly as before. Longer text steps down by half a point until it
 * fits, to [minFontSize]; only past that does it end in "…".
 *
 * First the choice buttons ("Ogromny", "Przeglądarka" in Polish, owner's test
 * of ad1998b), then the glance chips, where a test of every language found
 * "Set location" cut in English and most weather words cut in Polish and
 * German (4 December 2026).
 */
@Composable
internal fun FittedText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    minFontSize: TextUnit = 9.sp,
    fontWeight: FontWeight? = null,
) {
    val full = if (style.fontSize.isSpecified) style.fontSize else 14.sp
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = color, fontWeight = fontWeight ?: style.fontWeight),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(minFontSize = minFontSize, maxFontSize = full, stepSize = 0.5.sp),
    )
}
