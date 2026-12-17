package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.SchoolProfile
import com.nunziotech.koradest.core.model.StaffCategory

enum class AranRoleGroup(val label: String) {
    DOCENTE_INFANZIA_PRIMARIA("Docente Infanzia / Primaria"),
    DOCENTE_SECONDARIA_I("Docente Secondaria I grado"),
    DOCENTE_SECONDARIA_II("Docente Secondaria II grado"),
    ATA_CS("ATA Collaboratore Scolastico (CS)"),
    ATA_AA_AT("ATA Assistente Amm./Tecnico (AA/AT)"),
    ATA_DSGA("ATA Funzionario / DSGA"),
}

enum class AranAuditStatus {
    ALIGNED,
    POSSIBLE_UNDERPAYMENT,
    MISSING_ALLOWANCE,
    INSUFFICIENT_DATA,
}

data class AranPayAuditResult(
    val roleGroup: AranRoleGroup,
    val seniorityStepYears: Int,
    val expectedMonthlyBaseCents: Long,
    val expectedMonthlyAllowanceCents: Long, // RPD or CIA
    val allowanceLabel: String,
    val expectedMonthlyGrossTotalCents: Long,
    val observedMonthlyGrossCents: Long?,
    val nextStepYears: Int?,
    val nextStepMonthlyGrossGainCents: Long,
    val status: AranAuditStatus,
    val summary: String,
    val legalReference: String,
)

/**
 * Official CCNL Istruzione e Ricerca (ARAN 2019-2021 / 2022-2024) monthly gross tabular pay
 * (1/12 of annual tabular salary) + RPD/CIA allowances by seniority bracket (0, 9, 15, 21, 28, 35).
 */
object AranPayTableAuditor {

    val Steps = listOf(0, 9, 15, 21, 28, 35)

    // Indicative monthly tabular gross (annual / 12) in euro cents, CCNL Istruzione e Ricerca
    private val MonthlyBaseTable: Map<AranRoleGroup, Map<Int, Long>> = mapOf(
        AranRoleGroup.DOCENTE_INFANZIA_PRIMARIA to mapOf(
            0 to 176_800L, 9 to 195_100L, 15 to 213_600L, 21 to 232_200L, 28 to 251_000L, 35 to 263_500L,
        ),
        AranRoleGroup.DOCENTE_SECONDARIA_I to mapOf(
            0 to 191_800L, 9 to 213_500L, 15 to 235_400L, 21 to 257_200L, 28 to 280_100L, 35 to 294_500L,
        ),
        AranRoleGroup.DOCENTE_SECONDARIA_II to mapOf(
            0 to 191_800L, 9 to 219_000L, 15 to 241_700L, 21 to 269_800L, 28 to 292_800L, 35 to 307_500L,
        ),
        AranRoleGroup.ATA_CS to mapOf(
            0 to 139_200L, 9 to 150_600L, 15 to 159_800L, 21 to 168_200L, 28 to 176_100L, 35 to 181_500L,
        ),
        AranRoleGroup.ATA_AA_AT to mapOf(
            0 to 155_300L, 9 to 170_400L, 15 to 181_900L, 21 to 193_500L, 28 to 204_800L, 35 to 212_500L,
        ),
        AranRoleGroup.ATA_DSGA to mapOf(
            0 to 212_500L, 9 to 235_800L, 15 to 259_400L, 21 to 283_200L, 28 to 308_000L, 35 to 326_000L,
        ),
    )

    fun expectedMonthlyBaseCents(roleGroup: AranRoleGroup, stepYears: Int): Long {
        val table = MonthlyBaseTable[roleGroup] ?: return 0L
        val normalizedStep = Steps.lastOrNull { it <= stepYears } ?: 0
        return table[normalizedStep] ?: table.getValue(0)
    }

    fun expectedMonthlyAllowanceCents(roleGroup: AranRoleGroup, stepYears: Int): Pair<String, Long> = when (roleGroup) {
        AranRoleGroup.DOCENTE_INFANZIA_PRIMARIA,
        AranRoleGroup.DOCENTE_SECONDARIA_I,
        AranRoleGroup.DOCENTE_SECONDARIA_II,
        -> "RPD" to when {
            stepYears >= 28 -> 30_430L
            stepYears >= 15 -> 23_920L
            else -> 19_450L
        }
        AranRoleGroup.ATA_CS -> "CIA" to 7_500L
        AranRoleGroup.ATA_AA_AT -> "CIA" to 8_240L
        AranRoleGroup.ATA_DSGA -> "Indennità direzione" to 15_400L
    }

    fun detectRoleGroup(profile: SchoolProfile?): AranRoleGroup {
        val role = profile?.role?.lowercase().orEmpty()
        return when (profile?.staffCategory) {
            StaffCategory.TEACHER -> when {
                "infanzia" in role || "primaria" in role || "elementar" in role -> AranRoleGroup.DOCENTE_INFANZIA_PRIMARIA
                "secondaria ii" in role || "superiore" in role || "liceo" in role || "tecnico" in role -> AranRoleGroup.DOCENTE_SECONDARIA_II
                else -> AranRoleGroup.DOCENTE_SECONDARIA_I
            }
            StaffCategory.ATA -> when {
                "dsga" in role || "direttore" in role || "funzionar" in role -> AranRoleGroup.ATA_DSGA
                "amministrativ" in role || "tecnic" in role || "aa" in role || "at" in role -> AranRoleGroup.ATA_AA_AT
                else -> AranRoleGroup.ATA_CS
            }
            null -> AranRoleGroup.DOCENTE_SECONDARIA_I
        }
    }

