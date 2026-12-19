package com.nunziotech.koradest.core.domain.calc

import kotlinx.serialization.Serializable

enum class AccessoryKind {
    FIS_DOCENTE,
    FIS_ATA_INTENSIFICAZIONE,
    INCARICO_SPECIFICO,
    ORE_ECCEDENTI,
    PNRR_PROGETTO,
    TUTOR_ORIENTATORE,
}

@Serializable
data class AccessoryTask(
    val id: String,
    val title: String,
    val kind: AccessoryKind,
    val schoolYear: Int,
    val grossEmployeeCents: Long,
    val liquidated: Boolean = false,
)

data class AccessorySummary(
    val totalGrossCents: Long,
    val totalEstimatedNetCents: Long,
    val pendingNetCents: Long,
    val liquidatedNetCents: Long,
    val itemCount: Int,
)

object AccessoryCompensationCalculator {

    private const val InpsEmployeeBps = 915L
    private const val DefaultIrpefBps = 2_300L

    fun estimateNetCents(grossEmployeeCents: Long, marginalIrpefBps: Long = DefaultIrpefBps): Long {
        if (grossEmployeeCents <= 0L) return 0L
        val inps = (grossEmployeeCents * InpsEmployeeBps) / 10_000L
        val taxable = (grossEmployeeCents - inps).coerceAtLeast(0L)
        val irpef = (taxable * marginalIrpefBps.coerceIn(2_300L, 4_300L)) / 10_000L
        return (taxable - irpef).coerceAtLeast(0L)
    }

    fun estimateNetCents(grossEmployeeCents: Long, annualIncomeCents: Long, taxYear: Int): Long =
        estimateNetCents(grossEmployeeCents, FiscalRules.marginalRatePercent(annualIncomeCents, taxYear) * 100L)

    fun summarize(tasks: List<AccessoryTask>, marginalIrpefBps: Long = DefaultIrpefBps): AccessorySummary {
        var totalGross = 0L
        var totalNet = 0L
        var pendingNet = 0L
        var liquidatedNet = 0L
        for (task in tasks) {
            val gross = task.grossEmployeeCents.coerceAtLeast(0L)
            val net = estimateNetCents(gross, marginalIrpefBps)
            totalGross += gross
            totalNet += net
            if (task.liquidated) liquidatedNet += net else pendingNet += net
        }
        return AccessorySummary(
            totalGrossCents = totalGross,
            totalEstimatedNetCents = totalNet,
            pendingNetCents = pendingNet,
            liquidatedNetCents = liquidatedNet,
            itemCount = tasks.size,
        )
    }
}
