package com.nunziotech.koradest.feature.bilancio

import com.nunziotech.koradest.core.domain.calc.BudgetAdvice
import com.nunziotech.koradest.core.domain.calc.ConflictResolution
import com.nunziotech.koradest.core.domain.calc.DueItem
import com.nunziotech.koradest.core.domain.calc.HouseholdSettlementReport
import com.nunziotech.koradest.core.domain.calc.LedgerEntry
import com.nunziotech.koradest.core.domain.calc.LoanPlan
import com.nunziotech.koradest.core.domain.calc.MonthFlow
import com.nunziotech.koradest.core.domain.calc.MonthPicture
import com.nunziotech.koradest.core.domain.calc.NetWorthSummary
import com.nunziotech.koradest.core.domain.calc.PayoffMethod
import com.nunziotech.koradest.core.domain.calc.PayoffStrategy
import com.nunziotech.koradest.core.domain.calc.WalletPicture
import com.nunziotech.koradest.core.domain.repository.HouseholdSyncState
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.FamilyAsset
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Frequency
import com.nunziotech.koradest.core.model.HouseholdMember
import com.nunziotech.koradest.core.model.HouseholdMode
import com.nunziotech.koradest.core.model.SyncShare
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.core.model.SavingsGoal
import com.nunziotech.koradest.core.model.SplitRule
import java.time.LocalDate
import java.time.YearMonth

enum class BudgetTab { TODAY, MOVEMENTS, WEALTH, ACCOUNTS, DEBTS, ANALYSIS, PLAN, FAMILY_SYNC }

data class PayoffChoice(
    val extraCents: Long = 10_000L,
    val method: PayoffMethod = PayoffMethod.AVALANCHE,
    val includeMortgage: Boolean = false,
)

enum class DraftTarget { ENTRY, PLANNED }

data class EntryDraft(
    val id: String,
    val target: DraftTarget,
    val isNew: Boolean,
    val type: MovementType,
    val amount: String = "",
    val category: BudgetCategory? = null,
    val date: LocalDate,
    val note: String = "",
    val frequency: Frequency = Frequency.ONCE,
    val sourceId: String = "",
    val deductible730: Boolean = false,
    val cashPayment: Boolean = false,
    val memberId: String = "",
    val paidByMemberId: String = "",
    val splitRule: SplitRule = SplitRule.EQUAL_50_50,
    val ownerShareBps: Int = 5_000,
) {
    val amountCents: Long
        get() {
            val whole = amount.substringBefore(Separator).toLongOrNull() ?: 0L
            val decimals = amount.substringAfter(Separator, "").padEnd(Decimals, '0').take(Decimals).toLongOrNull() ?: 0L
            return whole * 100L + decimals
        }

    val isReady: Boolean
        get() = amountCents > 0L && category != null

    fun press(key: Char): EntryDraft {
        val next = when {
            key == Erase -> amount.dropLast(1)
            key == Separator && Separator in amount -> amount
            key == Separator -> amount.ifEmpty { "0" } + Separator
            !key.isDigit() -> amount
            amount == "0" -> key.toString()
            Separator in amount && amount.substringAfter(Separator).length >= Decimals -> amount
            Separator !in amount && amount.length >= WholeDigits -> amount
            else -> amount + key
        }
        return copy(amount = next)
    }

    companion object {
        const val Separator = ','
        const val Erase = '<'
        private const val Decimals = 2
        private const val WholeDigits = 7

        fun amountText(cents: Long): String {
            val decimals = cents % 100L
            return if (decimals == 0L) (cents / 100L).toString()
            else "${cents / 100L}$Separator${decimals.toString().padStart(Decimals, '0')}"
        }
    }
}

enum class BudgetNotice { SAVED, DELETED, SETTLED, FROM_NOIPA, ACCOUNT_IN_USE, SYNCED, PAIRED, CONFLICT_RESOLVED }

data class BudgetUiState(
    val today: LocalDate,
    val month: YearMonth,
    val loading: Boolean = true,
    val tab: BudgetTab = BudgetTab.TODAY,
    val ledger: List<LedgerEntry> = emptyList(),
    val plan: FamilyPlan = FamilyPlan(),
    val picture: MonthPicture? = null,
    val history: List<MonthFlow> = emptyList(),
    val advice: List<BudgetAdvice> = emptyList(),
    val upcoming: List<DueItem> = emptyList(),
    val monthDues: List<DueItem> = emptyList(),
    val noipaToRecord: List<com.nunziotech.koradest.core.domain.calc.NoipaCreditProposal> = emptyList(),
    val ignoredNoipaCredits: List<com.nunziotech.koradest.core.domain.calc.NoipaCreditProposal> = emptyList(),
    val tax730: com.nunziotech.koradest.core.domain.calc.Tax730Summary? = null,
    val summerFund: com.nunziotech.koradest.core.domain.calc.SummerFundPlan? = null,
    val spendingStats: com.nunziotech.koradest.core.domain.calc.SpendingStatisticsSummary? = null,
    val netWorth: NetWorthSummary? = null,
    val settlement: HouseholdSettlementReport? = null,
    val syncState: HouseholdSyncState = HouseholdSyncState(),
    val searchQuery: String = "",
    val csvImported: Int? = null,
    val filter: MovementType? = null,
    val memberFilter: String? = null,
    val draft: EntryDraft? = null,
    val limitEditor: BudgetCategory? = null,
    val wallet: WalletPicture? = null,
    val loans: List<LoanPlan> = emptyList(),
    val payoffChoice: PayoffChoice = PayoffChoice(),
    val payoff: PayoffStrategy? = null,
    val openLoanId: String? = null,
    val openLeaseId: String? = null,
    val form: WalletForm? = null,
    val deletePrompt: Boolean = false,
    val amountsHidden: Boolean = false,
    val homeDetailed: Boolean = false,
    val failure: AppError? = null,
    val notice: BudgetNotice? = null,
) {
    val monthEntries: List<LedgerEntry>
        get() {
            val query = searchQuery.trim().lowercase()
            val ownerId = plan.household.localOwner?.id.orEmpty()
            val activeMemberFilter = memberFilter?.takeIf { id ->
                plan.household.members.any { it.id == id }
            }
            return ledger.filter { item ->
                val matchesType = filter == null || item.entry.type == filter
                val attrMember = plan.household.entryAttributions[item.entry.id]?.memberId.orEmpty().ifBlank { ownerId }
                val matchesMember = activeMemberFilter == null || attrMember == activeMemberFilter
                if (query.isNotEmpty()) {
                    matchesType && matchesMember && (
                        item.entry.description.lowercase().contains(query) ||
                            item.entry.notes.lowercase().contains(query) ||
                            item.entry.category.name.lowercase().contains(query)
                        )
                } else {
                    YearMonth.from(item.entry.date) == month && matchesType && matchesMember
                }
            }
        }
}

