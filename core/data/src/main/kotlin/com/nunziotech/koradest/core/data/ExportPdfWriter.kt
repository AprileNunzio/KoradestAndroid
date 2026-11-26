package com.nunziotech.koradest.core.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import javax.inject.Inject

internal class ExportPdfWriter @Inject constructor(@ApplicationContext private val context: Context) {
    fun write(document: ExportDocument): ByteArray =
        SimplePdf.render(ExportLines(context, Locale.getDefault()).build(document))
}

internal data class ExportLine(val text: String, val heading: Boolean = false)

internal class ExportLines(private val context: Context, private val locale: Locale) {

    private val money = NumberFormat.getCurrencyInstance(locale).apply { currency = Currency.getInstance("EUR") }

    private fun euro(cents: Long): String = money.format(cents / 100.0)

    fun build(document: ExportDocument): List<ExportLine> = buildList {
        add(ExportLine(context.getString(R.string.export_title), heading = true))
        add(ExportLine(context.getString(R.string.export_generated_at, document.generatedAt.toString())))
        document.school?.let { school ->
            add(ExportLine(context.getString(R.string.export_school), heading = true))
            add(ExportLine("${school.schoolName} (${school.mechanographicCode})"))
            add(ExportLine("${school.city} ${school.province}".trim()))
            add(ExportLine("${school.role} - ${school.contractType.name} - ${school.serviceStart}"))
        }
        add(ExportLine(context.getString(R.string.export_absences), heading = true))
        document.absences.forEach { absence ->
            add(ExportLine("${absence.startDate} / ${absence.endDate} - ${absence.category.name} - ${absence.certificateProtocol} ${absence.notes}".trim()))
        }
        add(ExportLine(context.getString(R.string.export_budget), heading = true))
        document.budgetEntries.forEach { entry ->
            add(ExportLine("${entry.date} - ${entry.description} - ${entry.category.name} - ${euro(entry.signedAmountCents)}"))
        }
        document.salaryConfig?.let { config ->
            add(ExportLine(context.getString(R.string.export_salary_config, euro(config.grossAnnualCents), euro(config.estimatedNetMonthlyCents), euro(config.loanInstallmentCents))))
        }
        add(ExportLine(context.getString(R.string.export_payslips), heading = true))
        document.noipa.payslips.forEach { payslip ->
            add(ExportLine("${payslip.referenceMonth} - ${payslip.issueType} - ${euro(payslip.netCents)} / ${euro(payslip.grossCents)}"))
        }
        add(ExportLine(context.getString(R.string.export_certificates), heading = true))
        document.noipa.certificates.forEach { certificate ->
            add(ExportLine("${certificate.taxYear} - ${euro(certificate.employmentIncomeCents)} - IRPEF ${euro(certificate.irpefWithheldCents)}"))
        }
        add(ExportLine(context.getString(R.string.export_consents), heading = true))
        document.consents.forEach { consent ->
            add(ExportLine("${consent.type.name} - ${consent.granted} - ${consent.changedAt} - v${consent.policyVersion}"))
        }
        add(ExportLine(context.getString(R.string.export_audit), heading = true))
        document.auditLog.forEach { entry ->
            add(ExportLine("${entry.timestamp} - ${entry.action.name} - ${entry.subject}"))
        }
    }
}
