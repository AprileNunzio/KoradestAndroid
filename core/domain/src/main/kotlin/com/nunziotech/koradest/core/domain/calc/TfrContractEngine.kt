package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.TfrContractTrack
import com.nunziotech.koradest.core.model.TfrLiquidationStatus
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.pow
import kotlin.math.roundToLong

data class TfrServiceContractInput(
    val contractKey: String,
    val label: String,
    val contractType: ContractType,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val weeklyHoursRatio: Double = 1.0,
    val annualGrossCents: Long,
)

data class TfrContractItem(
    val contractKey: String,
    val label: String,
    val contractType: ContractType,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val daysWorked: Int,
    val isPermanent: Boolean,
    val isTfsRegime: Boolean,
    val estimatedGrossTfrCents: Long,
    val estimatedNetTfrCents: Long,
    val status: TfrLiquidationStatus,
    val expectedPayoutFrom: LocalDate?,
    val expectedPayoutTo: LocalDate?,
    val isOverdue: Boolean,
)

data class PermanentTfrProjection(
    val regimeLabel: String,
    val yearsToRetirement: Int,
    val accruedToDateGrossCents: Long,
    val projectedGrossAtRetirementCents: Long,
    val projectedNetAtRetirementCents: Long,
    val inpsInstallmentsCount: Int,
    val inpsWaitMonthsOldAge: Int,
    val inpsWaitMonthsEarly: Int,
    val inpsScheduleSummary: String,
    val esperoAdvantageSummary: String,
)

data class TfrDashboardReport(
    val items: List<TfrContractItem>,
    val totalPendingTdGrossCents: Long,
    val totalPendingTdNetCents: Long,
    val totalAccruedPermanentNetCents: Long,
    val totalLiquidatedNetCents: Long,
    val overdueCount: Int,
    val permanentProjection: PermanentTfrProjection?,
)

object TfrContractEngine {

    private const val TfrRate = 0.0691
    private const val TfsEffectiveRate = 0.0768 // 80% * 9.60% (indicativo TFS pre-2001)
    private const val TfrAnnualRevaluationNet = 0.026 * (1.0 - 0.17)
    private const val SeparateTaxMinRate = 0.23
    private const val EsperoAvgExitTaxRate = 0.12
    private const val FirstTrancheCapCents = 5_000_000L // 50.000 €
    private const val SecondTrancheCapCents = 10_000_000L // 100.000 €