sealed interface BudgetEvent {
    data class TabSelected(val tab: BudgetTab) : BudgetEvent
    data class MonthShifted(val months: Long) : BudgetEvent
    data class FilterSelected(val type: MovementType?) : BudgetEvent
    data class MemberFilterSelected(val memberId: String?) : BudgetEvent
    data class SearchChanged(val query: String) : BudgetEvent
    data class CsvChosen(val uri: String?) : BudgetEvent
    data class NewEntry(val type: MovementType, val target: DraftTarget = DraftTarget.ENTRY) : BudgetEvent
    data class EditEntry(val id: String) : BudgetEvent
    data class EditPlanned(val id: String) : BudgetEvent
    data class DraftChanged(val draft: EntryDraft) : BudgetEvent
    data object SaveDraft : BudgetEvent
    data object DraftDismissed : BudgetEvent
    data object DeleteRequested : BudgetEvent
    data object DeleteConfirmed : BudgetEvent
    data object DeleteDismissed : BudgetEvent
    data class Settle(val plannedId: String) : BudgetEvent
    data class SettleWithSource(val dueId: String, val sourceId: String) : BudgetEvent
    data class SettleParts(val dueId: String, val parts: List<com.nunziotech.koradest.core.model.PaymentPart>) : BudgetEvent
    data class SkipDue(val dueId: String) : BudgetEvent
    data class RecordNoipa(val sourceId: String) : BudgetEvent
    data class DismissNoipa(val sourceId: String) : BudgetEvent
    data class RestoreIgnoredNoipa(val sourceId: String) : BudgetEvent
    data class NewItem(val kind: FormKind) : BudgetEvent
    data class EditItem(val id: String) : BudgetEvent
    data class FormChanged(val form: WalletForm) : BudgetEvent
    data object FormSaved : BudgetEvent
    data object FormDismissed : BudgetEvent
    data class LoanOpened(val id: String?) : BudgetEvent
    data class LeaseOpened(val id: String?) : BudgetEvent
    data class LeasePostponed(val leaseId: String, val newDate: LocalDate) : BudgetEvent
    data class LeaseIstatApplied(val leaseId: String, val newRentCents: Long) : BudgetEvent
    data class LeaseDepositStatusChanged(
        val leaseId: String,
        val status: com.nunziotech.koradest.core.model.LeaseDepositStatus,
    ) : BudgetEvent
    data class PayoffChanged(val choice: PayoffChoice) : BudgetEvent
    data class LimitRequested(val category: BudgetCategory) : BudgetEvent
    data class LimitSaved(val monthlyCents: Long) : BudgetEvent
    data object LimitDismissed : BudgetEvent
    data class NoipaIncomeToggled(val enabled: Boolean) : BudgetEvent
    data object AmountsToggled : BudgetEvent
    data object HomeDetailToggled : BudgetEvent
    data object FeedbackShown : BudgetEvent
    data class HouseholdModeChanged(val mode: HouseholdMode) : BudgetEvent
    data class SyncShareToggled(val kind: SyncShare) : BudgetEvent
    data class SaveHouseholdMember(val member: HouseholdMember) : BudgetEvent
    data class DeleteHouseholdMember(val memberId: String) : BudgetEvent
    data class SaveSavingsGoal(val goal: SavingsGoal) : BudgetEvent
    data class ContributeSavingsGoal(
        val goalId: String,
        val amountCents: Long,
        val memberId: String,
        val note: String,
    ) : BudgetEvent
    data class DeleteSavingsGoal(val goalId: String) : BudgetEvent
    data class SaveFamilyAsset(val asset: FamilyAsset) : BudgetEvent
    data class DeleteFamilyAsset(val assetId: String) : BudgetEvent
    data class MarkSettlementPaid(val fromMemberId: String, val toMemberId: String, val amountCents: Long) : BudgetEvent
    data object StartPairingHost : BudgetEvent
    data object StopPairingHost : BudgetEvent
    data class PairWithPayload(val payload: String) : BudgetEvent
    data class SyncWithPeer(val peerId: String) : BudgetEvent
    data class TogglePeerAutoSync(val peerId: String, val enabled: Boolean) : BudgetEvent
    data class RemoveTrustedPeer(val peerId: String) : BudgetEvent
    data class ToggleLanDiscovery(val enabled: Boolean) : BudgetEvent
    data class ResolveSyncConflict(val conflictId: String, val resolution: ConflictResolution) : BudgetEvent
}
