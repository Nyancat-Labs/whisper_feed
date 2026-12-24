package com.saulhdev.feeder.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * A table in an article: its columns equally wide, each row as tall as its
 * tallest cell.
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
    val aligned = remember(rows) { withSpannedRows(rows) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, line)
    ) {
        Column(
            modifier = Modifier.padding(1.dp)
        ) {
            aligned.forEachIndexed { ri, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .cellLines(row, line, above = ri > 0)
                ) {
                    row.forEach { cell ->
                        Column(
                            modifier = Modifier
                                .weight(cell.colspan.toFloat())
                                .padding(8.dp),
                        ) {
                            cell.content.forEach { block -> block() }
                        }
                    }
                }
            }
        }
    }
}

/** Lines between the cells of a row, and [above] each but one that goes on from the row before. */
private fun Modifier.cellLines(row: List<TableCell>, color: Color, above: Boolean): Modifier = drawBehind {
    val columns = row.sumOf { it.colspan }
    fun edge(column: Int): Float {
        val along = size.width * column / columns
        return if (layoutDirection == LayoutDirection.Rtl) size.width - along else along
    }

    var column = 0
    for (cell in row) {
        val start = edge(column)
        if (column > 0) drawLine(color, Offset(start, 0f), Offset(start, size.height), 1.dp.toPx())
        column += cell.colspan
        if (above && !cell.fromAbove) drawLine(color, Offset(start, 0f), Offset(edge(column), 0f), 1.dp.toPx())
    }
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

data class TableCell(
    val content: List<@Composable () -> Unit> = emptyList(),
    val colspan: Int = 1,
    val rowspan: Int = 1,
    /** Stands under a cell that is more than one row tall. */
    val fromAbove: Boolean = false,
)
