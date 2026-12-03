package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.StaffCategory
import java.time.LocalDate

enum class EntitlementGroup {
    HEALTH,
    LEAVE_AND_PERMITS,
    FAMILY_AND_CHILDREN,
    CIVIC_AND_STUDY,
}

enum class EntitlementKey {
    SICK_LEAVE,
    MEDICAL_VISITS,
    WORK_INJURY_AND_SEVERE,
    ANNUAL_VACATION,
    FORMER_HOLIDAYS,
    PERSONAL_LEAVE,
    SHORT_PERMITS,
    BEREAVEMENT,
    MARRIAGE,
    LAW_104,
    LAW_104_EXTRAORDINARY_LEAVE,
    BLOOD_DONATION,
    CONTESTS_AND_EXAMS,
    STUDY_AND_TRAINING,
    PUBLIC_DUTY,
    CHILD_SICKNESS_UNDER_3,
    CHILD_SICKNESS_3_TO_8,
    PARENTAL_LEAVE,
    MATERNITY_PATERNITY,
    PATERNITY_LEAVE,
    PREGNANCY_HIGH_RISK,
    PRENATAL_VISITS,
    DAILY_BREASTFEEDING_RESTS,
}

data class FamilyEntitlementContext(
    val isFemale: Boolean = false,
    val isMale: Boolean = false,
    val hasLaw104Caregiving: Boolean = false,
    val hasPersonalLaw104: Boolean = false,
    val isPregnant: Boolean = false,
    val isHighRiskPregnancy: Boolean = false,
    val expectingChildAsFather: Boolean = false,
)

data class ContractEntitlement(
    val key: EntitlementKey,
    val group: EntitlementGroup,
    val paid: Boolean,
    val quotaValue: Int?,
    val secondaryValue: Int? = null,
    val usedInYear: Int = 0,
    val normReference: String,
    val forChildren: Boolean = false,
)

data class ContractEntitlementsSummary(
    val contractType: ContractType?,
    val staffCategory: StaffCategory,
    val hasChildren: Boolean,
    val seniorVacationTier: Boolean,
    val entitlements: List<ContractEntitlement>,
    val familyContext: FamilyEntitlementContext = FamilyEntitlementContext(),
)

object ContractEntitlementsCalculator {

