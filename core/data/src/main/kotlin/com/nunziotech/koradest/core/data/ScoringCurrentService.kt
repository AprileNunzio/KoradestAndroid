package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.domain.repository.CurrentServiceSource
import com.nunziotech.koradest.core.model.CurrentService
import com.nunziotech.koradest.module.scoring.ScoringStore
import com.nunziotech.koradest.module.scoring.legalstatus.LegalStatusResolver
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class ScoringCurrentService @Inject constructor(
    private val store: ScoringStore,
    private val clock: Clock,
) : CurrentServiceSource {

    override fun observe(): Flow<CurrentService?> = store.observe().map { profile ->
        LegalStatusResolver.resolve(profile?.services.orEmpty(), LocalDate.now(clock))?.toCurrentService()
    }.distinctUntilChanged()

    override fun observeServiceIntervals(): Flow<List<ClosedRange<LocalDate>>> = store.observe().map { profile ->
        profile?.services.orEmpty().filter { it.isClassified }.map { it.start..it.end }
    }.distinctUntilChanged()
}
