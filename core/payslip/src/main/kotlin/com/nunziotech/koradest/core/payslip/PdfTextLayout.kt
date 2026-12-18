package com.nunziotech.koradest.core.payslip

object PdfTextLayout {

    fun runs(pdf: ByteArray): List<TextRun> {
        if (pdf.isEmpty()) return emptyList()
        val index = PdfObjectIndex(pdf)
        val result = ArrayList<TextRun>()
        PdfPages.read(index).forEachIndexed { pageIndex, page ->
            val content = page.contents.mapNotNull { index.stream(it) }
                .joinToString("\n") { String(it, Charsets.ISO_8859_1) }
            result.addAll(PdfContentInterpreter(pageIndex + 1, page.fonts).interpret(content))
        }
        return result
    }

    fun rows(pdf: ByteArray): List<TextRow> = RowAssembler.assemble(runs(pdf))
}
