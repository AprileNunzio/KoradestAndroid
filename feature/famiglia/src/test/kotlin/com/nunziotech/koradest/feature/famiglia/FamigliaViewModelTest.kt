package com.nunziotech.koradest.feature.famiglia

import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.module.family.AccountType
import com.nunziotech.koradest.module.family.DefaultFamilyApi
import com.nunziotech.koradest.module.family.FamilyAccount
import com.nunziotech.koradest.module.family.FamilyCategory
import com.nunziotech.koradest.module.family.FamilyLedger
import com.nunziotech.koradest.module.family.FamilyStore
import com.nunziotech.koradest.module.family.FamilyTransaction
import com.nunziotech.koradest.module.family.SalaryReference
import com.nunziotech.koradest.module.family.SalarySource
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class MemoryStore : FamilyStore {
    val state = MutableStateFlow<FamilyLedger?>(null)
    override fun observe(): Flow<FamilyLedger?> = state
    override suspend fun write(ledger: FamilyLedger): Outcome<Unit> {
        state.value = ledger
        return Outcome.Success(Unit)
    }
    override suspend fun erase(): Outcome<Unit> {
        state.value = null
        return Outcome.Success(Unit)
    }
}

private class Salary(reference: SalaryReference?) : SalarySource {
    private val state = MutableStateFlow(reference)
    override fun observeLatest(): Flow<SalaryReference?> = state
}

@OptIn(ExperimentalCoroutinesApi::class)
class FamigliaViewModelTest {

    private val today = LocalDate.of(2027, 3, 10)
    private val clock = Clock.fixed(today.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
    private lateinit var viewModel: FamigliaViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val api = DefaultFamilyApi(MemoryStore(), Salary(SalaryReference(YearMonth.of(2027, 3), 180_000, "p1")), clock)
        viewModel = FamigliaViewModel(api, clock)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun parseCentsHandlesCommaAndRejectsInvalid() {
        assertEquals(1250L, parseCents("12,5"))
        assertEquals(1250L, parseCents("12.50"))
        assertEquals(100L, parseCents("1"))
        assertNull(parseCents("1,234"))
        assertNull(parseCents("abc"))
        assertNull(parseCents(""))
        assertNull(parseCents("-3"))
    }

    @Test
    fun transactionsFeedTheDashboard() {
        val account = FamilyAccount("a1", "Conto", AccountType.CHECKING, 100_000)
        viewModel.onEvent(FamigliaEvent.AddAccount(account))
        viewModel.onEvent(FamigliaEvent.AddTransaction(FamilyTransaction("t1", today, "a1", null, FamilyCategory.GROCERIES, 25_000, "Spesa")))
        val dashboard = viewModel.state.value.dashboard
        assertNotNull(dashboard)
        assertEquals(25_000L, dashboard!!.summary.expenseCents)
        assertEquals(75_000L, dashboard.netWorthCents)
    }

    @Test
    fun salaryImportReportsNoticeOnce() {
        viewModel.onEvent(FamigliaEvent.AddAccount(FamilyAccount("a1", "Conto", AccountType.CHECKING, 0)))
        viewModel.onEvent(FamigliaEvent.ImportSalary)
        assertEquals(Notice.SalaryImported, viewModel.state.value.notice)
        viewModel.onEvent(FamigliaEvent.FeedbackShown)
        viewModel.onEvent(FamigliaEvent.ImportSalary)
        assertEquals(Notice.NoNewSalary, viewModel.state.value.notice)
    }

    @Test
    fun monthNavigationChangesDashboardMonth() {
        viewModel.onEvent(FamigliaEvent.PreviousMonth)
        assertEquals(YearMonth.of(2027, 2), viewModel.state.value.dashboard!!.month)
        viewModel.onEvent(FamigliaEvent.NextMonth)
        viewModel.onEvent(FamigliaEvent.NextMonth)
        assertEquals(YearMonth.of(2027, 4), viewModel.state.value.month)
        assertTrue(viewModel.state.value.cashflow.isNotEmpty())
    }
}
