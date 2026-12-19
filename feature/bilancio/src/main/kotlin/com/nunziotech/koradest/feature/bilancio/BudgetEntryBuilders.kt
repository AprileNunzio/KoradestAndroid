package com.nunziotech.koradest.feature.bilancio

import kotlinx.coroutines.CoroutineDispatcher
import com.nunziotech.koradest.core.domain.Computation
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.calc.CoupleSettlementEngine
import com.nunziotech.koradest.core.domain.calc.Debts
import com.nunziotech.koradest.core.domain.calc.DueItem
import com.nunziotech.koradest.core.domain.calc.FamilyBudget
import com.nunziotech.koradest.core.domain.calc.LedgerOrigin
import com.nunziotech.koradest.core.domain.calc.NetWorthCalculator
import com.nunziotech.koradest.core.domain.calc.PayoffStrategy
import com.nunziotech.koradest.core.domain.calc.Wallet
import com.nunziotech.koradest.core.domain.calc.WalletPicture
import com.nunziotech.koradest.core.domain.usecase.DeleteBudgetEntryUseCase
import com.nunziotech.koradest.core.domain.usecase.DeletePlannedItemUseCase
import com.nunziotech.koradest.core.domain.usecase.DeleteWalletItemUseCase
import com.nunziotech.koradest.core.domain.usecase.FamilyBudgetData
import com.nunziotech.koradest.core.domain.usecase.ObserveFamilyBudgetUseCase
import com.nunziotech.koradest.core.domain.usecase.ObserveSettingsUseCase
import com.nunziotech.koradest.core.domain.usecase.SaveBudgetEntryUseCase
import com.nunziotech.koradest.core.domain.usecase.SavePlannedItemUseCase
import com.nunziotech.koradest.core.domain.usecase.SaveWalletItemUseCase
import com.nunziotech.koradest.core.domain.usecase.SetEntrySourceUseCase
import com.nunziotech.koradest.core.domain.usecase.SetNoipaIncomeUseCase
import com.nunziotech.koradest.core.domain.usecase.SetSpendingLimitUseCase
import com.nunziotech.koradest.core.domain.usecase.SettleDueUseCase
import com.nunziotech.koradest.core.domain.usecase.UpdateSettingsUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.EntryAttribution
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.Frequency
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PlannedItem
import com.nunziotech.koradest.core.model.SplitRule
import com.nunziotech.koradest.feature.bilancio.household.BudgetHouseholdCoordinator
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal fun buildBudgetEntry(state: BudgetUiState, draft: EntryDraft, category: BudgetCategory, description: String, recurring: Boolean): BudgetEntry {
    val previous = state.ledger.firstOrNull { it.entry.id == draft.id }?.entry
    val cleanNotes = previous?.notes.orEmpty()
        .replace(com.nunziotech.koradest.core.domain.calc.Tax730Calculator.Tag730, "", ignoreCase = true)
        .replace(com.nunziotech.koradest.core.domain.calc.Tax730Calculator.TagCash, "", ignoreCase = true)
        .trim()
    val tags = buildList {
        if (cleanNotes.isNotEmpty()) add(cleanNotes)
        if (draft.type == MovementType.EXPENSE && draft.deductible730) {
            add(com.nunziotech.koradest.core.domain.calc.Tax730Calculator.Tag730)
        }
        if (draft.type == MovementType.EXPENSE && draft.cashPayment) {
            add(com.nunziotech.koradest.core.domain.calc.Tax730Calculator.TagCash)
        }
    }
    return BudgetEntry(
        id = draft.id,
        date = draft.date,
        description = description,
        amountCents = draft.amountCents,
        category = category,
        recurring = previous?.recurring ?: recurring,
        notes = tags.joinToString(" "),
        sourcePayslipId = previous?.sourcePayslipId,
    )
}

internal fun buildPlannedItem(state: BudgetUiState, draft: EntryDraft, category: BudgetCategory, description: String, settled: Int): PlannedItem {
    val existing = if (!draft.isNew && draft.target == DraftTarget.PLANNED) {
        state.plan.items.firstOrNull { it.id == draft.id }
    } else {
        null
    }
    val keepAnchor = existing != null &&
        existing.frequency == draft.frequency &&
        (existing.nextDue ?: existing.anchor) == draft.date
    return PlannedItem(
        id = draft.id,
        description = description,
        amountCents = draft.amountCents,
        category = category,
        frequency = draft.frequency,
        anchor = if (keepAnchor) existing.anchor else draft.date,
        settled = if (keepAnchor) existing.settled else settled,
        sourceId = draft.sourceId,
    )
}
