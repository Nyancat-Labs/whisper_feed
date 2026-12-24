package com.saulhdev.feeder.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.text.BreakIterator

/**
 * A table in an article: each row as tall as its tallest cell, its columns as
 * [columnWidths] says. One that is wider than the page moves sideways under a
 * finger; its columns were squeezed until words broke in the middle (Szept 1023).
 *
 * The lines are drawn behind a row, not laid out in it. As dividers they had
 * to know the row's height before its cells were laid out, and an article's
 * picture can't be asked that: one in a cell would crash the page.
 */
@Composable
fun Table(
    rows: List<List<TableCell>>
) {
    val line = MaterialTheme.colorScheme.outline
    val aligned = remember(rows) { withoutBlankColumns(withSpannedRows(rows)) }
    val words = MaterialTheme.typography.bodyMedium
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        val room = maxWidth - EDGE * 2
        val columns = remember(aligned, room, words, density) {
            columnWidths(aligned, room.value) { text ->
                with(density) { measurer.measure(text, words, softWrap = false).size.width.toDp().value }
            }
        }
        val wide = columns.sum().dp > room + 1.dp
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(1.dp, line)
        ) {
            val sideways = rememberScrollState()
            Column(
                modifier = Modifier
                    .padding(EDGE)
                    .then(if (wide) Modifier.goesOn(sideways).horizontalScroll(sideways).width(columns.sum().dp) else Modifier)
            ) {
                aligned.forEachIndexed { ri, row ->
                    val cells = widthsOf(row, columns)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .cellLines(row, cells, line, above = ri > 0)
                    ) {
                        row.forEachIndexed { at, cell ->
                            Column(
                                modifier = Modifier
                                    .weight(cells[at])
                                    .padding(CELL_PADDING),
                            ) {
                                cell.content.forEach { block -> block() }
                            }
                        }
                    }
                }
            }
        }
    }
}

private val EDGE = 1.dp
private val CELL_PADDING = 8.dp
private val SHADE = 20.dp

/** A shade at the side where there is more to see: a column can end just where the page does, and nothing else would tell. */
@Composable
private fun Modifier.goesOn(state: ScrollState): Modifier {
    val shade = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
    return drawWithContent {
        drawContent()
        val wide = SHADE.toPx()
        fun shadeAt(right: Boolean) {
            val from = if (right) size.width - wide else wide
            val to = if (right) size.width else 0f
            drawRect(
                Brush.horizontalGradient(listOf(Color.Transparent, shade), startX = from, endX = to),
                topLeft = Offset(minOf(from, to), 0f),
                size = Size(wide, size.height),
            )
        }
        val ltr = layoutDirection == LayoutDirection.Ltr
        if (state.canScrollForward) shadeAt(right = ltr)
        if (state.canScrollBackward) shadeAt(right = !ltr)
    }
}

/** Lines between the cells of a row, as wide as [widths] says, and [above] each but one that goes on from the row before. */
private fun Modifier.cellLines(row: List<TableCell>, widths: List<Float>, color: Color, above: Boolean): Modifier = drawBehind {
    val whole = widths.sum()
    fun edge(along: Float): Float =
        (size.width * along / whole).let { if (layoutDirection == LayoutDirection.Rtl) size.width - it else it }

    var along = 0f
    row.forEachIndexed { at, cell ->
        val start = edge(along)
        if (at > 0) drawLine(color, Offset(start, 0f), Offset(start, size.height), 1.dp.toPx())
        along += widths[at]
        if (above && !cell.fromAbove) drawLine(color, Offset(start, 0f), Offset(edge(along), 0f), 1.dp.toPx())
    }
}

private fun widthsOf(row: List<TableCell>, columns: List<Float>): List<Float> {
    var column = 0
    return row.map { cell -> columns.subList(column, column + cell.colspan).sum().also { column += cell.colspan } }
}

/**
 * How wide the columns of [rows] are, in dp, with [room] for all of them;
 * [measure] says how wide a text is on one line.
 *
 * Equally wide, as long as every word has the room for that. Otherwise each
 * has what its longest word needs, and the ones with more to say share what is
 * left. Where even the words are too much for the page, the table has to be
 * moved sideways anyway, and a column of sentences may as well have a width
 * they can be read in.
 */
