package com.nunziotech.koradest.feature.scuola

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.usecase.ObserveSchoolProfileUseCase
import com.nunziotech.koradest.core.domain.usecase.SaveSchoolProfileUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class SchoolViewModel @Inject constructor(
    private val observeProfile: ObserveSchoolProfileUseCase,
    private val saveProfile: SaveSchoolProfileUseCase,
) : ViewModel() {

    private val mutableState = MutableStateFlow(SchoolUiState())
    val state: StateFlow<SchoolUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            val existing = observeProfile().first()
            mutableState.update { current ->
                current.copy(loading = false, form = existing?.toForm() ?: current.form)
            }
        }
    }

    fun onEvent(event: SchoolEvent) {
        when (event) {
            is SchoolEvent.FormChanged -> mutableState.update {
                it.copy(form = event.form, invalidFields = it.invalidFields - changedFields(it.form, event.form))
            }
            SchoolEvent.Save -> save()
            SchoolEvent.FeedbackShown -> mutableState.update { it.copy(saved = false, failure = null) }
        }
    }

    private fun save() {
        val current = mutableState.value
        if (current.saving) return
        val profile = current.form.toProfile()
        if (profile == null) {
            mutableState.update { it.copy(invalidFields = setOf(FieldServiceStart)) }
            return
        }
        mutableState.update { it.copy(saving = true, invalidFields = emptySet(), failure = null) }
        viewModelScope.launch {
            when (val outcome = saveProfile(profile)) {
                is Outcome.Success -> mutableState.update { it.copy(saving = false, saved = true) }
                is Outcome.Failure -> mutableState.update {
                    val validation = outcome.error as? AppError.Validation
                    it.copy(
                        saving = false,
                        invalidFields = validation?.let { error -> setOf(error.field) }.orEmpty(),
                        failure = outcome.error,
                    )
                }
            }
        }
    }

    private fun changedFields(old: SchoolForm, new: SchoolForm): Set<String> = buildSet {
        if (old.schoolName != new.schoolName) add("schoolName")
        if (old.mechanographicCode != new.mechanographicCode) add("mechanographicCode")
        if (old.weeklyHours != new.weeklyHours) add("weeklyHours")
        if (old.contractEnd != new.contractEnd || old.serviceStart != new.serviceStart) {
            add("contractEnd")
            add(FieldServiceStart)
        }
    }

    private companion object {
        const val FieldServiceStart = "serviceStart"
    }
}
