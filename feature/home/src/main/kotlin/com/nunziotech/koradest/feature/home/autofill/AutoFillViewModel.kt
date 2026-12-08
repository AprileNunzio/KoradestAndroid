package com.nunziotech.koradest.feature.home.autofill

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.repository.FamilyPlanRepository
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.domain.usecase.SaveWalletItemUseCase
import com.nunziotech.koradest.core.domain.usecase.WalletItem
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.module.profile.ProfileApi
import com.nunziotech.koradest.module.schools.SchoolCatalog
import com.nunziotech.koradest.module.schools.SchoolQuery
import com.nunziotech.koradest.module.scoring.ScoringApi
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AutoFillUiState(
    val loading: Boolean = true,
    val proposals: List<Proposal> = emptyList(),
    val skipped: Set<String> = emptySet(),
    val hasNoipa: Boolean = false,
    val busy: Boolean = false,
    val applied: Int? = null,
    val failure: AppError? = null,
) {
    val selected: List<Proposal> get() = proposals.filterNot { it.id in skipped }
}

@HiltViewModel
class AutoFillViewModel @Inject constructor(
    noipa: NoipaRepository,
    private val profile: ProfileApi,
    private val scoring: ScoringApi,
    plans: FamilyPlanRepository,
    private val saveItem: SaveWalletItemUseCase,
    private val catalog: SchoolCatalog,
    clock: Clock,
) : ViewModel() {

    private val mutableState = MutableStateFlow(AutoFillUiState())
    val state: StateFlow<AutoFillUiState> = mutableState.asStateFlow()
    private val provinces = HashMap<String, String>()

    init {
        val today = LocalDate.now(clock)
        val imported = combine(noipa.observeSnapshot(), noipa.observeArchive(), ::Pair)
        viewModelScope.launch {
            combine(imported, profile.observe(), scoring.observe(), plans.observe()) { data, person, career, plan ->
                val sources = AutoFillSources(data.first, data.second, person, career, plan)
                val found = AutoFill.proposals(sources, catalog::byCode, ::provinceCode, today)
                found to (data.first.profile != null || data.second.records.isNotEmpty())
            }.flowOn(Dispatchers.Default).collect { (found, hasNoipa) ->
                mutableState.update { it.copy(loading = false, proposals = found, hasNoipa = hasNoipa) }
            }
        }
    }

    private fun provinceCode(name: String): String = synchronized(provinces) {
        provinces.getOrPut(name) {
            if (name.isBlank()) {
                ""
            } else {
                catalog.search(SchoolQuery(province = name, limit = 1)).firstOrNull()?.provinceCode.orEmpty()
            }
        }
    }

    fun toggle(id: String) {
        mutableState.update { it.copy(skipped = if (id in it.skipped) it.skipped - id else it.skipped + id) }
    }

    fun feedbackShown() {
        mutableState.update { it.copy(applied = null, failure = null) }
    }

    fun apply() {
        val chosen = mutableState.value.selected
        if (chosen.isEmpty() || mutableState.value.busy) return
        mutableState.update { it.copy(busy = true) }
        viewModelScope.launch {
            var done = 0
            var failure: AppError? = null
            chosen.filterNot { it is Proposal.Service }.forEach { proposal ->
                when (val outcome = save(proposal)) {
                    is Outcome.Success -> done++
                    is Outcome.Failure -> failure = outcome.error
                }
            }
            val services = chosen.filterIsInstance<Proposal.Service>().map { it.period }
            if (services.isNotEmpty()) {
                when (val outcome = scoring.addServices(services)) {
                    is Outcome.Success -> done += outcome.value
                    is Outcome.Failure -> failure = outcome.error
                }
            }
            mutableState.update { it.copy(busy = false, applied = done, failure = failure) }
        }
    }

    private suspend fun save(proposal: Proposal): Outcome<Unit> = when (proposal) {
        is Proposal.Name -> profile.updateIdentity(proposal.identity)
        is Proposal.Residence -> profile.updateResidence(proposal.address)
        is Proposal.Domicile -> profile.updateDomicile(proposal.address)
        is Proposal.Reach -> profile.updateContacts(proposal.contacts)
        is Proposal.SalaryAccount -> saveItem(WalletItem.OfAccount(proposal.account))
        is Proposal.Service -> Outcome.Success(Unit)
    }
}