    fun evaluate(
        contractType: ContractType?,
        staffCategory: StaffCategory,
        hasChildren: Boolean,
        seniorVacationTier: Boolean,
        absences: List<Absence>,
        today: LocalDate,
        familyContext: FamilyEntitlementContext = FamilyEntitlementContext(),
        contractDaysInSchoolYear: Int? = null,
    ): ContractEntitlementsSummary {
        val syStart = SickLeaveCalculator.schoolYearStart(today)
        val syEnd = LocalDate.of(syStart.year + 1, 8, 31)
        val yearAbsences = absences.filter { !it.endDate.isBefore(syStart) && !it.startDate.isAfter(syEnd) }
        fun used(cat: AbsenceCategory): Int = yearAbsences.filter { it.category == cat }.sumOf { it.days }
        fun usedHours(cat: AbsenceCategory): Int = yearAbsences.filter { it.category == cat }.sumOf { it.hours }

        val effectiveContract = contractType ?: ContractType.SHORT_SUBSTITUTION
        val isPermanent = effectiveContract == ContractType.PERMANENT
        val isFixedTerm = effectiveContract == ContractType.FIXED_TERM_UNTIL_31_AUGUST ||
            effectiveContract == ContractType.FIXED_TERM_UNTIL_30_JUNE
        val isShortSub = effectiveContract == ContractType.SHORT_SUBSTITUTION
        val isAta = staffCategory == StaffCategory.ATA

        val list = buildList {
            // 1. Health
            add(
                ContractEntitlement(
                    key = EntitlementKey.SICK_LEAVE,
                    group = EntitlementGroup.HEALTH,
                    paid = true,
                    quotaValue = when {
                        isPermanent -> 18
                        isFixedTerm -> 3
                        else -> 1
                    },
                    secondaryValue = when {
                        isPermanent -> 540
                        isFixedTerm -> 9
                        else -> 30
                    },
                    usedInYear = used(AbsenceCategory.SICK_LEAVE),
                    normReference = if (isPermanent) "Art. 17 CCNL Scuola" else "Art. 35 CCNL 2019-2021",
                ),
            )
            add(
                ContractEntitlement(
                    key = EntitlementKey.MEDICAL_VISITS,
                    group = EntitlementGroup.HEALTH,
                    paid = true,
                    quotaValue = if (isAta) 18 else null,
                    usedInYear = if (isAta) usedHours(AbsenceCategory.MEDICAL_VISIT) else used(AbsenceCategory.MEDICAL_VISIT),
                    normReference = if (isAta) "Art. 69 CCNL 2019-2021 (ARAN)" else "Art. 17 CCNL / D.Lgs. 165/2001",
                ),
            )
            add(
                ContractEntitlement(
                    key = EntitlementKey.WORK_INJURY_AND_SEVERE,
                    group = EntitlementGroup.HEALTH,
                    paid = true,
                    quotaValue = null,
                    usedInYear = used(AbsenceCategory.WORK_INJURY),
                    normReference = if (isPermanent) "Art. 17 c.9 & Art. 20 CCNL" else "Art. 35 c.11 CCNL 2019-2021",
                ),
            )

            // 2. Leave & Permits
            val proRataDays = contractDaysInSchoolYear?.takeIf {
                !isPermanent && effectiveContract != ContractType.FIXED_TERM_UNTIL_31_AUGUST
            }
            val proRata = proRataDays != null
            fun accrued(base: Int): Int = if (proRataDays != null) proRataQuota(base, proRataDays) else base
            val vacationQuota = accrued(if (seniorVacationTier || isPermanent) 32 else 30)
            add(
                ContractEntitlement(
                    key = EntitlementKey.ANNUAL_VACATION,
                    group = EntitlementGroup.LEAVE_AND_PERMITS,
                    paid = true,
                    quotaValue = vacationQuota,
                    usedInYear = used(AbsenceCategory.ANNUAL_LEAVE),
                    normReference = when {
                        isPermanent -> "Art. 13 CCNL Scuola"
                        proRata -> "Art. 19 c.2 CCNL 2006-09 (pro rata) / Art. 35 CCNL 2019-2021"
                        else -> "Art. 35 c.1-2 CCNL 2019-2021"
                    },
                ),
            )
            add(
                ContractEntitlement(
                    key = EntitlementKey.FORMER_HOLIDAYS,
                    group = EntitlementGroup.LEAVE_AND_PERMITS,
                    paid = true,
                    quotaValue = accrued(4),
                    usedInYear = used(AbsenceCategory.FORMER_HOLIDAYS),
                    normReference = "Art. 14 CCNL Scuola / L. 937/1977",
                ),
            )
            add(
                ContractEntitlement(
                    key = EntitlementKey.PERSONAL_LEAVE,
                    group = EntitlementGroup.LEAVE_AND_PERMITS,
                    paid = !isShortSub,
                    quotaValue = if (isShortSub) 6 else 3,
                    secondaryValue = if (!isShortSub && isAta) 18 else null,
                    usedInYear = used(AbsenceCategory.PERSONAL_LEAVE),
                    normReference = when {
                        isPermanent && isAta -> "Art. 67 CCNL 2019-2021"
                        isPermanent -> "Art. 15 c.2 CCNL Scuola"
                        isFixedTerm -> "Art. 35 c.12 CCNL 2019-2021"
                        else -> "Art. 35 c.13 CCNL 2019-2021"
                    },
                ),
            )
            add(
                ContractEntitlement(
                    key = EntitlementKey.SHORT_PERMITS,
                    group = EntitlementGroup.LEAVE_AND_PERMITS,
                    paid = true,
                    quotaValue = if (isAta) 36 else 18,
                    normReference = "Art. 16 CCNL Scuola",
                ),
            )
            add(
                ContractEntitlement(
                    key = EntitlementKey.BEREAVEMENT,
                    group = EntitlementGroup.LEAVE_AND_PERMITS,
                    paid = true,
                    quotaValue = 3,
                    usedInYear = used(AbsenceCategory.BEREAVEMENT),
                    normReference = if (isPermanent) "Art. 15 c.1 CCNL Scuola" else "Art. 35 c.8 CCNL 2019-2021",
                ),
            )
            add(
                ContractEntitlement(
                    key = EntitlementKey.MARRIAGE,
                    group = EntitlementGroup.LEAVE_AND_PERMITS,
                    paid = true,
                    quotaValue = 15,
                    usedInYear = used(AbsenceCategory.MARRIAGE),
                    normReference = if (isPermanent) "Art. 15 c.3 CCNL Scuola" else "Art. 35 c.9 CCNL 2019-2021",
                ),
            )
            add(
                ContractEntitlement(
                    key = EntitlementKey.LAW_104,
                    group = EntitlementGroup.LEAVE_AND_PERMITS,
                    paid = true,
                    quotaValue = 3,
                    secondaryValue = if (isAta) 18 else null,
                    usedInYear = used(AbsenceCategory.LAW_104),
                    normReference = if (isAta) "L. 104/1992 & Art. 68 CCNL 2019-2021" else "Art. 33 L. 104/1992",
                ),
            )
            if (familyContext.hasLaw104Caregiving) {
                add(
                    ContractEntitlement(
                        key = EntitlementKey.LAW_104_EXTRAORDINARY_LEAVE,
                        group = EntitlementGroup.FAMILY_AND_CHILDREN,
                        paid = true,
                        quotaValue = 2,
                        secondaryValue = 24,
                        usedInYear = used(AbsenceCategory.LAW_104),
                        normReference = "Art. 42 c.5 D.Lgs. 151/2001 (Congedo biennale L. 104)",
                    ),
                )
            }

            // 3. Civic & Study
            add(
                ContractEntitlement(
                    key = EntitlementKey.BLOOD_DONATION,
                    group = EntitlementGroup.CIVIC_AND_STUDY,
                    paid = true,
                    quotaValue = 1,
                    usedInYear = used(AbsenceCategory.BLOOD_DONATION),
                    normReference = "Art. 8 L. 219/2005",
                ),
            )
            add(
                ContractEntitlement(
                    key = EntitlementKey.CONTESTS_AND_EXAMS,
                    group = EntitlementGroup.CIVIC_AND_STUDY,
                    paid = isPermanent,
                    quotaValue = 8,
                    usedInYear = used(AbsenceCategory.STUDY_LEAVE),
                    normReference = if (isPermanent) "Art. 15 c.1 CCNL Scuola" else "Art. 35 c.14 CCNL 2019-2021",
                ),
            )
            add(
                ContractEntitlement(
                    key = EntitlementKey.STUDY_AND_TRAINING,
                    group = EntitlementGroup.CIVIC_AND_STUDY,
                    paid = !isShortSub,
                    quotaValue = if (isShortSub) null else 150,
                    secondaryValue = if (!isAta && !isShortSub) 5 else null,
                    usedInYear = used(AbsenceCategory.TRAINING),
                    normReference = if (isAta) "DPR 395/1988 (150 ore)" else "DPR 395/1988 & Art. 36 CCNL",
                ),
            )
            add(
                ContractEntitlement(
                    key = EntitlementKey.PUBLIC_DUTY,
                    group = EntitlementGroup.CIVIC_AND_STUDY,
                    paid = true,
                    quotaValue = null,
                    usedInYear = used(AbsenceCategory.PUBLIC_DUTY),
                    normReference = "D.Lgs. 267/2000 & L. 53/1990",
                ),
            )

            // 4. Gravidanza (donna)
            if (familyContext.isPregnant) {
                add(
                    ContractEntitlement(
                        key = EntitlementKey.PREGNANCY_HIGH_RISK,
                        group = EntitlementGroup.FAMILY_AND_CHILDREN,
                        paid = true,
                        quotaValue = 100,
                        usedInYear = used(AbsenceCategory.MATERNITY),
                        normReference = "Art. 17 D.Lgs. 151/2001 (Interdizione anticipata ASL)",
                        forChildren = true,
                    ),
                )
                add(
                    ContractEntitlement(
                        key = EntitlementKey.PRENATAL_VISITS,
                        group = EntitlementGroup.FAMILY_AND_CHILDREN,
                        paid = true,
                        quotaValue = null,
                        usedInYear = used(AbsenceCategory.MEDICAL_VISIT),
                        normReference = "Art. 14 D.Lgs. 151/2001 (Controlli prenatali)",
                        forChildren = true,
                    ),
                )
                if (!hasChildren) {
                    add(
                        ContractEntitlement(
                            key = EntitlementKey.MATERNITY_PATERNITY,
                            group = EntitlementGroup.FAMILY_AND_CHILDREN,
                            paid = true,
                            quotaValue = 5,
                            secondaryValue = 10,
                            usedInYear = used(AbsenceCategory.MATERNITY),
                            normReference = "Art. 16 D.Lgs. 151/2001 (Maternità obbligatoria)",
                            forChildren = true,
                        ),
                    )
                }
            }

            // 5. Paternità obbligatoria (uomo padre o in attesa)
            val showPaternityDedicated = familyContext.isMale && (hasChildren || familyContext.expectingChildAsFather)
            if (showPaternityDedicated) {
                add(
                    ContractEntitlement(
                        key = EntitlementKey.PATERNITY_LEAVE,
                        group = EntitlementGroup.FAMILY_AND_CHILDREN,
                        paid = true,
                        quotaValue = 10,
                        secondaryValue = 20,
                        usedInYear = used(AbsenceCategory.MATERNITY),
                        normReference = "Art. 27-bis D.Lgs. 151/2001 (D.Lgs. 105/2022)",
                        forChildren = true,
                    ),
                )
            }

            // 6. Family & Children (when user declares having children or expecting)
            if (hasChildren || familyContext.expectingChildAsFather) {
                add(
                    ContractEntitlement(
                        key = EntitlementKey.CHILD_SICKNESS_UNDER_3,
                        group = EntitlementGroup.FAMILY_AND_CHILDREN,
                        paid = !isShortSub,
                        quotaValue = 30,
                        usedInYear = used(AbsenceCategory.CHILD_SICKNESS),
                        normReference = "Art. 34 CCNL 2019-2021 & Art. 47 D.Lgs. 151/2001",
                        forChildren = true,
                    ),
                )
                add(
                    ContractEntitlement(
                        key = EntitlementKey.CHILD_SICKNESS_3_TO_8,
                        group = EntitlementGroup.FAMILY_AND_CHILDREN,
                        paid = false,
                        quotaValue = 5,
                        usedInYear = used(AbsenceCategory.CHILD_SICKNESS),
                        normReference = "Art. 34 c.4 CCNL 2019-2021 & Art. 47 c.2 D.Lgs. 151/2001",
                        forChildren = true,
                    ),
                )
                add(
                    ContractEntitlement(
                        key = EntitlementKey.PARENTAL_LEAVE,
                        group = EntitlementGroup.FAMILY_AND_CHILDREN,
                        paid = true,
                        quotaValue = 30,
                        secondaryValue = 80,
                        usedInYear = used(AbsenceCategory.PARENTAL_LEAVE),
                        normReference = "Art. 34 CCNL 2019-2021 & L. Bilancio 2025/2026",
                        forChildren = true,
                    ),
                )
                if (!showPaternityDedicated) {
                    add(
                        ContractEntitlement(
                            key = EntitlementKey.MATERNITY_PATERNITY,
                            group = EntitlementGroup.FAMILY_AND_CHILDREN,
                            paid = true,
                            quotaValue = 5,
                            secondaryValue = 10,
                            usedInYear = used(AbsenceCategory.MATERNITY),
                            normReference = "D.Lgs. 151/2001 & D.Lgs. 105/2022",
                            forChildren = true,
                        ),
                    )
                }
                add(
                    ContractEntitlement(
                        key = EntitlementKey.DAILY_BREASTFEEDING_RESTS,
                        group = EntitlementGroup.FAMILY_AND_CHILDREN,
                        paid = true,
                        quotaValue = 2,
                        normReference = "Art. 39 D.Lgs. 151/2001",
                        forChildren = true,
                    ),
                )
            }
        }

        return ContractEntitlementsSummary(
            contractType = contractType,
            staffCategory = staffCategory,
            hasChildren = hasChildren,
            seniorVacationTier = seniorVacationTier || isPermanent,
            entitlements = list,
            familyContext = familyContext,
        )
    }

    /**
     * Quota maturata in proporzione ai mesi di servizio nell'anno scolastico: la frazione di mese
     * pari o superiore a 15 giorni vale come mese intero; arrotondamento all'unità più vicina.
     */
    fun proRataQuota(annualBase: Int, contractDays: Int): Int {
        val months = ((contractDays.coerceAtLeast(0) + HalfMonthDays) / MonthDays).coerceAtMost(MonthsInYear)
        return Math.round(annualBase * months / MonthsInYear.toDouble()).toInt()
    }

    private const val MonthDays = 30
    private const val HalfMonthDays = 15
    private const val MonthsInYear = 12
}
