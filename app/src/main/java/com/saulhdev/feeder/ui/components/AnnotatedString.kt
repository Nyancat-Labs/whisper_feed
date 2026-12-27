package com.saulhdev.feeder.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.VerbatimTtsAnnotation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit

class AnnotatedParagraphStringBuilder {
    // Private for a reason
    private val builder: AnnotatedString.Builder = AnnotatedString.Builder()

    private val poppedComposableStyles = mutableListOf<ComposableStyleWithStartEnd>()
    private val composableStyles = mutableListOf<ComposableStyleWithStartEnd>()
    val lastTwoChars: MutableList<Char> = mutableListOf()

    val length: Int
        get() = builder.length

    val endsWithWhitespace: Boolean
        get() {
            if (lastTwoChars.isEmpty()) {
                return true
            }
            lastTwoChars.peekLatest()?.let { latest ->
                // Non-breaking space (160) is not caught by trim or whitespace identification
                if (latest.isWhitespace() || latest.code == 160) {
                    return true
                }
            }

            return false
        }

    fun pushVerbatimTtsAnnotation(verbatim: String) =
        builder.pushTtsAnnotation(VerbatimTtsAnnotation(verbatim))

    fun pushStyle(style: SpanStyle): Int =
        builder.pushStyle(style = style)

    fun pop(index: Int) =
        builder.pop(index)

    fun pushStringAnnotation(tag: String, annotation: String): Int =
        builder.pushStringAnnotation(tag = tag, annotation = annotation)

    fun pushComposableStyle(
        lineHeight: (@Composable () -> TextUnit)? = null,
        style: @Composable () -> SpanStyle,
    ): Int {
        composableStyles.add(
            ComposableStyleWithStartEnd(
                style = style,
                start = builder.length,
                lineHeight = lineHeight,
            )
        )
        return composableStyles.lastIndex
    }

    fun popComposableStyle(
        index: Int
    ) {
        poppedComposableStyles.add(
            composableStyles.removeAt(index).copy(end = builder.length)
        )
    }

    fun append(text: String) {
        if (text.count() >= 2) {
            lastTwoChars.pushMaxTwo(text.secondToLast())
        }
        if (text.isNotEmpty()) {
            lastTwoChars.pushMaxTwo(text.last())
        }
        builder.append(text)
    }

    fun append(char: Char) {
        lastTwoChars.pushMaxTwo(char)
        builder.append(char)
    }

    @Composable
    fun toComposableAnnotatedString(): AnnotatedString {
        // On a copy: this runs at every redraw, and each one added the styles again.
        val styled = AnnotatedString.Builder(builder.toAnnotatedString())
        for (composableStyle in poppedComposableStyles) {
            styled.addStyle(
                style = composableStyle.style(),
                start = composableStyle.start,
                end = composableStyle.end
            )
        }
        for (composableStyle in composableStyles) {
            styled.addStyle(
                style = composableStyle.style(),
                start = composableStyle.start,
                end = builder.length
            )
        }
        val tall = (poppedComposableStyles + composableStyles.map { it.copy(end = builder.length) })
            .mapNotNull { span -> span.lineHeight?.let { Triple(span.start, span.end, it()) } }
        return withLineHeights(styled.toAnnotatedString(), tall)
    }

    fun toAnnotatedString(): AnnotatedString {
        return builder.toAnnotatedString()
    }
}

/** Whether the next words stand below an empty line. */
val AnnotatedParagraphStringBuilder.endsWithEmptyLine: Boolean
    get() = lastTwoChars.peekLatest() == '\n' && lastTwoChars.peekSecondLatest() == '\n'

fun AnnotatedParagraphStringBuilder.isEmpty() = lastTwoChars.isEmpty()
fun AnnotatedParagraphStringBuilder.isNotEmpty() = lastTwoChars.isNotEmpty()

fun AnnotatedParagraphStringBuilder.ensureDoubleNewline() {
    when {
        lastTwoChars.isEmpty() -> {
            // Nothing to do
        }

        length == 1 && lastTwoChars.peekLatest()?.isWhitespace() == true -> {
            // Nothing to do
        }

        length == 2 &&
                lastTwoChars.peekLatest()?.isWhitespace() == true &&
                lastTwoChars.peekSecondLatest()?.isWhitespace() == true -> {
            // Nothing to do
        }

        endsWithEmptyLine -> {
            // Nothing to do
        }

        lastTwoChars.peekLatest() == '\n' -> {
            append('\n')
        }

        else -> {
            append("\n\n")
        }
    }
}

fun AnnotatedParagraphStringBuilder.ensureSingleNewline() {
    when {
        lastTwoChars.isEmpty() -> {
            // Nothing to do
        }

        length == 1 && lastTwoChars.peekLatest()?.isWhitespace() == true -> {
            // Nothing to do
        }

        lastTwoChars.peekLatest() == '\n' -> {
            // Nothing to do
        }

        else -> {
            append('\n')
        }
    }
}

private fun CharSequence.secondToLast(): Char {
    if (count() < 2) {
        throw NoSuchElementException("List has less than two items.")
    }
    return this[lastIndex - 1]
}

private fun <T> MutableList<T>.pushMaxTwo(item: T) {
    this.add(0, item)
    if (count() > 2) {
        this.removeAt(size - 1)
    }
}

private fun <T> List<T>.peekLatest(): T? {
    return this.firstOrNull()
}

private fun <T> List<T>.peekSecondLatest(): T? {
    if (count() < 2) {
        return null
    }
    return this[1]
}

data class ComposableStyleWithStartEnd(
    val style: @Composable () -> SpanStyle,
    val start: Int,
    val end: Int = -1,
    val lineHeight: (@Composable () -> TextUnit)? = null,
)

/**
 * [text] with the lines of each range in [tall] (start, end, height) set at
 * that height. Only a paragraph has a line height, and one is drawn below the
 * other as if by a line break, so the break on either side of it goes.
 */
internal fun withLineHeights(text: AnnotatedString, tall: List<Triple<Int, Int, TextUnit>>): AnnotatedString {
    val out = AnnotatedString.Builder()
    var done = 0
    for ((from, to, height) in tall.sortedBy { it.first }) {
        if (from < done || text.text.substring(from, to).isBlank()) continue
        // Its whole lines, a bullet in front of it too.
        val start = text.text.lastIndexOf('\n', from - 1) + 1
        val last = text.text.substring(0, to).trimEnd('\n').length
        val end = text.text.indexOf('\n', last).let { if (it < 0) text.length else it }
        if (start < done) continue
        // Between two of them there is one break to leave out, not two.
        val top = if (start - 1 > done) start else done
        if (top > done) out.append(text.subSequence(done, top - 1))
        out.withStyle(ParagraphStyle(lineHeight = height)) { append(text.subSequence(top, end)) }
        done = minOf(end + 1, text.length)
    }
    if (done == 0) return text
    if (done < text.length) out.append(text.subSequence(done, text.length))
    return out.toAnnotatedString()
}