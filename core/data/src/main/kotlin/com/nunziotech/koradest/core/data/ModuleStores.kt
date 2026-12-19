package com.nunziotech.koradest.core.data

import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineDispatcher
import com.nunziotech.koradest.module.schools.DeferredSchoolCatalog
import com.nunziotech.koradest.core.domain.Computation
import com.nunziotech.koradest.core.domain.repository.FamilyDueSource
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.security.SecurePreferences
import com.nunziotech.koradest.module.family.DefaultFamilyApi
import com.nunziotech.koradest.module.family.FamilyApi
import com.nunziotech.koradest.module.family.FamilyLedger
import com.nunziotech.koradest.module.family.FamilyStore
import com.nunziotech.koradest.module.family.SalaryReference
import com.nunziotech.koradest.module.family.SalarySource
import com.nunziotech.koradest.module.profile.DefaultProfileApi
import com.nunziotech.koradest.module.profile.PersonalProfile
import com.nunziotech.koradest.module.profile.ProfileApi
import com.nunziotech.koradest.module.profile.ProfileStore
import com.nunziotech.koradest.module.schools.CatalogLoader
import com.nunziotech.koradest.module.schools.SchoolCatalog
import com.nunziotech.koradest.module.schools.bundledOrEmpty
import com.nunziotech.koradest.module.scoring.DefaultScoringApi
import com.nunziotech.koradest.module.scoring.ScoringApi
import com.nunziotech.koradest.module.scoring.ScoringProfile
import com.nunziotech.koradest.module.scoring.ScoringStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

private val StoreJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

@Singleton
internal class SecureProfileStore @Inject constructor(
    private val preferences: SecurePreferences,
) : ProfileStore {

    override fun observe(): Flow<PersonalProfile?> = preferences.observeString(Key).map { raw ->
        raw?.let { decode<PersonalProfile>(it) }
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    override suspend fun write(profile: PersonalProfile): Outcome<Unit> = guardedStorage {
        preferences.putString(Key, StoreJson.encodeToString(PersonalProfile.serializer(), profile))
    }

    override suspend fun erase(): Outcome<Unit> = guardedStorage { preferences.remove(Key) }

    private companion object {
        const val Key = "module.profile.v1"
    }
}

@Singleton
internal class SecureFamilyStore @Inject constructor(
    private val preferences: SecurePreferences,
) : FamilyStore {

    override fun observe(): Flow<FamilyLedger?> = preferences.observeString(Key).map { raw ->
        raw?.let { decode<FamilyLedger>(it) }
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    override suspend fun write(ledger: FamilyLedger): Outcome<Unit> = guardedStorage {
        preferences.putString(Key, StoreJson.encodeToString(FamilyLedger.serializer(), ledger))
    }

    override suspend fun erase(): Outcome<Unit> = guardedStorage { preferences.remove(Key) }

    private companion object {
        const val Key = "module.family.v1"
    }
}

@Singleton
internal class SecureScoringStore @Inject constructor(
    private val preferences: SecurePreferences,
) : ScoringStore {

    override fun observe(): Flow<ScoringProfile?> = preferences.observeString(Key).map { raw ->
        raw?.let { decode<ScoringProfile>(it) }
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    override suspend fun write(profile: ScoringProfile): Outcome<Unit> = guardedStorage {
        preferences.putString(Key, StoreJson.encodeToString(ScoringProfile.serializer(), profile))
    }

    override suspend fun erase(): Outcome<Unit> = guardedStorage { preferences.remove(Key) }

    private companion object {
        const val Key = "module.scoring.v1"
    }
}

@Singleton
internal class NoipaSalarySource @Inject constructor(
    private val noipa: NoipaRepository,
) : SalarySource {

    override fun observeLatest(): Flow<SalaryReference?> = noipa.observeSnapshot().map { snapshot ->
        snapshot.payslips
            .filter { it.netCents > 0L }
            .maxWithOrNull(compareBy({ it.referenceMonth }, { it.producedOn }))
            ?.let { SalaryReference(it.referenceMonth, it.netCents, it.id, it.payableOn) }
    }
}

private inline fun <reified T> decode(raw: String): T? =
    try {
        StoreJson.decodeFromString<T>(raw)
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

@Module
@InstallIn(SingletonComponent::class)
internal object ModuleApisModule {

    @Provides
    @Singleton
    fun profileStore(impl: SecureProfileStore): ProfileStore = impl

    @Provides
    @Singleton
    fun familyStore(impl: SecureFamilyStore): FamilyStore = impl

    @Provides
    @Singleton
    fun salarySource(impl: NoipaSalarySource): SalarySource = impl

    @Provides
    @Singleton
    fun familyDueSource(impl: FamilyDueSourceImpl): FamilyDueSource = impl

    @Provides
    @Singleton
    fun profileApi(store: ProfileStore, clock: Clock): ProfileApi = DefaultProfileApi(store, clock)

    @Provides
    @Singleton
    fun familyApi(store: FamilyStore, salary: SalarySource, clock: Clock): FamilyApi =
        DefaultFamilyApi(store, salary, clock)

    @Provides
    @Singleton
    fun scoringStore(impl: SecureScoringStore): ScoringStore = impl

    @Provides
    @Singleton
    fun scoringApi(store: ScoringStore, clock: Clock): ScoringApi = DefaultScoringApi(store, clock)

    @Provides
    @Singleton
    fun schoolCatalog(): SchoolCatalog = DeferredSchoolCatalog { CatalogLoader.bundledOrEmpty() }

    @Provides
    @Computation
    fun computationDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @Provides
    @com.nunziotech.koradest.core.domain.IoDispatcher
    fun ioDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @Singleton
    @com.nunziotech.koradest.core.domain.ApplicationScope
    fun applicationScope(): kotlinx.coroutines.CoroutineScope =
        kotlinx.coroutines.CoroutineScope(
            kotlinx.coroutines.SupervisorJob() +
                Dispatchers.Default +
                CoroutineExceptionHandler { _, _ -> },
        )
}