    fun audit(
        payslips: List<Payslip>,
        roleGroup: AranRoleGroup,
        stepYears: Int,
        weeklyHoursRatio: Double = 1.0,
    ): AranPayAuditResult {
        val normalizedStep = Steps.lastOrNull { it <= stepYears } ?: 0
        val ratio = weeklyHoursRatio.coerceIn(0.1, 1.0)
        val expectedBase = (expectedMonthlyBaseCents(roleGroup, normalizedStep) * ratio).toLong()
        val (allowanceLabel, rawAllowance) = expectedMonthlyAllowanceCents(roleGroup, normalizedStep)
        val expectedAllowance = (rawAllowance * ratio).toLong()
        val expectedTotal = expectedBase + expectedAllowance

        val nextStep = Steps.firstOrNull { it > normalizedStep }
        val nextGain = if (nextStep != null) {
            val nextBase = (expectedMonthlyBaseCents(roleGroup, nextStep) * ratio).toLong()
            val nextAll = (expectedMonthlyAllowanceCents(roleGroup, nextStep).second * ratio).toLong()
            ((nextBase + nextAll) - expectedTotal).coerceAtLeast(0L)
        } else {
            0L
        }

        val latestOrdinary = payslips
            .filter { it.grossCents > 0L && !it.issueType.contains("straord", ignoreCase = true) }
            .maxByOrNull { it.referenceMonth }
            ?: payslips.maxByOrNull { it.referenceMonth }

        if (latestOrdinary == null) {
            return AranPayAuditResult(
                roleGroup = roleGroup,
                seniorityStepYears = normalizedStep,
                expectedMonthlyBaseCents = expectedBase,
                expectedMonthlyAllowanceCents = expectedAllowance,
                allowanceLabel = allowanceLabel,
                expectedMonthlyGrossTotalCents = expectedTotal,
                observedMonthlyGrossCents = null,
                nextStepYears = nextStep,
                nextStepMonthlyGrossGainCents = nextGain,
                status = AranAuditStatus.INSUFFICIENT_DATA,
                summary = "Collega NoiPA per confrontare il tuo cedolino mensile con le tabelle ufficiali ARAN (${roleGroup.label}, fascia $normalizedStep).",
                legalReference = "CCNL Istruzione e Ricerca 2019–21 / 2022–24 (Tabelle ARAN)",
            )
        }

        val hasAllowanceLine = latestOrdinary.earnings.isEmpty() || latestOrdinary.earnings.any { line ->
            val desc = line.description.lowercase()
            "rpd" in desc || "retribuzione professionale" in desc || "cia" in desc ||
                "compenso individuale" in desc || "indennita" in desc || "indennità" in desc
        }
        val observed = latestOrdinary.grossCents
        val underpaidThreshold = (expectedTotal * 88L) / 100L // tolerance for part-time/absences

        val (status, summary) = when {
            !hasAllowanceLine -> AranAuditStatus.MISSING_ALLOWANCE to
                "Nel cedolino di ${latestOrdinary.referenceMonth} non compare la voce $allowanceLabel (attesa circa ${formatEuro(expectedAllowance)}/mese). Verifica se ti spetta come arretrato."
            observed < underpaidThreshold -> AranAuditStatus.POSSIBLE_UNDERPAYMENT to
                "Il lordo del cedolino (${formatEuro(observed)}) è inferiore di oltre il 12% rispetto al tabellare ARAN atteso (${formatEuro(expectedTotal)}) per fascia $normalizedStep: verifica eventuale scatto non ancora adeguato o part-time."
            else -> AranAuditStatus.ALIGNED to
                "Il tuo cedolino di ${latestOrdinary.referenceMonth} (${formatEuro(observed)} lordi) risulta coerente con il tabellare ARAN per ${roleGroup.label}, fascia $normalizedStep."
        }

        return AranPayAuditResult(
            roleGroup = roleGroup,
            seniorityStepYears = normalizedStep,
            expectedMonthlyBaseCents = expectedBase,
            expectedMonthlyAllowanceCents = expectedAllowance,
            allowanceLabel = allowanceLabel,
            expectedMonthlyGrossTotalCents = expectedTotal,
            observedMonthlyGrossCents = observed,
            nextStepYears = nextStep,
            nextStepMonthlyGrossGainCents = nextGain,
            status = status,
            summary = summary,
            legalReference = "CCNL Istruzione e Ricerca 2019–21 / 2022–24 (Tabelle ARAN)",
        )
    }

    private fun formatEuro(cents: Long): String {
        val whole = cents / 100L
        val dec = (cents % 100L).toString().padStart(2, '0')
        return "$whole,$dec €"
    }
}