    fun analyze(
        contracts: List<TfrServiceContractInput>,
        tracks: List<TfrContractTrack>,
        enrolledInEspero: Boolean,
        hiredBefore2001: Boolean,
        yearsToRetirement: Int,
        marginalTaxRatePercent: Int = 23,
        today: LocalDate = LocalDate.now(),
    ): TfrDashboardReport {
        val trackMap = tracks.associateBy { it.contractKey }
        val sepTaxRate = (marginalTaxRatePercent.coerceAtLeast(23) / 100.0).coerceIn(SeparateTaxMinRate, 0.35)

        val items = contracts
            .sortedByDescending { it.startDate }
            .map { input ->
                val isPermanent = input.contractType == ContractType.PERMANENT
                val effectiveEnd = input.endDate ?: today
                val boundedEnd = if (effectiveEnd.isAfter(today)) today else effectiveEnd
                val days = if (boundedEnd.isBefore(input.startDate)) {
                    0
                } else {
                    (ChronoUnit.DAYS.between(input.startDate, boundedEnd) + 1L).toInt()
                }
                val yearsFraction = days.toDouble() / 365.0
                val hoursRatio = input.weeklyHoursRatio.coerceIn(0.1, 1.0)
                val isTfs = isPermanent && hiredBefore2001 && !enrolledInEspero
                val rate = if (isTfs) TfsEffectiveRate else TfrRate

                val rawGross = (input.annualGrossCents.coerceAtLeast(0L) * hoursRatio * yearsFraction * rate).roundToLong()
                val revaluedGross = if (isPermanent && yearsFraction > 1.0) {
                    val midYears = yearsFraction / 2.0
                    (rawGross * (1.0 + TfrAnnualRevaluationNet).pow(midYears)).roundToLong()
                } else {
                    rawGross
                }

                val hasEndedTd = !isPermanent && input.endDate != null && !input.endDate.isAfter(today)
                val defaultStatus = when {
                    enrolledInEspero -> TfrLiquidationStatus.IN_ESPERO
                    isPermanent -> TfrLiquidationStatus.MATURATO
                    hasEndedTd -> TfrLiquidationStatus.IN_ATTESA_INPS
                    else -> TfrLiquidationStatus.MATURATO
                }
                val status = trackMap[input.contractKey]?.status ?: defaultStatus

                val appliedTaxRate = if (status == TfrLiquidationStatus.IN_ESPERO) EsperoAvgExitTaxRate else sepTaxRate
                val netTfr = (revaluedGross * (1.0 - appliedTaxRate)).roundToLong()

                val payoutFrom = if (hasEndedTd && status != TfrLiquidationStatus.IN_ESPERO) {
                    input.endDate!!.plusMonths(12)
                } else {
                    null
                }
                val payoutTo = if (hasEndedTd && status != TfrLiquidationStatus.IN_ESPERO) {
                    input.endDate!!.plusMonths(15)
                } else {
                    null
                }
                val isOverdue = hasEndedTd &&
                    status == TfrLiquidationStatus.IN_ATTESA_INPS &&
                    payoutTo != null &&
                    today.isAfter(payoutTo)

                TfrContractItem(
                    contractKey = input.contractKey,
                    label = input.label,
                    contractType = input.contractType,
                    startDate = input.startDate,
                    endDate = input.endDate,
                    daysWorked = days,
                    isPermanent = isPermanent,
                    isTfsRegime = isTfs,
                    estimatedGrossTfrCents = revaluedGross,
                    estimatedNetTfrCents = netTfr,
                    status = status,
                    expectedPayoutFrom = payoutFrom,
                    expectedPayoutTo = payoutTo,
                    isOverdue = isOverdue,
                )
            }

        val pendingTd = items.filter { !it.isPermanent && it.status == TfrLiquidationStatus.IN_ATTESA_INPS }
        val accruedPerm = items.filter { it.isPermanent }
        val liquidated = items.filter { it.status == TfrLiquidationStatus.LIQUIDATO }

        val permanentInput = contracts.firstOrNull { it.contractType == ContractType.PERMANENT }
        val projection = permanentInput?.let { perm ->
            val remYears = yearsToRetirement.coerceIn(1, 42)
            val accruedGross = accruedPerm.sumOf { it.estimatedGrossTfrCents }
            val rate = if (hiredBefore2001 && !enrolledInEspero) TfsEffectiveRate else TfrRate
            val annualQuota = (perm.annualGrossCents.coerceAtLeast(0L) * perm.weeklyHoursRatio.coerceIn(0.1, 1.0) * rate)
            val futureAccrued = accruedGross * (1.0 + TfrAnnualRevaluationNet).pow(remYears.toDouble())
            val futureStream = if (TfrAnnualRevaluationNet > 0.0) {
                annualQuota * (((1.0 + TfrAnnualRevaluationNet).pow(remYears.toDouble()) - 1.0) / TfrAnnualRevaluationNet)
            } else {
                annualQuota * remYears
            }
            val totalGross = (futureAccrued + futureStream).roundToLong()
            val totalNet = (totalGross * (1.0 - sepTaxRate)).roundToLong()
            val installments = when {
                totalGross <= FirstTrancheCapCents -> 1
                totalGross <= SecondTrancheCapCents -> 2
                else -> 3
            }
            val scheduleSummary = when (installments) {
                1 -> "Unica soluzione (importo ≤ 50.000 €) dopo 12 mesi (vecchiaia) o 24 mesi (anticipata)."
                2 -> "2 rate annuali INPS (1ª fino a 50.000 €, 2ª l'anno dopo) con attesa 12–24 mesi."
                else -> "3 rate annuali INPS (50k + 50k + saldo) con attesa 12–24 mesi dall'uscita."
            }
            val esperoNote = if (enrolledInEspero) {
                "Con Fondo Espero il TFR futuro è tassato dal 15% al 9% (vs ≥23% INPS) e liquidato alla pensione senza le rate pluriennali INPS."
            } else {
                "Conferendo il TFR a Fondo Espero riduci le tasse dal ≥23% fino al 9%, incassi +1% gratis dallo Stato ed eviti l'attesa INPS di 12–24 mesi."
            }

            PermanentTfrProjection(
                regimeLabel = if (hiredBefore2001 && !enrolledInEspero) "TFS (assunto pre-2001)" else "TFR (assunto dal 2001)",
                yearsToRetirement = remYears,
                accruedToDateGrossCents = accruedGross,
                projectedGrossAtRetirementCents = totalGross,
                projectedNetAtRetirementCents = totalNet,
                inpsInstallmentsCount = installments,
                inpsWaitMonthsOldAge = 12,
                inpsWaitMonthsEarly = 24,
                inpsScheduleSummary = scheduleSummary,
                esperoAdvantageSummary = esperoNote,
            )
        }

        return TfrDashboardReport(
            items = items,
            totalPendingTdGrossCents = pendingTd.sumOf { it.estimatedGrossTfrCents },
            totalPendingTdNetCents = pendingTd.sumOf { it.estimatedNetTfrCents },
            totalAccruedPermanentNetCents = accruedPerm.sumOf { it.estimatedNetTfrCents },
            totalLiquidatedNetCents = liquidated.sumOf { it.estimatedNetTfrCents },
            overdueCount = items.count { it.isOverdue },
            permanentProjection = projection,
        )
    }
}
