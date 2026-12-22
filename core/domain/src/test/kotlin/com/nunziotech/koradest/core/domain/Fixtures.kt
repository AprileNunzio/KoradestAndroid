package com.nunziotech.koradest.core.domain

import com.nunziotech.koradest.core.domain.repository.AbsenceRepository
import com.nunziotech.koradest.core.domain.repository.AuditRepository
import com.nunziotech.koradest.core.domain.repository.BudgetRepository
import com.nunziotech.koradest.core.domain.repository.ConsentRepository
import com.nunziotech.koradest.core.domain.repository.CurrentServiceSource
import com.nunziotech.koradest.core.domain.repository.FamilyPlanRepository
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.domain.repository.SchoolRepository
import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.AbsenceCategory
import com.nunziotech.koradest.core.model.AnnualSalary
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.AuditAction
import com.nunziotech.koradest.core.model.AuditLogEntry
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.ConsentRecord
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.CurrentService
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentReference
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.PayslipLine
import com.nunziotech.koradest.core.model.SalaryConfig
import com.nunziotech.koradest.core.model.SchoolProfile
import com.nunziotech.koradest.core.model.StaffCategory
import com.nunziotech.koradest.core.model.TaxCertificate
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

object Fixtures {
    fun school(
        contractType: ContractType = ContractType.PERMANENT,
        start: LocalDate = LocalDate.of(2026, 9, 14),
        end: LocalDate? = null,
    ) = SchoolProfile(
        schoolName = "IC Test",
        mechanographicCode = "RMIC8AB001",
        city = "Roma",
        province = "RM",
        staffCategory = StaffCategory.ATA,
        role = "Collaboratore",
        contractType = contractType,
        serviceStart = start,
        contractEnd = end,
        weeklyHours = 36,
        campus = "",
        serviceProtocol = "",
        notes = "",
    )

    fun absence(id: String, category: AbsenceCategory, start: LocalDate, end: LocalDate) = Absence(
        id = id,
        category = category,
        startDate = start,
        endDate = end,
        certificateProtocol = if (category == AbsenceCategory.SICK_LEAVE) "P-$id" else "",
        notes = "",
    )

    fun entry(id: String, cents: Long, category: BudgetCategory, date: LocalDate = LocalDate.of(2026, 5, 10)) = BudgetEntry(
        id = id,
        date = date,
        description = "d-$id",
        amountCents = cents,
        category = category,
        recurring = false,
        notes = "",
        sourcePayslipId = null,
    )

    fun payslip(id: String, month: YearMonth, net: Long, gross: Long) = Payslip(
        id = id,
        indexName = "i",
        referenceMonth = month,
        netCents = net,
        grossCents = gross,
        deductionsCents = gross - net,
        issueType = "Ordinaria",
        administration = "MIM",
        producedOn = null,
        payableOn = null,
        earnings = listOf(PayslipLine("1", "Stipendio", gross)),
        deductions = listOf(PayslipLine("R1", "IRPEF", (gross - net) / 2), PayslipLine("R2", "INPS", (gross - net) / 2)),
        pdfStored = false,
    )
}

class FakeSchoolRepository(initial: SchoolProfile? = null) : SchoolRepository {
    val state = MutableStateFlow(initial)
    override fun observe(): Flow<SchoolProfile?> = state
    override suspend fun save(profile: SchoolProfile): Outcome<Unit> {
        state.value = profile
        return Outcome.Success(Unit)
    }
}

class FakeAbsenceRepository : AbsenceRepository {
    val state = MutableStateFlow<List<Absence>>(emptyList())
    override fun observeAll(): Flow<List<Absence>> = state
    override suspend fun save(absence: Absence): Outcome<Unit> {
        state.value = state.value.filter { it.id != absence.id } + absence
        return Outcome.Success(Unit)
    }
    override suspend fun delete(id: String): Outcome<Unit> {
        state.value = state.value.filter { it.id != id }
        return Outcome.Success(Unit)
    }
}

class FakeBudgetRepository : BudgetRepository {
    val entries = MutableStateFlow<List<BudgetEntry>>(emptyList())
    val config = MutableStateFlow<SalaryConfig?>(null)
    override fun observeEntries(): Flow<List<BudgetEntry>> = entries
    override fun observeSalaryConfig(): Flow<SalaryConfig?> = config
    override suspend fun saveEntry(entry: BudgetEntry): Outcome<Unit> {
        entries.value = entries.value.filter { it.id != entry.id } + entry
        return Outcome.Success(Unit)
    }
    override suspend fun deleteEntry(id: String): Outcome<Unit> {
        entries.value = entries.value.filter { it.id != id }
        return Outcome.Success(Unit)
    }
    override suspend fun saveSalaryConfig(config: SalaryConfig): Outcome<Unit> {
        this.config.value = config
        return Outcome.Success(Unit)
    }
}

class FakeConsentRepository : ConsentRepository {
    private val state = MutableStateFlow<Map<ConsentType, Boolean>>(emptyMap())
    override fun observeAll(): Flow<List<ConsentRecord>> =
        state.map { map -> map.map { ConsentRecord(it.key, it.value, Instant.EPOCH, 1) } }
    override suspend fun isGranted(type: ConsentType): Boolean = state.value[type] == true
    override suspend fun set(type: ConsentType, granted: Boolean): Outcome<Unit> {
        state.value = state.value + (type to granted)
        return Outcome.Success(Unit)
    }
}

class FakeCurrentService(initial: CurrentService? = null) : CurrentServiceSource {
    val state = MutableStateFlow(initial)
    override fun observe(): Flow<CurrentService?> = state
}

class FakeFamilyPlanRepository : FamilyPlanRepository {
    val plan = MutableStateFlow(FamilyPlan())
    override fun observe(): Flow<FamilyPlan> = plan
    override suspend fun update(transform: (FamilyPlan) -> FamilyPlan): Outcome<Unit> {
        plan.value = transform(plan.value)
        return Outcome.Success(Unit)
    }
}

class FakeNoipaRepository(var syncResult: Outcome<Unit> = Outcome.Success(Unit)) : NoipaRepository {
    var syncCalls = 0
    var captureCalls = 0
    val snapshot = MutableStateFlow(NoipaSnapshot(null, emptyList(), emptyList(), emptyList()))
    val archive = MutableStateFlow(NoipaArchive())
    override fun observeSnapshot(): Flow<NoipaSnapshot> = snapshot
    override fun observeArchive(): Flow<NoipaArchive> = archive
    override suspend fun paymentDetail(reference: PaymentReference): Outcome<Unit> = Outcome.Success(Unit)
    override fun observeSession(): Flow<SessionState> = MutableStateFlow(SessionState.SignedOut)
    override suspend fun captureSession(): Outcome<Unit> {
        captureCalls++
        return Outcome.Success(Unit)
    }
    override suspend fun signOut(): Outcome<Unit> = Outcome.Success(Unit)
    override suspend fun sync(): Outcome<Unit> {
        syncCalls++
        return syncResult
    }
    override suspend fun payslipPdf(payslip: Payslip): Outcome<ByteArray> = Outcome.Success(ByteArray(0))
    override suspend fun certificatePdf(certificate: TaxCertificate): Outcome<ByteArray> = Outcome.Success(ByteArray(0))
}

class FakeAuditRepository : AuditRepository {
    val actions = mutableListOf<Pair<AuditAction, String>>()
    override fun observeRecent(limit: Int): Flow<List<AuditLogEntry>> = MutableStateFlow(emptyList())
    override suspend fun record(action: AuditAction, subject: String) {
        actions += action to subject
    }
}
