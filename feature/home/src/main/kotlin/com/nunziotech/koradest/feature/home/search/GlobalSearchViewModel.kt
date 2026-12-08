package com.nunziotech.koradest.feature.home.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.Computation
import com.nunziotech.koradest.core.domain.calc.GlobalSearch
import com.nunziotech.koradest.core.domain.calc.SearchHit
import com.nunziotech.koradest.core.domain.calc.SearchSection
import com.nunziotech.koradest.core.domain.repository.AbsenceRepository
import com.nunziotech.koradest.core.domain.repository.BudgetRepository
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.domain.repository.VaultRepository
import com.nunziotech.koradest.core.domain.usecase.ObserveSettingsUseCase
import com.nunziotech.koradest.core.model.Absence
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.core.model.VaultDocument
import com.nunziotech.koradest.module.schools.SchoolCatalog
import com.nunziotech.koradest.module.schools.SchoolQuery
import com.nunziotech.koradest.module.scoring.ScoringApi
import com.nunziotech.koradest.module.scoring.ScoringProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class GlobalSearchUiState(
    val query: String = "",
    val hits: List<SearchHit> = emptyList(),
    val amountsHidden: Boolean = false,
)

private data class CoreSearchBundle(
    val snapshot: NoipaSnapshot,
    val archive: NoipaArchive,
    val entries: List<BudgetEntry>,
    val absences: List<Absence>,
    val vault: List<VaultDocument>,
)

@HiltViewModel
class GlobalSearchViewModel @Inject constructor(
    noipa: NoipaRepository,
    budget: BudgetRepository,
    absences: AbsenceRepository,
    vault: VaultRepository,
    scoring: ScoringApi,
    private val schools: SchoolCatalog,
    observeSettings: ObserveSettingsUseCase,
    @Computation computation: CoroutineDispatcher,
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")

    private val coreBundle = combine(
        noipa.observeSnapshot(),
        noipa.observeArchive(),
        budget.observeEntries(),
        absences.observeAll(),
        vault.observeAll(),
    ) { snapshot, archive, entries, absenceList, docs ->
        CoreSearchBundle(snapshot, archive, entries, absenceList, docs)
    }

    val state: StateFlow<GlobalSearchUiState> = combine(
        queryFlow,
        coreBundle,
        scoring.observe(),
        observeSettings().map { it.hideAmounts },
    ) { query, bundle, profile, hidden ->
        GlobalSearchUiState(
            query = query,
            hits = searchAll(query, bundle, profile),
            amountsHidden = hidden,
        )
    }
        .flowOn(computation)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(StopTimeoutMillis), GlobalSearchUiState())

    fun onQueryChanged(value: String) {
        queryFlow.value = value.take(MaxQueryLength)
    }

    private fun searchAll(
        query: String,
        bundle: CoreSearchBundle,
        profile: ScoringProfile,
    ): List<SearchHit> {
        val tokens = GlobalSearch.tokenize(query)
        if (tokens.isEmpty()) return emptyList()
        val results = mutableListOf<SearchHit>()
        results += GlobalSearch.searchCore(
            query = query,
            noipa = bundle.snapshot,
            archive = bundle.archive,
            budgetEntries = bundle.entries,
            absences = bundle.absences,
            vaultDocuments = bundle.vault,
        )
        profile.services
            .filter { s ->
                GlobalSearch.matches(
                    tokens,
                    s.schoolName,
                    s.schoolCode,
                    s.role?.name.orEmpty(),
                    s.protocol,
                    s.notes,
                    s.start.toString(),
                    s.end.toString(),
                )
            }
            .take(MaxPerSection)
            .forEach { s ->
                results += SearchHit(
                    id = "service:${s.id}",
                    section = SearchSection.SERVICE,
                    title = s.schoolName.ifBlank { s.schoolCode.ifBlank { s.kind.name } },
                    subtitle = "${s.start} → ${s.end}",
                )
            }
        profile.titles
            .filter { t -> GlobalSearch.matches(tokens, t.name, t.issuer, t.grade, t.kind.name) }
            .take(MaxPerSection)
            .forEach { t ->
                results += SearchHit(
                    id = "title:${t.id}",
                    section = SearchSection.TITLE,
                    title = t.name,
                    subtitle = listOfNotNull(t.obtainedOn.toString(), t.issuer.takeIf { it.isNotBlank() }).joinToString(" · "),
                )
            }
        schools.search(SchoolQuery(text = query, limit = MaxPerSection)).forEach { school ->
            results += SearchHit(
                id = "school:${school.code}",
                section = SearchSection.SCHOOL,
                title = school.name,
                subtitle = listOfNotNull(
                    school.code,
                    school.municipality.takeIf { it.isNotBlank() },
                    school.province.takeIf { it.isNotBlank() },
                ).joinToString(" · "),
            )
        }
        return results
    }

    private companion object {
        const val StopTimeoutMillis = 5_000L
        const val MaxQueryLength = 80
        const val MaxPerSection = 8
    }
}
