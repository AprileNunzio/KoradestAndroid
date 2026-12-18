package com.nunziotech.koradest.core.payslip

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CertificateReaderTest {

    private fun row(page: Int, y: Double, vararg texts: String) =
        TextRow(page, y, texts.mapIndexed { index, text -> TextRun(page, 20.0 + index * 100.0, y, 7.0, text) })

    private fun rows(income: String = "24.000,00", gross: String = "5.520,00", net: String = "1.800,00") = listOf(
        row(1, 780.0, "DEL D.P.R. 22 LUGLIO 1998, n. 322, RELATIVA ALL'ANNO 2025"),
        row(1, 700.0, "Codice Fiscale (1)", "12345678901"),
        row(2, 700.0, "Redditi di lavoro dipendente e assimilati con (1)", "$income Redditi di lavoro dipendente e assimilati con (2)"),
        row(2, 690.0, "Numero di giorni per i quali spettano le (6)", "365"),
        row(2, 680.0, "Ritenute Irpef (di cui (30) sospese) (21)", "$net Acconto 2025"),
        row(2, 670.0, "Addizionale regionale all'Irpef (22)", "500,00 (26) 30,00 (27) 90,00 (29) 35,00"),
        row(2, 660.0, "Imposta lorda (361)", "$gross Detrazione per carichi di famiglia (362)"),
        row(2, 650.0, "Detrazioni per lavoro dipendente (367)", "2.000,00 Ulteriore detrazione (368)"),
        row(2, 640.0, "Imposta netta (375)", net),
        row(3, 600.0, "Totale compensi arretrati per i quali è possibile fruire delle (511)", "110,50"),
        row(4, 600.0, "Matricola azienda (1)", "INPS (2)"),
    )

    @Test
    fun readsKeyFields() {
        val parsed = CertificateReader.fromRows(rows())
        assertNotNull(parsed)
        parsed!!
        assertEquals(2025, parsed.taxYear)
        assertEquals(2_400_000L, parsed.employmentIncomeCents)
        assertEquals(180_000L, parsed.irpefWithheldCents)
        assertEquals(50_000L, parsed.regionalSurtaxCents)
        assertEquals(12_000L, parsed.municipalSurtaxCents)
        assertEquals(3_500L, parsed.municipalAdvanceCents)
        assertEquals(552_000L, parsed.grossTaxCents)
        assertEquals(200_000L, parsed.employmentDeductionCents)
        assertEquals(180_000L, parsed.netTaxCents)
        assertEquals(365, parsed.workDays)
        assertEquals(11_050L, parsed.arrearsCents)
    }

    @Test
    fun rejectsInconsistentTax() {
        assertNull(CertificateReader.fromRows(rows(gross = "100,00", net = "1.800,00")))
    }

    @Test
    fun rejectsDocumentWithoutYear() {
        assertNull(CertificateReader.fromRows(rows().drop(1)))
    }

    @Test
    fun emptyRowsGiveNull() {
        assertNull(CertificateReader.fromRows(emptyList()))
    }
}
