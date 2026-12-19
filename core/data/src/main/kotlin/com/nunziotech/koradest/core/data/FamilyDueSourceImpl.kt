package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.domain.repository.FamilyDueSource
import com.nunziotech.koradest.module.family.FamilyApi
import com.nunziotech.koradest.module.family.MoneyFlow
import com.nunziotech.koradest.module.family.PaymentLogic
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class FamilyDueSourceImpl @Inject constructor(
    private val family: FamilyApi,
) : FamilyDueSource {

    override fun observeUnpaidExpenseDates(): Flow<List<LocalDate>> = family.observeLedger().map { ledger ->
        ledger.transactions
            .filter { it.category.flow == MoneyFlow.EXPENSE && PaymentLogic.remainingCents(it) > 0L }
            .map { it.date }
            .distinct()
            .sorted()
    }.distinctUntilChanged()
}
