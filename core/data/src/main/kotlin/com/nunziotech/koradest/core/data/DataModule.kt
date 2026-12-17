package com.nunziotech.koradest.core.data

import com.nunziotech.koradest.core.domain.repository.AbsenceRepository
import com.nunziotech.koradest.core.domain.repository.AuditRepository
import com.nunziotech.koradest.core.domain.repository.BudgetRepository
import com.nunziotech.koradest.core.domain.repository.ConsentRepository
import com.nunziotech.koradest.core.domain.repository.CurrentServiceSource
import com.nunziotech.koradest.core.domain.repository.ErasureRepository
import com.nunziotech.koradest.core.domain.repository.ExportRepository
import com.nunziotech.koradest.core.domain.repository.FamilyPlanRepository
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.domain.repository.OnboardingRepository
import com.nunziotech.koradest.core.domain.repository.RestoreRepository
import com.nunziotech.koradest.core.domain.repository.RetentionRepository
import com.nunziotech.koradest.core.domain.repository.SchoolRepository
import com.nunziotech.koradest.core.domain.repository.SettingsRepository
import com.nunziotech.koradest.core.domain.repository.VaultRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class DataModule {
    @Binds abstract fun school(impl: RoomSchoolRepository): SchoolRepository
    @Binds abstract fun currentService(impl: ScoringCurrentService): CurrentServiceSource
    @Binds abstract fun absences(impl: RoomAbsenceRepository): AbsenceRepository
    @Binds abstract fun budget(impl: RoomBudgetRepository): BudgetRepository
    @Binds abstract fun noipa(impl: NoipaRepositoryImpl): NoipaRepository
    @Binds abstract fun familyPlan(impl: FamilyPlanRepositoryImpl): FamilyPlanRepository
    @Binds abstract fun consents(impl: RoomConsentRepository): ConsentRepository
    @Binds abstract fun audit(impl: RoomAuditRepository): AuditRepository
    @Binds abstract fun settings(impl: SecureSettingsRepository): SettingsRepository
    @Binds abstract fun onboarding(impl: PreferencesOnboardingRepository): OnboardingRepository
    @Binds abstract fun export(impl: ExportRepositoryImpl): ExportRepository
    @Binds abstract fun restore(impl: RestoreRepositoryImpl): RestoreRepository
    @Binds abstract fun erasure(impl: ErasureRepositoryImpl): ErasureRepository
    @Binds abstract fun retention(impl: RetentionRepositoryImpl): RetentionRepository
    @Binds abstract fun vault(impl: VaultRepositoryImpl): VaultRepository
    @Binds abstract fun householdSync(impl: com.nunziotech.koradest.core.data.sync.HouseholdSyncRepositoryImpl): com.nunziotech.koradest.core.domain.repository.HouseholdSyncRepository
}
