package com.nunziotech.koradest.feature.home.advisor

import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.domain.calc.FiscalAdvisoryReport
import com.nunziotech.koradest.core.domain.calc.Tax730Calculator
import com.nunziotech.koradest.core.model.BudgetEntry
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs

/**
 * Generates a clean, multi-page CAF/730 PDF dossier organized by Modello 730 line codes
 * (E1, E7, E8-E10, E27, E71), CU summary, and itemized traceable deductible expenses.
 */
internal object CafDossierPdfExporter {

    private const val PageWidth = 595
    private const val PageHeight = 842
    private const val Margin = 42f
    private const val BottomLimit = 790f
    private val DateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    fun write(
        report: FiscalAdvisoryReport,
        entries: List<BudgetEntry>,
        today: LocalDate,
        sink: OutputStream,
    ) {
        val doc = PdfDocument()
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 15f
            isFakeBoldText = true
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(18, 68, 128)
            textSize = 11.5f
            isFakeBoldText = true
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 9.5f
        }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PageWidth, PageHeight, pageNumber).create())
        var canvas = page.canvas
        var y = Margin + 16f

        fun ensureSpace(needed: Float) {
            if (y + needed > BottomLimit) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(PageWidth, PageHeight, pageNumber).create())
                canvas = page.canvas
                y = Margin + 16f
            }
        }

        fun drawLine(text: String, paint: Paint, step: Float = 14f) {
            val chunks = wrapText(text, 92)
            chunks.forEach { chunk ->
                ensureSpace(step)
                canvas.drawText(chunk, Margin, y, paint)
                y += step
            }
        }

        val year = report.selectedYear
        val snap = report.yearlyHistory.firstOrNull { it.taxYear == year }

        drawLine("Fascicolo Fiscale 730 / CAF — Anno d'imposta $year (Koradest)", titlePaint, 20f)
        drawLine("Generato il ${DateFmt.format(today)} · Stima informativa di supporto alla dichiarazione", bodyPaint, 18f)

        // Section 1: CU & Redditi
        drawLine("1. Quadro C — Redditi e Certificazioni Uniche ($year)", sectionPaint, 18f)
        if (snap != null) {
            drawLine("Numero CU rilevate: ${snap.cuCount} (NoiPA + eventuali CU extra)", bodyPaint)
            drawLine("Reddito complessivo: ${MoneyFormatter.format(snap.totalIncomeCents)}", bodyPaint)
            drawLine("Ritenute IRPEF versate: ${MoneyFormatter.format(snap.totalIrpefWithheldCents)}", bodyPaint)
            val outcomeLabel = if (snap.estimated730OutcomeCents >= 0L) {
                "+${MoneyFormatter.format(snap.estimated730OutcomeCents)} (stima a credito / rimborso)"
            } else {
                "-${MoneyFormatter.format(abs(snap.estimated730OutcomeCents))} (stima a debito / conguaglio)"
            }
            drawLine("Esito 730 stimato: $outcomeLabel", bodyPaint, 18f)
        }

        // Section 2: Quadro E — Oneri e Spese
        drawLine("2. Quadro E — Detrazioni e Deduzioni stimate ($year)", sectionPaint, 18f)
        if (report.deductionLines.isEmpty()) {
            drawLine("Nessuna spesa detraibile registrata per l'anno $year.", bodyPaint, 16f)
        } else {
            report.deductionLines.forEach { line ->
                val rigo = when (line.id) {
                    "ded_medical" -> "[Rigo E1]"
                    "ded_mortgage" -> "[Rigo E7]"
                    "ded_education" -> "[Rigo E8-E10 cod.12]"
                    "ded_sport" -> "[Rigo E8-E10 cod.16]"
                    "ded_vet" -> "[Rigo E8-E10 cod.29]"
                    "ded_transport" -> "[Rigo E8-E10 cod.40]"
                    "ded_insurance" -> "[Rigo E8-E10 cod.36]"
                    "ded_espero" -> "[Rigo E27]"
                    "ded_rent" -> "[Rigo E71]"
                    else -> "[Quadro E]"
                }
                drawLine(
                    "$rigo ${line.label}: speso ${MoneyFormatter.format(line.spentCents)} -> recupero stimato ${MoneyFormatter.format(line.estimatedRecoveryCents)}",
                    bodyPaint,
                )
            }
            drawLine(
                "Totale recupero stimato Quadro E: ${MoneyFormatter.format(report.totalDeductionsRecoveryCents)}",
                sectionPaint,
                18f,
            )
        }

        // Section 3: Elenco analitico spese tracciabili
        val yearEntries = entries
            .filter { it.date.year == year && Tax730Calculator.isDeductible(it) && Tax730Calculator.isTraceableEligible(it) }
            .sortedBy { it.date }
        drawLine("3. Elenco analitico spese detraibili (${yearEntries.size} movimenti)", sectionPaint, 18f)
        if (yearEntries.isEmpty()) {
            drawLine("Nessun movimento detraibile registrato nel Bilancio per il $year.", bodyPaint, 16f)
        } else {
            yearEntries.forEach { e ->
                drawLine(
                    "${DateFmt.format(e.date)} · [${e.category.name}] ${e.description} · ${MoneyFormatter.format(e.amountCents)}",
                    bodyPaint,
                )
            }
        }

        // Section 4: Avvisi & Crediti rilevati
        if (report.debtsAndRisks.isNotEmpty()) {
            drawLine("4. Segnalazioni e rischi da verificare al CAF", sectionPaint, 18f)
            report.debtsAndRisks.forEach { risk ->
                drawLine("- ${risk.title}: ${risk.summary}", bodyPaint)
            }
        }

        drawLine(
            "Nota: documento riepilogativo generato localmente da Koradest. Conservare scontrini parlanti e ricevute tracciabili per 5 anni.",
            bodyPaint,
            18f,
        )

        doc.finishPage(page)
        try {
            doc.writeTo(sink)
        } finally {
            doc.close()
        }
    }

    private fun wrapText(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text)
        val result = mutableListOf<String>()
        var remaining = text
        while (remaining.length > maxChars) {
            val breakAt = remaining.lastIndexOf(' ', maxChars).takeIf { it > 0 } ?: maxChars
            result += remaining.substring(0, breakAt)
            remaining = remaining.substring(breakAt).trimStart()
        }
        if (remaining.isNotEmpty()) result += remaining
        return result
    }
}
