package com.nunziotech.koradest.core.payslip

import kotlin.math.abs

internal class ColumnAxis<T>(private val centers: Map<T, Double>) {

    fun nearest(cell: TextRun): T? {
        val center = (cell.x + cell.right) / 2.0
        return centers.minByOrNull { abs(it.value - center) }?.key
    }

    val isEmpty: Boolean get() = centers.isEmpty()

    companion object {
        fun <T> from(row: TextRow, labels: Map<String, T>): ColumnAxis<T> {
            val centers = HashMap<T, Double>()
            row.cells.forEach { cell ->
                labels[cell.text.trim().lowercase()]?.let { centers[it] = (cell.x + cell.right) / 2.0 }
            }
            return ColumnAxis(centers)
        }
    }
}
