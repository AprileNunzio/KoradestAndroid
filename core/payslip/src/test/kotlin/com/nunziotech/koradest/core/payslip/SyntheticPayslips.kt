package com.nunziotech.koradest.core.payslip

import com.nunziotech.koradest.core.payslip.SyntheticLayout.Companion.left
import com.nunziotech.koradest.core.payslip.SyntheticLayout.Companion.right

internal object SyntheticPayslips {

    private class SocialLine(val name: String, val base: String, val rate: String, val amount: String)

    private fun SyntheticLayout.header(month: String) {
        row(left(26.0, "RATA: $month"), left(428.0, "ID CEDOLINO: TEST0001"))
        row(left(99.0, "Anagrafica del dipendente"), left(387.0, "Ente di appartenenza"))
        row(left(304.0, "Amm.ne appartenenza: MINISTERO DELL'ISTRUZIONE E DEL MERITO"))
        row(left(425.0, "Qualifica: KA43"))
        row(left(26.0, "Inquad.: ASSISTENTI"), left(193.0, "Tipo rapporto:Tempo indeterminato"))
        row(left(26.0, "Tipo Liquidaz.: TFR"), left(356.0, "Cassa previdenza: INPDAP"))
        row(left(26.0, "Lavoratore:250,00"), left(133.0, "Coniuge:"), left(243.0, "Figli n.:"), left(463.0, "Detr. figli:"))
        row(left(26.0, "Altri fam. n.:"), left(133.0, "Detr. altri fam.:"), left(463.0, "Totale:250,00"))
        row(left(374.0, "Valuta/Esigibilità:23 $month"))
    }

    private fun SyntheticLayout.progressives() {
        row(left(257.0, "Importi progressivi"))
        row(
            left(23.0, "Imponibile AC:"), right(220.0, "18.000,00"), left(244.0, "IRPEF AC:"), right(395.0, "1.100,00"),
            left(428.0, "Aliquota massima:"), right(570.0, "23,00"),
        )
        row(
            left(23.0, "Imponibile AP:"), right(220.0, "1.500,00"), left(244.0, "IRPEF AP:"), right(395.0, "300,00"),
            left(438.0, "Aliquota media:"), right(570.0, "23,00"),
        )
    }

    private fun SyntheticLayout.summaryHead() {
        row(left(196.0, "DATI RIEPILOGATIVI DELLA RETRIBUZIONE"))
        row(left(209.0, "Descrizione"), left(456.0, "Ritenute"), left(516.0, "Competenze"))
    }

    private fun SyntheticLayout.summaryFoot(deductions: String, earnings: String, net: String) {
        gap()
        row(left(376.0, "Totale:"), right(501.0, deductions), right(570.0, earnings))
        row(left(356.0, "Totale netto:"), right(570.0, net))
        row(left(345.0, "Quinto cedibile:"), right(570.0, "250,00"))
        progressives()
    }

    private fun SyntheticLayout.detailHead() {
        row(left(199.0, "DATI DI DETTAGLIO DELLA RETRIBUZIONE"))
        row(left(26.0, "Cod."), left(79.0, "Descrizione"), left(456.0, "Ritenute"), left(516.0, "Competenze"))
    }

    private fun SyntheticLayout.earningLine(code: String, description: String, amount: String) {
        row(left(26.0, code), left(96.0, description), right(570.0, amount))
    }

    private fun SyntheticLayout.social(lines: List<SocialLine>, subtotal: String) {
        row(left(79.0, "PREVIDENZIALI", true), left(267.0, "Imponibile"), left(333.0, "Aliquota"), left(398.0, "Importo"))
        lines.forEach { line ->
            row(left(96.0, line.name), right(304.0, line.base), left(337.0, line.rate), right(430.0, line.amount))
        }
        row(left(99.0, "Totale ritenute previdenziali"), right(505.0, subtotal))
    }

    private fun SyntheticLayout.tax(maxBase: String?, maxAmount: String?, progressiveBase: String, progressive: String, net: String) {
        row(left(79.0, "FISCALI", true), left(267.0, "Imponibile"), left(333.0, "Aliquota"), left(398.0, "Importo"))
        if (maxBase != null && maxAmount != null) {
            row(left(96.0, "IRPEF ad aliquota massima"), right(304.0, maxBase), right(380.0, "23,00"), right(430.0, maxAmount))
        } else {
            row(left(96.0, "IRPEF ad aliquota massima"), right(380.0, "23,00"))
        }
        row(left(96.0, "IRPEF ad aliquota media"), right(380.0, "23,00"))
        row(left(96.0, "IRPEF ad aliquota progressiva"), right(304.0, progressiveBase), right(430.0, progressive))
        row(left(96.0, "Totale detrazioni"), right(430.0, "250,00"))
        row(left(99.0, "Totale ritenute fiscali al netto delle detrazioni"), right(505.0, net))
    }

    private fun SyntheticLayout.assignment() {
        row(left(79.0, "ALTRE RITENUTE", true))
        row(left(26.0, "800/XF8"), left(99.0, "CESSIONE TEST S.P.A."), right(505.0, "150,00"))
        row(left(99.0, "scad. 10/2035"))
    }

