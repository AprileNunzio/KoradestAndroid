package com.nunziotech.koradest.core.domain.repository

import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface FamilyDueSource {
    fun observeUnpaidExpenseDates(): Flow<List<LocalDate>>
}
