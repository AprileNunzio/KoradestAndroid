package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.UpcomingPayment
import java.time.YearMonth

object PendingPaymentKeys {
    fun installment(period: YearMonth): String = "inst:$period"

    fun payment(payment: SchoolPayment): String {
        val ref = payment.reference?.let { "${it.enrolment}-${it.installment}-${it.emission}" }.orEmpty()
        return "pay:${payment.paidIn}|${payment.competence}|${payment.amountCents}|$ref"
    }

    fun announced(announced: UpcomingPayment): String =
        "ann:${announced.installment}|${announced.orderNumber}|${announced.netCents}"

    fun payslip(payslip: Payslip): String = "slip:${payslip.id}"
}
