package com.nunziotech.koradest.module.scoring

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface ScoringStore {
    fun observe(): Flow<ScoringProfile?>
    suspend fun write(profile: ScoringProfile): Outcome<Unit>
    suspend fun erase(): Outcome<Unit>
}

interface ScoringApi {
    fun observe(): Flow<ScoringProfile>
    fun observeThirdBand(profile: AtaProfile): Flow<ThirdBandResult>
    fun rules(): RuleSource
    suspend fun setTarget(profile: AtaProfile): Outcome<Unit>
    suspend fun setGrade(grade: GradeFraction?): Outcome<Unit>
    suspend fun setCulture(items: Set<CultureItem>): Outcome<Unit>
    suspend fun upsertService(period: ServicePeriod): Outcome<Unit>
    suspend fun removeService(id: String): Outcome<Unit>
    suspend fun upsertTitle(title: Title): Outcome<Unit>
    suspend fun removeTitle(id: String): Outcome<Unit>
    suspend fun upsertApplication(application: CareerApplication): Outcome<Unit>
    suspend fun removeApplication(id: String): Outcome<Unit>
    suspend fun addServices(periods: List<ServicePeriod>): Outcome<Int>
    suspend fun whatIf(profile: AtaProfile, extra: ScoringProfile): WhatIf
    suspend fun setSeniority(settings: SenioritySettings): Outcome<Unit>
    suspend fun erase(): Outcome<Unit>
}

object ScoringValidator {
    const val MaxServices = 400
    val EarliestService: LocalDate = LocalDate.of(1970, 1, 1)
    const val MaxPlannedYears = 5L
    const val MaxTitles = 200
    const val MaxApplications = 100
    const val MaxHours = 48

    fun title(title: Title, today: LocalDate): AppError.Validation? = when {
        title.id.isBlank() -> AppError.Validation("id")
        title.name.isBlank() || title.name.length > 160 -> AppError.Validation("name")
        title.issuer.length > 160 || title.grade.length > 20 -> AppError.Validation("issuer")
        title.certificateCode.length > 80 || title.notes.length > 1000 -> AppError.Validation("notes")
        title.hours != null && title.hours !in 1..5000 -> AppError.Validation("hours")
        title.obtainedOn.isBefore(EarliestService) -> AppError.Validation("obtainedOn")
        title.obtainedOn.isAfter(today.plusYears(MaxPlannedYears)) -> AppError.Validation("obtainedOn")
        else -> null
    }

    fun application(application: CareerApplication, today: LocalDate): AppError.Validation? = when {
        application.id.isBlank() -> AppError.Validation("id")
        application.title.isBlank() || application.title.length > 160 -> AppError.Validation("title")
        application.periodLabel.length > 40 -> AppError.Validation("periodLabel")
        application.province.length > 80 -> AppError.Validation("province")
        application.protocol.length > 80 || application.notes.length > 1000 -> AppError.Validation("notes")
        application.submittedOn != null && application.submittedOn.isBefore(EarliestService) -> AppError.Validation("submittedOn")
        application.submittedOn != null && application.submittedOn.isAfter(today.plusYears(MaxPlannedYears)) -> AppError.Validation("submittedOn")
        else -> null
    }

    private val SchoolCode = Regex("^[A-Z]{2}[A-Z0-9]{8}$")

    fun grade(grade: GradeFraction?): AppError.Validation? = when {
        grade == null -> null
        grade.denominator !in 1..100_000 -> AppError.Validation("grade")
        grade.numerator < 0 || grade.numerator > grade.denominator -> AppError.Validation("grade")
        grade.numerator.toLong() * 10 < grade.denominator.toLong() * 6 -> AppError.Validation("grade")
        else -> null
    }

    fun service(period: ServicePeriod, today: LocalDate): AppError.Validation? = when {
        period.id.isBlank() -> AppError.Validation("id")
        period.end.isBefore(period.start) -> AppError.Validation("end")
        period.start.isBefore(EarliestService) -> AppError.Validation("start")
        period.end.isAfter(today.plusYears(MaxPlannedYears)) -> AppError.Validation("end")
        period.kind == ServiceKind.PROFILE_SPECIFIC && period.role == null -> AppError.Validation("role")
        period.schoolCode.isNotEmpty() && !SchoolCode.matches(period.schoolCode) -> AppError.Validation("schoolCode")
        period.schoolName.length > 160 -> AppError.Validation("schoolName")
        period.fullHours !in 1..MaxHours || period.weeklyHours !in 1..period.fullHours -> AppError.Validation("weeklyHours")
        period.protocol.length > 60 || period.notes.length > 1000 -> AppError.Validation("notes")
        else -> null
    }
}

