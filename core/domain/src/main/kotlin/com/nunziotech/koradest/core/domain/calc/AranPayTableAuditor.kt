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
    val expectedMonthlyAllowanceCents: Long,
    val allowanceLabel: String,
    val expectedMonthlyGrossTotalCents: Long,
    val observedMonthlyGrossCents: Long?,
    val nextStepYears: Int?,
    val nextStepMonthlyGrossGainCents: Long,
    val status: AranAuditStatus,
    val summary: String,
    val legalReference: String,
)

object AranPayTableAuditor {

    val Steps = listOf(0, 9, 15, 21, 28, 35)

    private val MonthlyBaseTable: Map<AranRoleGroup, Map<Int, Long>> = mapOf(
        AranRoleGroup.DOCENTE_INFANZIA_PRIMARIA to mapOf(
            0 to 186_837L, 9 to 206_608L, 15 to 223_949L, 21 to 240_894L, 28 to 257_704L, 35 to 270_412L,
        ),
        AranRoleGroup.DOCENTE_SECONDARIA_I to mapOf(
            0 to 202_236L, 9 to 225_258L, 15 to 245_366L, 21 to 265_199L, 28 to 284_956L, 35 to 299_639L,
        ),
        AranRoleGroup.DOCENTE_SECONDARIA_II to mapOf(
            0 to 202_236L, 9 to 231_047L, 15 to 252_843L, 21 to 281_033L, 28 to 299_639L, 35 to 314_410L,
        ),
        AranRoleGroup.ATA_CS to mapOf(
            0 to 145_472L, 9 to 157_990L, 15 to 167_110L, 21 to 176_285L, 28 to 183_055L, 35 to 187_995L,
        ),
        AranRoleGroup.ATA_AA_AT to mapOf(
            0 to 162_159L, 9 to 178_032L, 15 to 190_039L, 21 to 201_900L, 28 to 210_494L, 35 to 217_088L,
        ),
        AranRoleGroup.ATA_DSGA to mapOf(
            0 to 212_403L, 9 to 236_853L, 15 to 258_650L, 21 to 281_977L, 28 to 306_299L, 35 to 330_003L,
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
            stepYears >= 28 -> 32_030L
            stepYears >= 15 -> 25_210L
            else -> 20_510L
        }
        AranRoleGroup.ATA_CS -> "CIA" to 8_880L
        AranRoleGroup.ATA_AA_AT -> "CIA" to 9_780L
        AranRoleGroup.ATA_DSGA -> "Indennità direzione" to 25_266L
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
                "amministrativ" in role || "tecnic" in role || role.containsWord("aa") || role.containsWord("at") -> AranRoleGroup.ATA_AA_AT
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
                legalReference = "CCNL Istruzione e Ricerca 2022–24 del 5/11/2025, tabelle A2, A3, A4 e A5 (dal 1/1/2025)",
            )
        }

        val hasAllowanceLine = latestOrdinary.earnings.isEmpty() || latestOrdinary.earnings.any { line ->
            val desc = line.description.lowercase()
            desc.containsWord("rpd") || "retribuzione professionale" in desc || desc.containsWord("cia") ||
                "compenso individuale" in desc || "indennita" in desc || "indennità" in desc
        }
        val observed = latestOrdinary.grossCents
        val underpaidThreshold = (expectedTotal * 88L) / 100L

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
            legalReference = "CCNL Istruzione e Ricerca 2022–24 del 5/11/2025, tabelle A2, A3, A4 e A5 (dal 1/1/2025)",
        )
    }

    private fun formatEuro(cents: Long): String {
        val whole = cents / 100L
        val dec = (cents % 100L).toString().padStart(2, '0')
        return "$whole,$dec €"
    }
}