    fun december(tamperedNet: String? = null, unknownCode: Boolean = false): ByteArray = SyntheticLayout().apply {
        header("Dicembre 2026")
        gap()
        summaryHead()
        row(left(26.0, "Competenze fisse"))
        row(left(65.0, "Stipendio"), right(570.0, "1.600,00"))
        row(left(65.0, "Altri assegni"), right(570.0, "90,00"))
        row(left(65.0, "Tredicesima"), right(570.0, "1.600,00"))
        row(left(26.0, "Ritenute"))
        row(left(65.0, "Previdenziali"), right(501.0, "365,04"))
        row(left(65.0, "Fiscali"), right(501.0, "422,74"))
        row(left(65.0, "Altre ritenute"), right(501.0, "150,00"))
        summaryFoot("937,78", "3.290,00", tamperedNet ?: "2.352,22")
        newPage()
        header("Dicembre 2026")
        detailHead()
        row(left(26.0, "Competenze fisse"))
        row(left(79.0, "STIPENDIO", true))
        earningLine("KA43", "STIPENDIO TABELLARE", "1.100,00")
        earningLine("750/264", "IIS CONGLOBATA KA03 KA43", "500,00")
        row(left(79.0, "ALTRI ASSEGNI", true))
        earningLine(if (unknownCode) "999/ZZ9" else "674/A1B", if (unknownCode) "VOCE SCONOSCIUTA" else "COMPENSO INDIVIDUALE ACCESSORIO AREA B/C", "90,00")
        row(left(79.0, "TREDICESIMA", true))
        earningLine("806/002", "TREDICESIMA MENSILITA'", "1.600,00")
        row(left(26.0, "Ritenute"))
        social(
            listOf(
                SocialLine("INPDAP", "3.290,00", "8,800 su 100", "289,52"),
                SocialLine("FONDO CREDITO", "3.290,00", "0,350 su 100", "11,52"),
                SocialLine("TFR art.1 c.3 DPCM 20/12/1999", "3.200,00", "2,500 su 80", "64,00"),
            ),
            "365,04",
        )
        tax("1.400,00", "322,00", "1.524,96", "350,74", "422,74")
        assignment()
        gap()
        row(left(372.0, "Totale:"), right(501.0, "937,78"), right(570.0, "3.290,00"))
        row(left(352.0, "Totale netto:"), right(570.0, tamperedNet ?: "2.352,22"))
        progressives()
    }.build()

    fun november(): ByteArray = SyntheticLayout().apply {
        header("Novembre 2026")
        gap()
        summaryHead()
        row(left(26.0, "Competenze fisse"))
        row(left(65.0, "Stipendio"), right(570.0, "1.600,00"))
        row(left(65.0, "Altri assegni"), right(570.0, "90,00"))
        row(left(65.0, "Arretrati a debito"), right(501.0, "5,00"))
        row(left(26.0, "Ritenute"))
        row(left(65.0, "Previdenziali"), right(501.0, "186,64"))
        row(left(65.0, "Fiscali"), right(501.0, "94,62"))
        row(left(65.0, "Altre ritenute"), right(501.0, "150,00"))
        row(left(26.0, "Conguagli fiscali e previdenziali"))
        row(left(65.0, "Totale"), right(501.0, "180,00"))
        summaryFoot("616,26", "1.690,00", "1.073,74")
        newPage()
        header("Novembre 2026")
        detailHead()
        row(left(26.0, "Competenze fisse"))
        row(left(79.0, "STIPENDIO", true))
        earningLine("KA43", "STIPENDIO TABELLARE", "1.100,00")
        earningLine("750/264", "IIS CONGLOBATA KA03 KA43", "500,00")
        row(left(79.0, "ALTRI ASSEGNI", true))
        earningLine("674/A1B", "COMPENSO INDIVIDUALE ACCESSORIO AREA B/C", "90,00")
        row(left(79.0, "ARRETRATI A DEBITO", true))
        row(left(26.0, "800/103"), left(96.0, "DIFFERENZE ANNO CORRENTE"), left(300.0, "scad. 11/2026"), right(505.0, "5,00"))
        row(left(26.0, "Ritenute"))
        social(
            listOf(
                SocialLine("INPDAP", "1.690,00", "8,800 su 100", "148,72"),
                SocialLine("FONDO CREDITO", "1.690,00", "0,350 su 100", "5,92"),
                SocialLine("TFR art.1 c.3 DPCM 20/12/1999", "1.600,00", "2,500 su 80", "32,00"),
            ),
            "186,64",
        )
        tax(null, null, "1.498,36", "344,62", "94,62")
        assignment()
        row(left(26.0, "Conguagli fiscali e previdenziali"))
        row(left(26.0, "800/A14"), left(99.0, "ADDIZ.REG.IRPEF(COD.FIN.05 CAMPANIA)"), left(330.0, "scad. 11/2026"), right(505.0, "60,00"))
        row(left(26.0, "800/CC1"), left(99.0, "ADDIZIONALE COMUNALE - SALDO"), left(330.0, "scad. 11/2026"), right(505.0, "10,00"))
        row(left(26.0, "800/163"), left(99.0, "MOD.730 - SALDO IRPEF"), left(330.0, "scad. 11/2026"), right(505.0, "110,00"))
        gap()
        row(left(372.0, "Totale:"), right(501.0, "616,26"), right(570.0, "1.690,00"))
        row(left(352.0, "Totale netto:"), right(570.0, "1.073,74"))
        progressives()
    }.build()
}
