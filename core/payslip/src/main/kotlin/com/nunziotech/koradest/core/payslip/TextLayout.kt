package com.nunziotech.koradest.core.payslip

data class TextRun(
    val page: Int,
    val x: Double,
    val y: Double,
    val size: Double,
    val text: String,
) {
    val width: Double get() = GlyphMetrics.width(text, size)
    val right: Double get() = x + width
}

data class TextRow(
    val page: Int,
    val y: Double,
    val cells: List<TextRun>,
) {
    val text: String get() = cells.joinToString(" ") { it.text }
}

internal object GlyphMetrics {

    fun width(text: String, size: Double): Double = text.sumOf { advance(it) } * size

    fun advance(char: Char): Double = when {
        char.isDigit() -> 0.556
        char == ',' || char == '.' || char == ' ' || char == ':' || char == ';' || char == '\'' || char == 'i' || char == 'l' || char == 'I' -> 0.278
        char == '/' || char == '-' || char == '(' || char == ')' -> 0.333
        char.isUpperCase() -> 0.667
        char == 'm' || char == 'w' -> 0.833
        else -> 0.5
    }
}

internal object RowAssembler {

    private const val RowTolerance = 2.0
    private const val CellGapFactor = 0.9

    fun assemble(runs: List<TextRun>): List<TextRow> {
        val rows = ArrayList<TextRow>()
        runs.groupBy { it.page }.toSortedMap().forEach { (page, pageRuns) ->
            val sorted = pageRuns.sortedByDescending { it.y }
            val buckets = ArrayList<MutableList<TextRun>>()
            var bucketY = Double.NaN
            sorted.forEach { run ->
                if (buckets.isEmpty() || kotlin.math.abs(run.y - bucketY) > RowTolerance) {
                    buckets.add(mutableListOf(run))
                    bucketY = run.y
                } else {
                    buckets.last().add(run)
                }
            }
            buckets.forEach { bucket ->
                val cells = mergeCells(bucket.sortedBy { it.x })
                rows.add(TextRow(page, bucket.first().y, cells))
            }
        }
        return rows
    }

    private fun mergeCells(ordered: List<TextRun>): List<TextRun> {
        val merged = ArrayList<TextRun>()
        ordered.forEach { run ->
            val previous = merged.lastOrNull()
            if (previous != null && run.x - previous.right < CellGapFactor * previous.size) {
                val glue = if (run.x - previous.right > 0.1 * previous.size) " " else ""
                merged[merged.lastIndex] = previous.copy(text = previous.text + glue + run.text)
            } else {
                merged.add(run)
            }
        }
        return merged
    }
}
