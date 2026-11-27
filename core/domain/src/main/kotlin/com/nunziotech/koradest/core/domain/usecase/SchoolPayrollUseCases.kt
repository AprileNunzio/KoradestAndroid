package com.nunziotech.koradest.core.domain.usecase

import com.nunziotech.koradest.core.domain.repository.ConsentRepository
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.ConsentType
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.SchoolPayrollRow
import com.nunziotech.koradest.core.model.SchoolPayrollSection
import javax.inject.Inject

class LoadSchoolPayrollUseCase @Inject constructor(
    private val repository: NoipaRepository,
    private val consents: ConsentRepository,
) {
    suspend operator fun invoke(section: SchoolPayrollSection, year: Int): Outcome<List<SchoolPayrollRow>> =
        if (consents.isGranted(ConsentType.PAYROLL_SYNC)) repository.schoolPayroll(section, year) else Outcome.Failure(AppError.ConsentMissing)
}