class DefaultScoringApi(
    private val store: ScoringStore,
    private val clock: Clock = Clock.systemDefaultZone(),
) : ScoringApi {
    private val writeLock = Mutex()

    override fun observe(): Flow<ScoringProfile> = store.observe().map { it ?: ScoringProfile() }

    override fun observeThirdBand(profile: AtaProfile): Flow<ThirdBandResult> =
        observe().map { ThirdBandEngine.evaluate(profile, it) }

    override fun rules(): RuleSource = ThirdBandRules.source

    override suspend fun setTarget(profile: AtaProfile): Outcome<Unit> = mutate(null) { it.copy(target = profile) }

    override suspend fun setGrade(grade: GradeFraction?): Outcome<Unit> =
        mutate(ScoringValidator.grade(grade)) { it.copy(grade = grade) }

    override suspend fun setCulture(items: Set<CultureItem>): Outcome<Unit> =
        mutate(null) { it.copy(culture = items) }

    override suspend fun upsertService(period: ServicePeriod): Outcome<Unit> {
        val error = ScoringValidator.service(period, LocalDate.now(clock))
        return writeLock.withLock {
            val current = currentFromStore()
            val exists = current.services.any { it.id == period.id }
            when {
                error != null -> Outcome.Failure(error)
                !exists && current.services.size >= ScoringValidator.MaxServices -> Outcome.Failure(AppError.Validation("services"))
                else -> store.write(
                    current.copy(
                        services = if (exists) current.services.map { if (it.id == period.id) period else it } else current.services + period,
                    ),
                )
            }
        }
    }

    override suspend fun setSeniority(settings: SenioritySettings): Outcome<Unit> = mutate(
        AppError.Validation("seniority").takeIf {
            settings.recognisedMonths !in 0..Seniority.MaxRecognisedMonths ||
                settings.tenureStart?.isBefore(ScoringValidator.EarliestService) == true
        },
    ) { it.copy(seniority = settings) }

    override suspend fun removeService(id: String): Outcome<Unit> =
        mutate(null) { it.copy(services = it.services.filterNot { s -> s.id == id }) }

    override suspend fun upsertTitle(title: Title): Outcome<Unit> {
        val error = ScoringValidator.title(title, LocalDate.now(clock))
        if (error != null) return Outcome.Failure(error)
        return writeLock.withLock {
            val current = currentFromStore()
            val others = current.titles.filterNot { it.id == title.id }
            if (others.size >= ScoringValidator.MaxTitles) {
                Outcome.Failure(AppError.Validation("titles"))
            } else {
                store.write(current.copy(titles = others + title))
            }
        }
    }

    override suspend fun removeTitle(id: String): Outcome<Unit> = mutate(null) { current ->
        current.copy(
            titles = current.titles.filterNot { title -> title.id == id },
            applications = current.applications.map { app ->
                app.copy(
                    accessTitleId = app.accessTitleId?.takeUnless { it == id },
                    attachedTitleIds = app.attachedTitleIds - id,
                )
            },
        )
    }

    override suspend fun upsertApplication(application: CareerApplication): Outcome<Unit> {
        val error = ScoringValidator.application(application, LocalDate.now(clock))
        if (error != null) return Outcome.Failure(error)
        return writeLock.withLock {
            val current = currentFromStore()
            val exists = current.applications.any { it.id == application.id }
            if (!exists && current.applications.size >= ScoringValidator.MaxApplications) {
                return@withLock Outcome.Failure(AppError.Validation("applications"))
            }
            val updatedApps = if (exists) {
                current.applications.map { if (it.id == application.id) application else it }
            } else {
                current.applications + application
            }
            val provisional = current.copy(applications = updatedApps)
            val nextTarget = CareerApplications.effectiveTarget(provisional)
            store.write(provisional.copy(target = nextTarget))
        }
    }

    override suspend fun removeApplication(id: String): Outcome<Unit> = mutate(null) { current ->
        val next = current.copy(applications = current.applications.filterNot { it.id == id })
        next.copy(target = CareerApplications.effectiveTarget(next))
    }

    override suspend fun addServices(periods: List<ServicePeriod>): Outcome<Int> {
        val today = LocalDate.now(clock)
        return writeLock.withLock {
            val current = currentFromStore()
            val known = current.services.map { it.start to it.end }.toSet()
            val added = periods
                .filter { ScoringValidator.service(it, today) == null && (it.start to it.end) !in known }
                .distinctBy { it.start to it.end }
                .take((ScoringValidator.MaxServices - current.services.size).coerceAtLeast(0))
            when (val outcome = store.write(current.copy(services = current.services + added))) {
                is Outcome.Success -> Outcome.Success(added.size)
                is Outcome.Failure -> outcome
            }
        }
    }

    override suspend fun whatIf(profile: AtaProfile, extra: ScoringProfile): WhatIf =
        ThirdBandEngine.whatIf(profile, currentFromStore(), extra)

    override suspend fun erase(): Outcome<Unit> = writeLock.withLock { store.erase() }

    private suspend fun mutate(error: AppError.Validation?, transform: (ScoringProfile) -> ScoringProfile): Outcome<Unit> {
        if (error != null) return Outcome.Failure(error)
        return writeLock.withLock { store.write(transform(currentFromStore())) }
    }

    private suspend fun currentFromStore(): ScoringProfile = store.observe().firstOrNull() ?: ScoringProfile()
}
