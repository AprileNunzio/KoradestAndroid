package com.nunziotech.koradest.core.payslip

import com.nunziotech.koradest.core.payslip.SyntheticLayout.Companion.left
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.Assert.assertEquals

class PdfTextLayoutTest {

    private fun document(): ByteArray = SyntheticLayout().apply {
        row(left(40.0, "Stipendio"), left(400.0, "1.234,56"))
        row(left(40.0, "TOTALE", true), left(400.0, "9,99"))
        newPage()
        row(left(40.0, "Seconda pagina"))
    }.build()

    @Test
    fun decodesEachFontWithItsOwnMap() {
        val rows = PdfTextLayout.rows(document())
        assertEquals(listOf("Stipendio 1.234,56", "TOTALE 9,99", "Seconda pagina"), rows.map { it.text })
    }

    @Test
    fun keepsColumnsAsSeparateCellsAndPagesInOrder() {
        val rows = PdfTextLayout.rows(document())
        assertEquals(listOf(1, 1, 2), rows.map { it.page })
        assertEquals(2, rows.first().cells.size)
        assertEquals(400.0, rows.first().cells.last().x, 0.01)
        assertTrue(rows.first().y > rows[1].y)
    }

    @Test
    fun returnsNothingForEmptyInput() {
        assertEquals(emptyList<TextRow>(), PdfTextLayout.rows(ByteArray(0)))
    }
}
