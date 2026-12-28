package com.handscript.app.handwriting.render

import com.handscript.app.document.pdf.Grid

internal data class TableBlock(val grid: Grid, val letters: List<Letter>) {
    val height get() = grid.ys.last()
}

private data class CellWord(val letters: List<Letter>) {
    val width = letters.sumOf { it.advance.toDouble() }.toFloat()
}

private data class TableRow(val height: Float, val letters: List<Letter>)

/** Wrap at word boundaries, keep times together and repeat the header on each new page. */
internal fun wrapTable(
    rows: List<List<String>>, start: Int, size: Float, available: Float, pitch: Float, pageHeight: Float,
    shape: (String, Int) -> List<Letter>
): List<TableBlock> {
    val space = size * .44f
    val padding = size * .58f
    var offset = start
    val tokens = Regex("""\S+""")
    val cells = rows.map { row ->
        row.map { text ->
            val words = tokens.findAll(text).map { token ->
                CellWord(shape(token.value, offset + token.range.first))
            }.toList()
            offset += text.length + 1
            words
        }
    }
    val columns = rows.first().indices
    val widths = columns.map { col ->
        val natural = cells.maxOf { row ->
            val words = row[col]
            words.sumOf { it.width.toDouble() }.toFloat() + (words.size - 1) * space
        }
        maxOf(natural + padding * 2, 2.7f * size)
    }
    val blocks = mutableListOf<TableBlock>()
    var next = 1
    while (next < widths.size) {
        val selected = mutableListOf(0, next++)
        // Allow verbose headings to wrap before dropping a column.
        val minWidth = minOf(5.5f * size, available / widths.size.coerceAtMost(4))
        fun desired(col: Int) = minOf(widths[col], minWidth)
        var used = desired(0) + desired(selected.last())
        while (next < widths.size && used + desired(next) <= available) {
            used += desired(next)
            selected += next++
        }
        val spare = (available - used).coerceAtLeast(0f)
        val need = selected.sumOf { (widths[it] - desired(it)).toDouble() }.toFloat()
        val xs = selected.runningFold(0f) { edge, col ->
            edge + desired(col) + if (need <= spare) widths[col] - desired(col)
            else spare * (widths[col] - desired(col)) / need
        }
        val shaped = cells.map { row ->
            val letters = mutableListOf<Letter>()
            var lastLine = 0
            selected.forEachIndexed { index, col ->
                val left = xs[index] + padding
                val right = xs[index + 1] - padding
                var x = left
                var line = 0
                for (word in row[col]) {
                    if (x > left && x + word.width > right + .01f) {
                        line++
                        x = left
                    }
                    val scale = minOf(1f, (right - left) / word.width.coerceAtLeast(.1f))
                    for (letter in word.letters) {
                        val pose = letter.pose.copy(width = letter.pose.width * scale)
                        letters += letter.copy(x = x, baseline = size * 1.18f + pitch * line, pose = pose)
                        x += letter.advance * scale
                    }
                    x += space
                }
                lastLine = maxOf(lastLine, line)
            }
            TableRow(size * 1.83f + pitch * lastLine, letters)
        }
        var body = 1
        do {
            val ys = mutableListOf(0f, shaped.first().height)
            val letters = shaped.first().letters.toMutableList()
            while (body < shaped.size) {
                val row = shaped[body]
                if (ys.size > 2 && ys.last() + row.height > pageHeight) break
                require(ys.last() + row.height <= pageHeight) { "Table row exceeds page" }
                letters += row.letters.map { it.copy(baseline = it.baseline + ys.last()) }
                ys += ys.last() + row.height
                body++
            }
            blocks += TableBlock(Grid(xs, ys), letters)
        } while (body < shaped.size)
    }
    return blocks
}
