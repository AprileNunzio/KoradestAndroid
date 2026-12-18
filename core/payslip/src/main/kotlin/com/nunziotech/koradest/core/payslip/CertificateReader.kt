package com.nunziotech.koradest.core.payslip

data class ParsedCertificate(
    val taxYear: Int,
    val employmentIncomeCents: Long,
    val irpefWithheldCents: Long,
    val regionalSurtaxCents: Long,
    val municipalSurtaxCents: Long,
    val municipalAdvanceCents: Long,
    val integrativeTreatmentCents: Long,
    val grossTaxCents: Long,
    val employmentDeductionCents: Long,
    val netTaxCents: Long,
    val workDays: Int,
    val arrearsCents: Long,
)

object CertificateReader {

    private val YearPattern = Regex("RELATIVA\\s+ALL'ANNO\\s+(20\\d{2})")
    private val FieldPattern = Regex("\\((\\d{1,3})\\)\\s+(-?\\d{1,3}(?:\\.\\d{3})*,\\d{2}|\\d{1,3})(?![\\d,.])")
    private val MoneyFields = setOf(1, 2, 21, 22, 26, 27, 29, 361, 367, 375, 391, 511)
    private const val FirstDataPage = 2
    private const val LastDataPage = 3

    fun read(pdf: ByteArray): ParsedCertificate? = fromRows(PdfTextLayout.rows(pdf))

    fun fromRows(rows: List<TextRow>): ParsedCertificate? {
        val year = rows.asSequence().filter { it.page == 1 }
            .firstNotNullOfOrNull { YearPattern.find(it.text)?.groupValues?.get(1)?.toIntOrNull() }
            ?: return null
        val fields = HashMap<Int, String>()
        rows.filter { it.page in FirstDataPage..LastDataPage }.forEach { row ->
            FieldPattern.findAll(row.text).forEach { match ->
                val number = match.groupValues[1].toInt()
                if (number in MoneyFields || number == WorkDaysField) fields.putIfAbsent(number, match.groupValues[2])
            }
        }
        fun cents(number: Int): Long = fields[number]?.let(ItalianAmount::parseCents) ?: 0L
        val income = cents(1) + cents(2)
        val withheld = cents(21)
        val gross = cents(361)
        val net = cents(375)
        if (income <= 0L && withheld <= 0L && gross <= 0L) return null
        if (net > gross && gross > 0L) return null
        return ParsedCertificate(
            taxYear = year,
            employmentIncomeCents = income,
            irpefWithheldCents = withheld,
            regionalSurtaxCents = cents(22),
            municipalSurtaxCents = cents(26) + cents(27),
            municipalAdvanceCents = cents(29),
            integrativeTreatmentCents = cents(391),
            grossTaxCents = gross,
            employmentDeductionCents = cents(367),
            netTaxCents = net,
            workDays = fields[WorkDaysField]?.toIntOrNull() ?: 0,
            arrearsCents = cents(511),
        )
    }

    private const val WorkDaysField = 6
}
