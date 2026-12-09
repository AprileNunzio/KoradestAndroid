package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.EntryAttribution
import com.nunziotech.koradest.core.model.HouseholdConfig
import com.nunziotech.koradest.core.model.HouseholdMember
import com.nunziotech.koradest.core.model.HouseholdMode
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.core.model.SplitRule

data class MemberLedgerSummary(
    val member: HouseholdMember,
    val incomeCents: Long,
    val paidSharedCents: Long,
    val owedSharedCents: Long,
    val personalExpenseCents: Long,
    val settledAdjustmentCents: Long = 0L,
) {
    val netSettlementCents: Long
        get() = paidSharedCents - owedSharedCents + settledAdjustmentCents
}

data class SettlementTransfer(
    val fromMember: HouseholdMember,
    val toMember: HouseholdMember,
    val amountCents: Long,
)

data class HouseholdSettlementReport(
    val mode: HouseholdMode,
    val members: List<MemberLedgerSummary>,
    val totalSharedExpensesCents: Long,
    val transfers: List<SettlementTransfer>,
)

object CoupleSettlementEngine {

    private const val FullBasisPoints = 10_000L

    fun calculate(
        entries: List<BudgetEntry>,
        household: HouseholdConfig,
        month: java.time.YearMonth? = null,
    ): HouseholdSettlementReport {
        val members = household.members
        if (members.size < 2) {
            val single = members.firstOrNull()?.let { member ->
                val income = entries.filter { it.type == MovementType.INCOME }.sumOf { it.amountCents }
                val expense = entries.filter { it.type == MovementType.EXPENSE }.sumOf { it.amountCents }
                listOf(MemberLedgerSummary(member, income, expense, expense, 0L))
            }.orEmpty()
            return HouseholdSettlementReport(household.mode, single, 0L, emptyList())
        }

        val defaultOwnerId = household.localOwner?.id ?: members.first().id
        val incomeByMember = members.associate { it.id to 0L }.toMutableMap()
        val paidSharedByMember = members.associate { it.id to 0L }.toMutableMap()
        val owedSharedByMember = members.associate { it.id to 0L }.toMutableMap()
        val personalByMember = members.associate { it.id to 0L }.toMutableMap()
        val settledAdjustmentByMember = members.associate { it.id to 0L }.toMutableMap()
        var totalShared = 0L

        for (entry in entries) {
            if (entry.type != MovementType.INCOME) continue
            val attr = household.entryAttributions[entry.id] ?: EntryAttribution(memberId = defaultOwnerId)
            val actorId = attr.memberId.takeIf { it in incomeByMember } ?: defaultOwnerId
            incomeByMember[actorId] = (incomeByMember[actorId] ?: 0L) + entry.amountCents
        }

        for (entry in entries) {
            if (entry.type == MovementType.INCOME) continue
            val attr = household.entryAttributions[entry.id] ?: EntryAttribution(memberId = defaultOwnerId)
            val actorId = attr.memberId.takeIf { it in incomeByMember } ?: defaultOwnerId
            val payerId = attr.paidByMemberId.takeIf { it in paidSharedByMember } ?: actorId
            if (household.mode == HouseholdMode.SHARED_POOL) {
                paidSharedByMember[payerId] = (paidSharedByMember[payerId] ?: 0L) + entry.amountCents
                val equalShare = entry.amountCents / members.size
                val remainder = entry.amountCents - equalShare * members.size
                members.forEachIndexed { idx, m ->
                    owedSharedByMember[m.id] = (owedSharedByMember[m.id] ?: 0L) + equalShare + if (idx == 0) remainder else 0L
                }
                totalShared += entry.amountCents
                continue
            }

            when (attr.splitRule) {
                SplitRule.PERSONAL_100 -> {
                    personalByMember[payerId] = (personalByMember[payerId] ?: 0L) + entry.amountCents
                }
                SplitRule.EQUAL_50_50 -> {
                    paidSharedByMember[payerId] = (paidSharedByMember[payerId] ?: 0L) + entry.amountCents
                    val share = entry.amountCents / members.size
                    val rem = entry.amountCents - share * members.size
                    members.forEachIndexed { idx, m ->
                        owedSharedByMember[m.id] = (owedSharedByMember[m.id] ?: 0L) + share + if (idx == 0) rem else 0L
                    }
                    totalShared += entry.amountCents
                }
                SplitRule.PROPORTIONAL_INCOME -> {
                    paidSharedByMember[payerId] = (paidSharedByMember[payerId] ?: 0L) + entry.amountCents
                    val rawWeights = members.map { member ->
                        val declared = member.monthlyIncomeCents
                        val observed = incomeByMember[member.id] ?: 0L
                        (if (declared > 0L) declared else observed).coerceAtLeast(0L)
                    }
                    val totalRaw = rawWeights.sum()
                    val weights = if (totalRaw > 0L) rawWeights else List(members.size) { 1L }
                    val totalWeight = if (totalRaw > 0L) totalRaw else members.size.toLong()
                    var allocated = 0L
                    members.forEachIndexed { idx, m ->
                        val share = if (idx == members.lastIndex) {
                            entry.amountCents - allocated
                        } else {
                            java.math.BigDecimal.valueOf(entry.amountCents)
                                .multiply(java.math.BigDecimal.valueOf(weights[idx]))
                                .divide(java.math.BigDecimal.valueOf(totalWeight), 0, java.math.RoundingMode.DOWN)
                                .toLong()
                        }
                        allocated += share
                        owedSharedByMember[m.id] = (owedSharedByMember[m.id] ?: 0L) + share
                    }
                    totalShared += entry.amountCents
                }
                SplitRule.CUSTOM_PERCENT -> {
                    paidSharedByMember[payerId] = (paidSharedByMember[payerId] ?: 0L) + entry.amountCents
                    val bps = attr.ownerShareBps.toLong().coerceIn(0L, FullBasisPoints)
                    val primaryShare = java.math.BigDecimal.valueOf(entry.amountCents)
                        .multiply(java.math.BigDecimal.valueOf(bps))
                        .divide(java.math.BigDecimal.valueOf(FullBasisPoints), 0, java.math.RoundingMode.DOWN)
                        .toLong()
                    val rest = entry.amountCents - primaryShare
                    val others = members.filterNot { it.id == payerId }
                    owedSharedByMember[payerId] = (owedSharedByMember[payerId] ?: 0L) + primaryShare
                    if (others.isNotEmpty()) {
                        val otherShare = rest / others.size
                        val rem = rest - otherShare * others.size
                        others.forEachIndexed { idx, m ->
                            owedSharedByMember[m.id] = (owedSharedByMember[m.id] ?: 0L) + otherShare + if (idx == 0) rem else 0L
                        }
                    }
                    totalShared += entry.amountCents
                }
            }
        }

        if (household.mode == HouseholdMode.SPLIT_EXPENSES) {
            val activeMonths = if (month != null) {
                setOf(month)
            } else {
                entries.map { java.time.YearMonth.from(it.date) }.toSet()
            }
            for (record in household.settlements) {
                if (record.amountCents <= 0L) continue
                if (activeMonths.isNotEmpty() && java.time.YearMonth.from(record.date) !in activeMonths) continue
                if (record.fromMemberId !in settledAdjustmentByMember || record.toMemberId !in settledAdjustmentByMember) continue
                if (record.fromMemberId == record.toMemberId) continue
                settledAdjustmentByMember[record.fromMemberId] =
                    (settledAdjustmentByMember[record.fromMemberId] ?: 0L) + record.amountCents
                settledAdjustmentByMember[record.toMemberId] =
                    (settledAdjustmentByMember[record.toMemberId] ?: 0L) - record.amountCents
            }
        }

        val summaries = members.map { member ->
            MemberLedgerSummary(
                member = member,
                incomeCents = incomeByMember[member.id] ?: 0L,
                paidSharedCents = paidSharedByMember[member.id] ?: 0L,
                owedSharedCents = owedSharedByMember[member.id] ?: 0L,
                personalExpenseCents = personalByMember[member.id] ?: 0L,
                settledAdjustmentCents = settledAdjustmentByMember[member.id] ?: 0L,
            )
        }
        val transfers = if (household.mode == HouseholdMode.SPLIT_EXPENSES) {
            computeMinimalTransfers(summaries)
        } else {
            emptyList()
        }
        return HouseholdSettlementReport(
            mode = household.mode,
            members = summaries,
            totalSharedExpensesCents = totalShared,
            transfers = transfers,
        )
    }

    private fun computeMinimalTransfers(summaries: List<MemberLedgerSummary>): List<SettlementTransfer> {
        val creditors = summaries
            .filter { it.netSettlementCents > 0L }
            .map { it.member to it.netSettlementCents }
            .sortedByDescending { it.second }
            .toMutableList()
        val debtors = summaries
            .filter { it.netSettlementCents < 0L }
            .map { it.member to -it.netSettlementCents }
            .sortedByDescending { it.second }
            .toMutableList()
        val transfers = ArrayList<SettlementTransfer>()
        var cIdx = 0
        var dIdx = 0
        while (cIdx < creditors.size && dIdx < debtors.size) {
            val (creditor, credit) = creditors[cIdx]
            val (debtor, debt) = debtors[dIdx]
            val settled = minOf(credit, debt)
            if (settled > 0L) {
                transfers += SettlementTransfer(fromMember = debtor, toMember = creditor, amountCents = settled)
            }
            val remCredit = credit - settled
            val remDebt = debt - settled
            if (remCredit == 0L) cIdx++ else creditors[cIdx] = creditor to remCredit
            if (remDebt == 0L) dIdx++ else debtors[dIdx] = debtor to remDebt
        }
        return transfers
    }
}