internal fun columnWidths(rows: List<List<TableCell>>, room: Float, measure: (String) -> Float): List<Float> {
    val count = rows.maxOfOrNull { row -> row.sumOf { it.colspan } } ?: return emptyList()
    // Not laid out yet: a list can ask before it knows how wide it is.
    if (room <= 0f || room.isInfinite()) return List(count) { 1f }
    val ends = BreakIterator.getLineInstance()
    val longestWord = Array(count) { "" }
    val longestText = Array(count) { "" }
    val picture = FloatArray(count)
    for (row in rows) {
        var column = 0
        for (cell in row) {
            if (cell.colspan == 1) {
                wordsOf(cell.text, ends).forEach { if (it.length > longestWord[column].length) longestWord[column] = it }
                if (cell.text.length > longestText[column].length) longestText[column] = cell.text
                picture[column] = maxOf(picture[column], cell.picture)
            }
            column += cell.colspan
        }
    }
    val around = CELL_PADDING.value * 2
    // The longest word is not always the widest, and some stand in bold.
    fun wide(text: String) = if (text.isEmpty()) 0f else measure(text) * 1.1f
    // In letters, so that it grows with the size of the text; more than the page has cannot be read either.
    val enough = minOf(measure("n".repeat(ENOUGH_LETTERS)), room - around)
    val word = List(count) { maxOf(minOf(wide(longestWord[it]), enough), picture[it]) + around }
    if (word.all { it <= room / count }) return List(count) { room / count }

    val text = List(count) { maxOf(word[it], wide(longestText[it].take(LONGEST_LINE)) + around) }
    val left = room - word.sum()
    if (left < 0) return List(count) { maxOf(word[it], minOf(text[it], enough + around)) }
    val more = List(count) { text[it] - word[it] }
    val all = more.sum()
    return List(count) { word[it] + if (all > 0) left * more[it] / all else left / count }
}

/**
 * Room for the longest words, not for a web address, which would make a column
 * that never ends. A column of sentences has it too, in a table that is moved
 * sideways.
 */
private const val ENOUGH_LETTERS = 20

/** More of a text need not be measured to know that it is long. */
private const val LONGEST_LINE = 400

/** The parts of [text] that stay on one line, as [ends] finds them: Japanese has no blanks between its words. */
private fun wordsOf(text: String, ends: BreakIterator): List<String> {
    ends.setText(text)
    val words = mutableListOf<String>()
    var start = ends.first()
    var end = ends.next()
    while (end != BreakIterator.DONE) {
        words += text.substring(start, end).trim()
        start = end
        end = ends.next()
    }
    return words
}

/**
 * [rows] with a blank cell wherever one of a row above reaches down, so that
 * what follows stays in its own column. A row with nothing at all goes.
 */
internal fun withSpannedRows(rows: List<List<TableCell>>): List<List<TableCell>> {
    class Reaching(val column: Int, val colspan: Int, var rows: Int)

    var reaching = listOf<Reaching>()
    return rows.map { row ->
        val above = reaching.sortedBy { it.column }.toMutableList()
        val here = mutableListOf<Reaching>()
        val cells = mutableListOf<TableCell>()
        var column = 0
        fun goOn(all: Boolean = false) {
            while (above.isNotEmpty() && (all || above.first().column <= column)) {
                val cell = above.removeAt(0)
                cells += TableCell(colspan = cell.colspan, fromAbove = true)
                column += cell.colspan
            }
        }
        for (cell in row) {
            goOn()
            if (cell.rowspan > 1) here += Reaching(column, cell.colspan, cell.rowspan)
            cells += cell
            column += cell.colspan
        }
        goOn(all = true)
        reaching = (reaching + here).onEach { it.rows-- }.filter { it.rows > 0 }
        cells
    }.filter { row -> row.any { it.content.isNotEmpty() } }
}

/**
 * [rows] less the columns that are blank from top to bottom, which pages use
 * to keep others apart, and each as long as the longest: a row with a cell too
 * few drew the rest wider, out of line with those above.
 */
internal fun withoutBlankColumns(rows: List<List<TableCell>>): List<List<TableCell>> {
    val used = BooleanArray(rows.maxOfOrNull { row -> row.sumOf { it.colspan } } ?: return rows)
    val filled = mutableListOf<IntRange>()
    for (row in rows) {
        var column = 0
        for (cell in row) {
            if (cell.content.isNotEmpty()) filled += column until column + cell.colspan
            column += cell.colspan
        }
    }
    // The narrow ones first: a heading over two columns needs only one that has something in it.
    filled.sortedBy { it.last - it.first }.forEach { across -> if (across.none { used[it] }) used[across.first] = true }
    return rows.map { row ->
        var column = 0
        val cells = row.mapNotNull { cell ->
            val left = (column until column + cell.colspan).count { used[it] }
            column += cell.colspan
            if (left > 0) cell.copy(colspan = left) else null
        }
        val missing = (column until used.size).count { used[it] }
        if (missing > 0) cells + TableCell(colspan = missing) else cells
    }
}

data class TableCell(
    val content: List<@Composable () -> Unit> = emptyList(),
    val colspan: Int = 1,
    val rowspan: Int = 1,
    /** Stands under a cell that is more than one row tall. */
    val fromAbove: Boolean = false,
    /** Its words, and how wide a picture in it is at least, in dp: for the width of its column. */
    val text: String = "",
    val picture: Float = 0f,
)
