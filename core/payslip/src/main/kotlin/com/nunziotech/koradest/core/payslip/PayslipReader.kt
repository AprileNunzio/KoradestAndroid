package com.nunziotech.koradest.core.payslip

object PayslipReader {

    fun read(pdf: ByteArray): ParsedPayslip? = parse(PdfTextLayout.rows(pdf))

    internal fun parse(rows: List<TextRow>): ParsedPayslip? {
        if (rows.isEmpty()) return null
        val header = PayslipHeaderReader.read(rows)
        val family = PayslipHeaderReader.readFamilyDeductions(rows)
        val detail = PayslipDetailReader.read(rows)
        val summary = PayslipSummaryReader.read(rows)
        val totals = summary.totals ?: return null
        val subtotals = PayslipSubtotals(detail.socialSecurityCents, detail.taxDeductionsCents, detail.taxNetCents)
        val (checks, reliability) = PayslipValidator.validate(header, detail.items, subtotals, totals, summary.groupDeductions, family)
        return ParsedPayslip(
            header = header,
            familyDeductions = family,
            items = detail.items,
            subtotals = subtotals,
            totals = totals,
            progressives = summary.progressives,
            checks = checks,
            reliability = reliability,
        )
    }
}
