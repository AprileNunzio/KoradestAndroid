package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.domain.repository.CurrentServiceSource
import com.nunziotech.koradest.core.model.CurrentService
import com.nunziotech.koradest.core.model.StaffCategory
import com.nunziotech.koradest.module.scoring.CareerEngine
import com.nunziotech.koradest.module.scoring.ScoringStore
import com.nunziotech.koradest.module.scoring.ServiceKind
import com.nunziotech.koradest.module.scoring.ServicePeriod
import com.nunziotech.koradest.module.scoring.ThirdBandEngine
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class ScoringCurrentService @Inject constructor(
    private val store: ScoringStore,
    private val clock: Clock,
) : CurrentServiceSource {

    override fun observe(): Flow<CurrentService?> = store.observe().map { profile ->
        current(profile?.services.orEmpty(), LocalDate.now(clock))
    }

    private fun current(services: List<ServicePeriod>, today: LocalDate): CurrentService? {
        val latest = services.filter { today in it.start..it.end }.maxByOrNull { it.start }
            ?: services.filter { !it.start.isAfter(today) }.maxByOrNull { it.end }
            ?: services.minByOrNull { it.start }
            ?: return null
        val year = ThirdBandEngine.schoolYearOf(today)
        val first = LocalDate.of(year, 9, 1)
        val worked = services.flatMap {
            CareerEngine.pieces(maxOf(it.start, first), minOf(it.end, today), emptyList())
        }
        val days = CareerEngine.merge(worked).sumOf { ChronoUnit.DAYS.between(it.start, it.endInclusive) + 1 }
        val category = if (latest.role == null && latest.kind == ServiceKind.OTHER_SCHOOL) {
            StaffCategory.TEACHER
        } else {
            StaffCategory.ATA
        }
        return CurrentService(
            schoolName = latest.schoolName,
            schoolCode = latest.schoolCode,
            start = latest.start,
            end = latest.end,
            contract = latest.contract,
            daysThisYear = days.toInt(),
            staffCategory = category,
        )
    }
}
