package com.saulhdev.feeder.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.unit.TextUnit

class TextComposer(
    val paragraphEmitter: (AnnotatedParagraphStringBuilder) -> Unit
) {
    val spanStack: MutableList<Span> = mutableListOf()

    /**
     * Set where a block has ended: the next words go below it, in whatever tag
     * they come. "Title" and the loose words after its heading were one word.
     */
    private var blockEnded = false

    /** A list item's bullet or number, until the item's first words. */
    private var marker: String? = null

    /** How many styles and links were open around the block that ended, or around the item. */
    private var openAround = 0

    // The identity of this will change - do not reference it in blocks
    var builder: AnnotatedParagraphStringBuilder = AnnotatedParagraphStringBuilder()

    fun terminateCurrentText() {
        if (builder.isEmpty()) {
            // Nothing to emit, and nothing to reset
            return
        }

        paragraphEmitter(builder)

        builder = AnnotatedParagraphStringBuilder()

        spanStack.forEach(::open)
    }

    private fun open(span: Span) {
        when (span) {
            is SpanWithStyle -> builder.pushStyle(span.spanStyle)
            is SpanWithAnnotation -> builder.pushStringAnnotation(
                tag = span.tag,
                annotation = span.annotation
            )

            is SpanWithComposableStyle -> builder.pushComposableStyle(span.lineHeight, span.spanStyle)
            is SpanWithVerbatim -> builder.pushVerbatimTtsAnnotation(span.verbatim)
        }
    }

    /** After a block too: the page's line breaks between two blocks are no blank. */
    val endsWithWhitespace: Boolean
        get() = blockEnded || builder.endsWithWhitespace

    fun ensureDoubleNewline() {
        blockEnded = false
        builder.ensureDoubleNewline()
    }

    /** Starts a line of its own, close under the words before it. */
    fun ensureSingleNewline() {
        blockEnded = false
        builder.ensureSingleNewline()
    }

    /** Whatever words come next belong below those so far. */
    fun endBlock() {
        blockEnded = true
        openAround = if (marker == null) spanStack.size else minOf(openAround, spanStack.size)
    }

    /**
     * Puts [text] in front of the next words, right beside them: the item may
     * open with a paragraph, and the bullet stood alone above it; or with a
     * picture, or hold no words at all. [dropMarker] when the item is done.
     */
    fun putBeforeWords(text: String) {
        marker = text
        openAround = spanStack.size
    }

    fun dropMarker() {
        marker = null
    }

    /**
     * What is due before words: the gap under the block that ended, and the
     * item's marker. Outside the styles and the link opened since, or a bullet
     * would be underlined with the link it stands beside.
     */
    fun startWords() {
        if (!blockEnded && marker == null) return
        val around = openAround.coerceAtMost(spanStack.size)
        val inside = spanStack.drop(around)
        val (composable, plain) = spanStack.take(around).partition { it is SpanWithComposableStyle }
        repeat(inside.count { it is SpanWithComposableStyle }) { builder.popComposableStyle(composable.size) }
        if (inside.any { it !is SpanWithComposableStyle }) builder.pop(plain.size)
        if (blockEnded) ensureDoubleNewline()
        marker?.let(builder::append)
        marker = null
        inside.forEach(::open)
    }

    /** White space after a block, or on an empty line, is the page's own layout, and is left out. */
    fun append(text: String) {
        if (text.isNotBlank()) startWords() else if (blockEnded || builder.endsWithEmptyLine) return
        builder.append(text)
    }

    /** A listing's text, as it is: its white space is the code's own indents. Only the line break between two blocks isn't. */
    fun appendAsIs(text: String) {
        if (blockEnded && text.isBlank() && '\n' in text) return
        startWords()
        builder.append(text)
    }

    fun append(char: Char) =
        builder.append(char)

    /**
     * A line break the page asked for. None at the start of a text, where a
     * picture ends its line anyway, and never more than one empty line: pages
     * put breaks around icons that aren't drawn, and a row of those left half
     * a screen of nothing.
     */
    fun breakLine() {
        if (!builder.isEmpty() && !builder.endsWithEmptyLine) builder.append('\n')
    }

    /** Ends the text here, for a table or a listing to go below it. An item that opens with one keeps its number, above it. */
    fun <R> appendTable(block: () -> R): R {
        if (marker != null) startWords()
        terminateCurrentText()
        return block()
    }

    fun <R> appendImage(
        link: String? = null,
        onLinkClick: (String) -> Unit,
        block: (
            onClick: (() -> Unit)?
        ) -> R
    ): R {
        val url = link ?: findClosestLink()
        builder.ensureDoubleNewline()
        terminateCurrentText()
        val onClick: (() -> Unit)? = if (url?.isNotBlank() == true) {
            {
                onLinkClick(url)
            }
        } else {
            null
        }
        return block(onClick)
    }

    fun pop(index: Int) =
        builder.pop(index)

    fun pushStyle(style: SpanStyle): Int =
        builder.pushStyle(style)

    fun pushStringAnnotation(tag: String, annotation: String): Int =
        builder.pushStringAnnotation(tag = tag, annotation = annotation)

    fun pushComposableStyle(lineHeight: (@Composable () -> TextUnit)? = null, style: @Composable () -> SpanStyle): Int =
        builder.pushComposableStyle(lineHeight, style)

    fun popComposableStyle(index: Int) =
        builder.popComposableStyle(index)

    /** The link the text being composed sits in, if any: what a picture inside it points to. */
    fun currentLink(): String? = findClosestLink()

    private fun findClosestLink(): String? {
        for (span in spanStack.reversed()) {
            if (span is SpanWithAnnotation && span.tag == "URL") {
                return span.annotation
            }
        }
        return null
    }
}

inline fun <R : Any> TextComposer.withParagraph(
    crossinline block: TextComposer.() -> R
): R {
    ensureDoubleNewline()
    return block(this).also { endBlock() }
}

inline fun <R : Any> TextComposer.withStyle(
    style: SpanStyle,
    crossinline block: TextComposer.() -> R
): R {
    spanStack.add(SpanWithStyle(style))
    val index = pushStyle(style)
    return try {
        block()
    } finally {
        pop(index)
        spanStack.removeAt(spanStack.size - 1)
    }
}

inline fun <R : Any> TextComposer.withComposableStyle(
    noinline style: @Composable () -> SpanStyle,
    /** For lines of their own only: the height they get instead of the text's. */
    noinline lineHeight: (@Composable () -> TextUnit)? = null,
    crossinline block: TextComposer.() -> R
): R {
    spanStack.add(SpanWithComposableStyle(style, lineHeight))
    val index = pushComposableStyle(lineHeight, style)
    return try {
        block()
    } finally {
        popComposableStyle(index)
        spanStack.removeAt(spanStack.size - 1)
    }
}

inline fun <R : Any> TextComposer.withAnnotation(
    tag: String,
    annotation: String,
    crossinline block: TextComposer.() -> R
): R {
    spanStack.add(SpanWithAnnotation(tag = tag, annotation = annotation))
    val index = pushStringAnnotation(tag = tag, annotation = annotation)
    return try {
        block()
    } finally {
        pop(index)
        spanStack.removeAt(spanStack.size - 1)
    }
}

sealed class Span

data class SpanWithStyle(
    val spanStyle: SpanStyle
) : Span()

data class SpanWithAnnotation(
    val tag: String,
    val annotation: String
) : Span()

data class SpanWithComposableStyle(
    val spanStyle: @Composable () -> SpanStyle,
    val lineHeight: (@Composable () -> TextUnit)? = null,
) : Span()

data class SpanWithVerbatim(
    val verbatim: String
) : Span()
