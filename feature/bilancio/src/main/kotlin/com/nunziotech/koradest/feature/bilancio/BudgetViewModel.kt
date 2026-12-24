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

private const val UpcomingDays = 45L

@HiltViewModel
class BudgetViewModel @Inject constructor(
    observeBudget: ObserveFamilyBudgetUseCase,
    observeSettings: ObserveSettingsUseCase,
    private val updateSettings: UpdateSettingsUseCase,
    private val saveEntry: SaveBudgetEntryUseCase,
    private val deleteEntry: DeleteBudgetEntryUseCase,
    private val savePlanned: SavePlannedItemUseCase,
    private val deletePlanned: DeletePlannedItemUseCase,
    private val settleDue: SettleDueUseCase,
    private val saveItem: SaveWalletItemUseCase,
    private val deleteItem: DeleteWalletItemUseCase,
    private val setSource: SetEntrySourceUseCase,
    private val setLimit: SetSpendingLimitUseCase,
    private val setNoipaIncome: SetNoipaIncomeUseCase,
    private val householdCoordinator: BudgetHouseholdCoordinator,
    private val csvSource: BudgetCsvSource,
    clock: Clock,
    @Computation private val computation: CoroutineDispatcher,
) : ViewModel() {

    private val today = LocalDate.now(clock)
    private val mutableState = MutableStateFlow(BudgetUiState(today = today, month = YearMonth.from(today)))
    val state: StateFlow<BudgetUiState> = mutableState.asStateFlow()
    @Volatile private var data: FamilyBudgetData? = null
    private val discoveryAutoStarted = java.util.concurrent.atomic.AtomicBoolean(false)

    init {
        viewModelScope.launch(computation) {
            observeBudget().collect { latest ->
                data = latest
                mutableState.update { project(it, latest) }
                if (latest.plan.household.trustedPeers.isNotEmpty() && discoveryAutoStarted.compareAndSet(false, true)) {
                    householdCoordinator.startDiscoveryIfNeeded(mutableState.value)
                }
            }
        }
        viewModelScope.launch {
            observeSettings().collect { settings ->
                mutableState.update { it.copy(amountsHidden = settings.hideAmounts) }
            }
        }
        viewModelScope.launch {
            householdCoordinator.observeSync().collect { sync ->
                mutableState.update { it.copy(syncState = sync) }
            }
        }
    }

    override fun onCleared() {
        householdCoordinator.stopDiscovery()
    }

    private fun project(current: BudgetUiState, latest: FamilyBudgetData): BudgetUiState {
        val ledger = FamilyBudget.ledger(latest.entries, latest.noipa, latest.archive, latest.plan, today)
        val currentMonth = YearMonth.from(today)
        val monthDue = if (current.month < currentMonth) {
            emptyList()
        } else {
            FamilyBudget.dueItems(latest.plan, current.month.atEndOfMonth())
        }
        val spendingStats = com.nunziotech.koradest.core.domain.calc.SpendingStatisticsCalculator.analyze(
            ledger, current.month, today, monthDue,
        )
        val currentStats = if (current.month == currentMonth) {
            spendingStats
        } else {
            val thisMonthDue = FamilyBudget.dueItems(latest.plan, currentMonth.atEndOfMonth())
            com.nunziotech.koradest.core.domain.calc.SpendingStatisticsCalculator.analyze(
                ledger, currentMonth, today, thisMonthDue,
            )
        }
        val picture = FamilyBudget.picture(ledger, latest.plan, current.month, today, spendingStats.totalRecommendedReserveCents)
        val history = FamilyBudget.history(ledger, today)
        val thisMonth = FamilyBudget.picture(ledger, latest.plan, currentMonth, today, currentStats.totalRecommendedReserveCents)
        val limit = today.plusDays(UpcomingDays)
        val expected = ledger
            .filter { it.expected && !it.entry.date.isAfter(limit) }
            .map {
                DueItem(it.entry.date, it.entry.description, it.entry.amountCents, it.entry.category, null, false)
            }
        val wallet = Wallet.picture(latest.plan, ledger, today)
        val loans = latest.plan.loans.map(Debts::schedule)
        val cardDues = wallet.cards.mapNotNull { status ->
            status.statement?.let {
                DueItem(
                    it.chargeOn, status.card.name, it.chargeCents, BudgetCategory.OTHER_EXPENSE,
                    "${SettleDueUseCase.CardPrefix}:${status.card.id}", true,
                )
            }
        }
        val ignoredIds = latest.plan.ignoredNoipaSourceIds
        val allNoipaProposals = FamilyBudget.unrecordedNoipaCredits(latest.noipa, latest.archive, latest.entries, today)
        val noipaToRecord = allNoipaProposals.filterNot { it.sourceId in ignoredIds }
        val ignoredNoipaCredits = allNoipaProposals.filter { it.sourceId in ignoredIds }
        val tax730 = com.nunziotech.koradest.core.domain.calc.Tax730Calculator.summarize(
            latest.entries, latest.plan, latest.noipa.certificates, current.month.year, latest.noipa.payslips,
        )
        val summerFund = com.nunziotech.koradest.core.domain.calc.Tax730Calculator.summerFund(history, today)
        val avgMonthlyExpense = history.map { it.expenseCents }.filter { it > 0L }.let { list ->
            if (list.isEmpty()) picture.spentCents else list.sum() / list.size
        }
        val netWorth = NetWorthCalculator.calculate(latest.plan, wallet, loans, avgMonthlyExpense, today)
        val monthOnlyEntries = ledger.filter { YearMonth.from(it.entry.date) == current.month }.map { it.entry }
        val settlement = CoupleSettlementEngine.calculate(monthOnlyEntries, latest.plan.household, current.month)
        return current.copy(
            wallet = wallet,
            loans = loans,
            payoff = payoff(latest.plan, wallet, current.payoffChoice),
            loading = false,
            ledger = ledger,
            plan = latest.plan,
            picture = picture,
            history = history,
            advice = FamilyBudget.advice(thisMonth, history, latest.plan, today),
            upcoming = (FamilyBudget.dueItems(latest.plan, limit) + cardDues + expected).sortedBy { it.date },
            monthDues = FamilyBudget.dueItems(latest.plan, current.month.atEndOfMonth()).filter { due ->
                val dueMonth = YearMonth.from(due.date)
                dueMonth == current.month || (current.month == currentMonth && dueMonth < currentMonth)
            },
            noipaToRecord = noipaToRecord,
            ignoredNoipaCredits = ignoredNoipaCredits,
            tax730 = tax730,
            summerFund = summerFund,
            spendingStats = spendingStats,
            netWorth = netWorth,
            settlement = settlement,
        )
    }

    private fun payoff(plan: FamilyPlan, wallet: WalletPicture, choice: PayoffChoice): PayoffStrategy? {
        val debts = Debts.debts(plan.loans, wallet.cards, choice.includeMortgage)
        return if (debts.isEmpty()) null else Debts.strategy(debts, choice.extraCents, choice.method)
    }

    fun onEvent(event: BudgetEvent) {
        if (householdCoordinator.handle(event, mutableState.value, today, ::performOptional)) return
        when (event) {
            is BudgetEvent.TabSelected -> mutableState.update { it.copy(tab = event.tab) }
            is BudgetEvent.MonthShifted -> mutableState.update { current ->
                val moved = current.copy(month = current.month.plusMonths(event.months))
                data?.let { project(moved, it) } ?: moved
            }
            is BudgetEvent.FilterSelected -> mutableState.update { it.copy(filter = event.type) }
            is BudgetEvent.MemberFilterSelected -> mutableState.update { it.copy(memberFilter = event.memberId) }
            is BudgetEvent.SearchChanged -> mutableState.update { it.copy(searchQuery = event.query) }
            is BudgetEvent.CsvChosen -> importCsv(event.uri)
            is BudgetEvent.NewEntry -> newDraft(event.type, event.target)
            is BudgetEvent.EditEntry -> editEntry(event.id)
            is BudgetEvent.EditPlanned -> {
                if (':' in event.id) openForm(event.id.substringAfter(':')) else editPlanned(event.id)
            }
            is BudgetEvent.NewItem -> mutableState.update {
                it.copy(form = WalletForm.blank(UUID.randomUUID().toString(), event.kind, it.plan, today))
            }
            is BudgetEvent.EditItem -> openForm(event.id)
            is BudgetEvent.FormChanged -> mutableState.update { it.copy(form = event.form) }
            BudgetEvent.FormSaved -> saveForm()
            BudgetEvent.FormDismissed -> mutableState.update { it.copy(form = null, deletePrompt = false) }
            is BudgetEvent.LoanOpened -> mutableState.update { it.copy(openLoanId = event.id) }
            is BudgetEvent.LeaseOpened -> mutableState.update { it.copy(openLeaseId = event.id) }
            is BudgetEvent.LeasePostponed -> perform(BudgetNotice.SAVED) {
                settleDue.postponeLease(event.leaseId, event.newDate)
            }
            is BudgetEvent.LeaseIstatApplied -> perform(BudgetNotice.SAVED) {
                settleDue.applyLeaseIstat(event.leaseId, event.newRentCents)
            }
            is BudgetEvent.LeaseDepositStatusChanged -> perform(BudgetNotice.SAVED) {
                settleDue.setLeaseDepositStatus(event.leaseId, event.status)
            }
            is BudgetEvent.PayoffChanged -> mutableState.update { current ->
                val wallet = current.wallet
                current.copy(
                    payoffChoice = event.choice,
                    payoff = wallet?.let { payoff(current.plan, it, event.choice) },
                )
            }
            is BudgetEvent.DraftChanged -> mutableState.update { it.copy(draft = event.draft) }
            BudgetEvent.SaveDraft -> persist()
            BudgetEvent.DraftDismissed -> mutableState.update { it.copy(draft = null, deletePrompt = false) }
            BudgetEvent.DeleteRequested -> mutableState.update { it.copy(deletePrompt = true) }
            BudgetEvent.DeleteConfirmed -> delete()
            BudgetEvent.DeleteDismissed -> mutableState.update { it.copy(deletePrompt = false) }
            is BudgetEvent.Settle -> perform(BudgetNotice.SETTLED) { settleDue(event.plannedId, today) }
            is BudgetEvent.SettleWithSource -> settleWithSource(event.dueId, event.sourceId)
            is BudgetEvent.SettleParts -> perform(BudgetNotice.SETTLED) { settleDue(event.dueId, today, event.parts) }
            is BudgetEvent.SkipDue -> perform(BudgetNotice.SAVED) { settleDue.skip(event.dueId) }
            is BudgetEvent.RecordNoipa -> recordNoipa(event.sourceId)
            is BudgetEvent.LimitRequested -> mutableState.update { it.copy(limitEditor = event.category) }
            is BudgetEvent.LimitSaved -> saveLimit(event.monthlyCents)
            BudgetEvent.LimitDismissed -> mutableState.update { it.copy(limitEditor = null) }
            is BudgetEvent.NoipaIncomeToggled -> perform(BudgetNotice.SAVED) { setNoipaIncome(event.enabled) }
            BudgetEvent.AmountsToggled -> toggleAmounts()
            BudgetEvent.HomeDetailToggled -> mutableState.update { it.copy(homeDetailed = !it.homeDetailed) }
            BudgetEvent.FeedbackShown -> mutableState.update { it.copy(failure = null, notice = null, csvImported = null) }
            else -> Unit
        }
    }

    private fun settleWithSource(dueId: String, sourceId: String) {
        val plan = mutableState.value.plan
        val prefix = dueId.substringBefore(':', "")
        val rawId = dueId.substringAfter(':')
        perform(BudgetNotice.SETTLED) {
            when (prefix) {
                com.nunziotech.koradest.core.domain.usecase.SettleDueUseCase.LeasePrefix -> {
                    val lease = plan.leases.firstOrNull { it.id == rawId }
                        ?: return@perform Outcome.Failure(AppError.Validation("lease"))
                    settleDue(dueId, today, listOf(com.nunziotech.koradest.core.model.PaymentPart(sourceId, lease.remainingCents)))
                }
                com.nunziotech.koradest.core.domain.usecase.SettleDueUseCase.LoanPrefix -> {
                    val loan = plan.loans.firstOrNull { it.id == rawId }
                    val nextDate = loan?.let { com.nunziotech.koradest.core.domain.calc.Debts.schedule(it).installments.firstOrNull()?.date }
                    val outcome = settleDue(dueId, today)
                    if (outcome is Outcome.Success && loan != null && !loan.withheldFromPay && nextDate != null && sourceId.isNotBlank()) {
                        setSource("loan:${loan.id}:$nextDate", sourceId)
                    } else {
                        outcome
                    }
                }
                com.nunziotech.koradest.core.domain.usecase.SettleDueUseCase.CardPrefix -> {
                    settleDue(dueId, today)
                }
                else -> {
                    val dueDate = plan.items.firstOrNull { it.id == dueId }?.nextDue
                    val outcome = settleDue(dueId, today)
                    if (outcome is Outcome.Success && dueDate != null && sourceId.isNotBlank()) {
                        setSource("plan:$dueId:$dueDate", sourceId)
                    } else {
                        outcome
                    }
                }
            }
        }
    }

    private fun importCsv(uri: String?) {
        if (uri == null) return
        val existing = data?.entries.orEmpty()
        val accountId = defaultSource()
        val ownerId = mutableState.value.plan.household.localOwner?.id.orEmpty()
        viewModelScope.launch(computation) {
            val text = csvSource.readText(uri)
            if (text == null) {
                mutableState.update { it.copy(failure = AppError.Storage) }
                return@launch
            }
            val parsed = com.nunziotech.koradest.core.domain.calc.BankCsvImporter.parse(text, existing)
            var count = 0
            for (entry in parsed) {
                val saved = saveEntry(entry)
                if (saved is Outcome.Failure) {
                    mutableState.update { it.copy(failure = saved.error) }
                    return@launch
                }
                if (accountId.isNotEmpty()) setSource(entry.id, accountId)
                if (ownerId.isNotBlank()) {
                    householdCoordinator.setEntryAttribution.set(
                        entry.id,
                        EntryAttribution(memberId = ownerId, paidByMemberId = ownerId),
                    )
                }
                count++
            }
            mutableState.update { it.copy(csvImported = count) }
        }
    }

    private fun recordNoipa(sourceId: String) {
        val current = mutableState.value
        val proposal = (current.noipaToRecord + current.ignoredNoipaCredits)
            .firstOrNull { it.sourceId == sourceId } ?: return
        val accountId = defaultSource()
        val ownerId = current.plan.household.localOwner?.id.orEmpty()
        val entry = BudgetEntry(
            id = "noipa-rec:${UUID.randomUUID()}",
            date = proposal.date,
            description = proposal.description,
            amountCents = proposal.amountCents,
            category = proposal.category,
            recurring = false,
            notes = "NoiPA",
            sourcePayslipId = proposal.sourceId,
        )
        perform(BudgetNotice.SAVED) {
            val saved = saveEntry(entry)
            if (saved is Outcome.Failure) {
                saved
            } else {
                val src = setSource(entry.id, accountId)
                if (src is Outcome.Failure) {
                    src
                } else {
                    if (ownerId.isNotBlank()) {
                        householdCoordinator.setEntryAttribution.set(
                            entry.id,
                            EntryAttribution(memberId = ownerId, paidByMemberId = ownerId),
                        )
                    }
                    householdCoordinator.setNoipaCreditIgnored(sourceId, ignored = false)
                }
            }
        }
    }

    private fun toggleAmounts() {
        val next = !mutableState.value.amountsHidden
        mutableState.update { it.copy(amountsHidden = next) }
        viewModelScope.launch { updateSettings { it.copy(hideAmounts = next) } }
    }

    private fun openForm(id: String) {
        mutableState.update { it.copy(form = WalletForm.of(id, it.plan) ?: it.form) }
    }

    private fun saveForm() {
        val current = mutableState.value
        val item = current.form?.toItem(current.plan, today) ?: return
        perform(BudgetNotice.SAVED) { saveItem(item) }
    }

    private fun defaultSource(): String {
        val accounts = mutableState.value.plan.accounts
        return (accounts.firstOrNull { it.receivesNoipa } ?: accounts.firstOrNull())?.id.orEmpty()
    }

    private fun newDraft(type: MovementType, target: DraftTarget) {
        val source = defaultSource()
        val ownerId = mutableState.value.plan.household.localOwner?.id.orEmpty()
        mutableState.update {
            it.copy(
                draft = EntryDraft(
                    id = UUID.randomUUID().toString(),
                    target = target,
                    isNew = true,
                    type = type,
                    date = today,
                    sourceId = source,
                    frequency = if (target == DraftTarget.PLANNED) Frequency.MONTHLY else Frequency.ONCE,
                    memberId = ownerId,
                    paidByMemberId = ownerId,
                    splitRule = SplitRule.EQUAL_50_50,
                ),
            )
        }
    }

    private fun editEntry(id: String) {
        val found = mutableState.value.ledger.firstOrNull { it.entry.id == id } ?: return
        if (found.origin == LedgerOrigin.NOIPA) {
            mutableState.update { it.copy(notice = BudgetNotice.FROM_NOIPA) }
            return
        }
        val entry = found.entry
        mutableState.update {
            val attr = it.plan.household.entryAttributions[entry.id]
            val ownerId = it.plan.household.localOwner?.id.orEmpty()
            val lowerNotes = entry.notes.lowercase()
            it.copy(
                draft = EntryDraft(
                    id = entry.id,
                    target = DraftTarget.ENTRY,
                    isNew = false,
                    type = entry.type,
                    amount = EntryDraft.amountText(entry.amountCents),
                    category = entry.category,
                    date = entry.date,
                    note = entry.description,
                    sourceId = it.plan.sources[entry.id].orEmpty(),
                    deductible730 = com.nunziotech.koradest.core.domain.calc.Tax730Calculator.Tag730 in lowerNotes,
                    cashPayment = com.nunziotech.koradest.core.domain.calc.Tax730Calculator.TagCash in lowerNotes,
                    memberId = attr?.memberId.orEmpty().ifBlank { ownerId },
                    paidByMemberId = attr?.paidByMemberId.orEmpty().ifBlank { attr?.memberId.orEmpty().ifBlank { ownerId } },
                    splitRule = attr?.splitRule ?: SplitRule.EQUAL_50_50,
                    ownerShareBps = attr?.ownerShareBps ?: 5_000,
                ),
            )
        }
    }

    private fun editPlanned(id: String) {
        val item = mutableState.value.plan.items.firstOrNull { it.id == id } ?: return
        mutableState.update {
            it.copy(
                draft = EntryDraft(
                    id = item.id,
                    target = DraftTarget.PLANNED,
                    isNew = false,
                    type = item.type,
                    amount = EntryDraft.amountText(item.amountCents),
                    category = item.category,
                    date = item.nextDue ?: item.anchor,
                    note = item.description,
                    frequency = item.frequency,
                    sourceId = item.sourceId,
                ),
            )
        }
    }

    private fun persist() {
        val draft = mutableState.value.draft ?: return
        val category = draft.category ?: return
        if (!draft.isReady) return
        val description = draft.note.trim().ifEmpty { category.name }
        perform(BudgetNotice.SAVED) {
            when {
                draft.target == DraftTarget.PLANNED -> savePlanned(planned(draft, category, description, 0))
                draft.frequency == Frequency.ONCE -> record(draft, entry(draft, category, description, false))
                else -> savePlanned(planned(draft, category, description, 0))
            }
        }
    }

    private suspend fun record(draft: EntryDraft, entry: BudgetEntry): Outcome<Unit> {
        val saved = saveEntry(entry)
        if (saved is Outcome.Failure) return saved
        val src = setSource(entry.id, draft.sourceId)
        if (src is Outcome.Failure) return src
        val household = mutableState.value.plan.household
        val existingAttr = household.entryAttributions[entry.id]
        val actor = draft.memberId.ifBlank { household.localOwner?.id.orEmpty() }
        val payer = draft.paidByMemberId.ifBlank { actor }
        return householdCoordinator.setEntryAttribution.set(
            entry.id,
            EntryAttribution(
                memberId = actor,
                paidByMemberId = payer,
                splitRule = draft.splitRule,
                ownerShareBps = draft.ownerShareBps.coerceIn(0, 10_000),
                originDeviceId = existingAttr?.originDeviceId.orEmpty(),
            ),
        )
    }

    private fun entry(draft: EntryDraft, category: BudgetCategory, description: String, recurring: Boolean): BudgetEntry =
        buildBudgetEntry(mutableState.value, draft, category, description, recurring)

    private fun planned(draft: EntryDraft, category: BudgetCategory, description: String, settled: Int): PlannedItem =
        buildPlannedItem(mutableState.value, draft, category, description, settled)

    private fun delete() {
        val form = mutableState.value.form
        if (form != null) {
            perform(BudgetNotice.DELETED) { deleteItem(form.id) }
            return
        }
        val draft = mutableState.value.draft ?: return
        perform(BudgetNotice.DELETED) {
            if (draft.target == DraftTarget.PLANNED) {
                deletePlanned(draft.id)
            } else {
                val deleted = deleteEntry(draft.id)
                if (deleted is Outcome.Failure) {
                    deleted
                } else {
                    setSource(draft.id, "")
                    settleDue.reopen(draft.id)
                    householdCoordinator.setEntryAttribution.markDeleted(draft.id)
                }
            }
        }
    }

    private fun saveLimit(monthlyCents: Long) {
        val category = mutableState.value.limitEditor ?: return
        mutableState.update { it.copy(limitEditor = null) }
        perform(BudgetNotice.SAVED) { setLimit(category, monthlyCents) }
    }

    private fun perform(notice: BudgetNotice, action: suspend () -> Outcome<Unit>) {
        performOptional(notice, action)
    }

    private fun performOptional(notice: BudgetNotice?, action: suspend () -> Outcome<Unit>) {
        viewModelScope.launch {
            when (val outcome = action()) {
                is Outcome.Success -> mutableState.update {
                    it.copy(draft = null, form = null, deletePrompt = false, notice = notice ?: it.notice)
                }
                is Outcome.Failure -> mutableState.update {
                    if (outcome.error == AppError.Validation(DeleteWalletItemUseCase.AccountInUse)) {
                        it.copy(deletePrompt = false, notice = BudgetNotice.ACCOUNT_IN_USE)
                    } else {
                        it.copy(deletePrompt = false, failure = outcome.error)
                    }
                }
            }
        }
    }
}
