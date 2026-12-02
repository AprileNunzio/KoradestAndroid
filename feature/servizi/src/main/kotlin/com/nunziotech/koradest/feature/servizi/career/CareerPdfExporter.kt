package com.nunziotech.koradest.feature.servizi.career

import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.nunziotech.koradest.module.scoring.PermanentRequirement
import com.nunziotech.koradest.module.scoring.PermanentScore
import com.nunziotech.koradest.module.scoring.ScoringProfile
import com.nunziotech.koradest.module.scoring.ThirdBandResult
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter

internal object CareerPdfExporter {

    private const val PageWidth = 595
    private const val PageHeight = 842
    private const val Margin = 42f
    private const val BottomLimit = 790f
    private val DateFmt = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    fun write(
        profile: ScoringProfile,
        today: LocalDate,
        scoreToday: ThirdBandResult?,
        permanentToday: PermanentScore?,
        requirement: PermanentRequirement?,
        sink: OutputStream,
    ) {
        val doc = PdfDocument()
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 16f
            isFakeBoldText = true
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(18, 68, 128)
            textSize = 12f
            isFakeBoldText = true
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 10f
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

        fun drawLine(text: String, paint: Paint, step: Float = 15f) {
            ensureSpace(step)
            canvas.drawText(text.take(96), Margin, y, paint)
            y += step
        }

        drawLine("Fascicolo Carriera Scolastica — Koradest", titlePaint, 22f)
        drawLine("Data generazione: ${DateFmt.format(today)} · Profilo: ${profile.target.name}", bodyPaint, 20f)

        drawLine("Riepilogo punteggi (stima indicativa)", sectionPaint, 18f)
        scoreToday?.let {
            drawLine(
                "Graduatoria 3ª fascia oggi: ${PointsFormatter.format(it.totalMilli)} punti " +
                    "(Titoli ${PointsFormatter.format(it.cultureMilli)} · Servizio ${PointsFormatter.format(it.serviceMilli)})",
                bodyPaint,
            )
        }
        permanentToday?.let {
            drawLine(
                "Graduatoria permanente 24 mesi (O.M. 21/2009): ${PointsFormatter.format(it.totalMilli)} punti " +
                    "(Titoli ${PointsFormatter.format(it.cultureMilli)} · Servizio ${PointsFormatter.format(it.serviceMilli)})",
                bodyPaint,
            )
        }
        requirement?.let {
            val status = if (it.reached) "Raggiunto (${it.days} gg)" else "${it.days} gg maturati, mancano ${it.missingDays} gg"
            drawLine("Requisito 24 mesi (706 gg): $status", bodyPaint, 20f)
        }

        drawLine("Servizi scolastici (${profile.services.size})", sectionPaint, 18f)
        if (profile.services.isEmpty()) {
            drawLine("Nessun servizio inserito.", bodyPaint)
        } else {
            profile.services.sortedByDescending { it.start }.forEach { s ->
                val school = listOf(s.schoolCode, s.schoolName).filter { it.isNotBlank() }.joinToString(" - ")
                val role = s.role?.name ?: s.kind.name
                drawLine(
                    "${DateFmt.format(s.start)} – ${DateFmt.format(s.end)} · $role · ${s.weeklyHours}/${s.fullHours}h",
                    bodyPaint,
                    14f,
                )
                if (school.isNotBlank()) {
                    drawLine("   $school (${s.sector.name})", bodyPaint, 15f)
                }
            }
        }

        y += 8f
        drawLine("Titoli culturali e certificazioni (${profile.titles.size})", sectionPaint, 18f)
        profile.grade?.let { grade ->
            drawLine("Voto titolo di accesso: ${GradeParser.format(grade, 10)} / 10", bodyPaint)
        }
        if (profile.titles.isEmpty()) {
            drawLine("Nessun titolo inserito.", bodyPaint)
        } else {
            profile.titles.sortedByDescending { it.obtainedOn }.forEach { t ->
                drawLine("${DateFmt.format(t.obtainedOn)} · ${t.kind.name} · ${t.name}", bodyPaint, 14f)
            }
        }

        doc.finishPage(page)
        try {
            doc.writeTo(sink)
            sink.flush()
        } finally {
            doc.close()
        }
    }
}
