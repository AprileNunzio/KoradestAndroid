package com.nunziotech.koradest.feature.servizi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.module.schools.SchoolCatalog
import com.nunziotech.koradest.module.schools.SchoolQuery
import com.nunziotech.koradest.module.scoring.ScoringApi
import com.nunziotech.koradest.module.scoring.ScoringProfile
import com.nunziotech.koradest.module.scoring.ServiceKind
import com.nunziotech.koradest.module.scoring.ServicePeriod
import com.nunziotech.koradest.module.scoring.SchoolSector
import com.nunziotech.koradest.module.scoring.ThirdBandEngine
import com.nunziotech.koradest.module.scoring.ThirdBandRules
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class ServiziViewModel @Inject constructor(
    private val api: ScoringApi,
    private val catalog: SchoolCatalog,
    private val clock: Clock,
) : ViewModel() {

    private val mutableState = MutableStateFlow(
        ServiziUiState(catalog = catalog.info.takeIf { it.records > 0 }, rules = api.rules()),
    )
    val state: StateFlow<ServiziUiState> = mutableState.asStateFlow()
    private var gradeInitialised = false

    init {
        viewModelScope.launch {
            api.observe().collect { scoring -> refresh(scoring) }
        }
    }

    fun onEvent(event: ServiziEvent) {
        when (event) {
            is ServiziEvent.TargetChanged -> run { api.setTarget(event.profile) }
            is ServiziEvent.GradeTextChanged -> mutableState.update { it.copy(gradeText = event.value, gradeInvalid = false) }
            is ServiziEvent.GradeScaleChanged -> mutableState.update { it.copy(gradeScale = event.scale, gradeInvalid = false) }
            ServiziEvent.SaveGrade -> saveGrade()
            is ServiziEvent.CultureToggled -> toggleCulture(event)
            is ServiziEvent.SchoolQueryChanged -> search(event.value)
            is ServiziEvent.AddService -> run { api.upsertService(event.value) }
            is ServiziEvent.RemoveService -> run { api.removeService(event.id) }
            is ServiziEvent.WhatIfMonthsChanged -> {
                mutableState.update { it.copy(whatIfMonths = event.months) }
                viewModelScope.launch { refresh(mutableState.value.scoring) }
            }
            ServiziEvent.FeedbackShown -> mutableState.update { it.copy(failure = null) }
        }
    }

    private suspend fun refresh(scoring: ScoringProfile) {
        val months = mutableState.value.whatIfMonths
        val whatIf = if (months > 0) api.whatIf(scoring.target, hypotheticalService(scoring, months)) else null
        mutableState.update { current ->
            val grade = if (gradeInitialised) {
                current.gradeText
            } else {
                gradeInitialised = true
                GradeParser.format(scoring.grade, current.gradeScale)
            }
            current.copy(
                loading = false,
                scoring = scoring,
                result = ThirdBandEngine.evaluate(scoring.target, scoring),
                applicableCulture = ThirdBandRules.applicableCulture(scoring.target),
                gradeText = grade,
                whatIf = whatIf,
            )
        }
    }

    private fun hypotheticalService(scoring: ScoringProfile, months: Int): ScoringProfile {
        val start = LocalDate.now(clock).plusDays(1)
        return ScoringProfile(
            services = listOf(
                ServicePeriod(
                    id = "what-if",
                    kind = ServiceKind.PROFILE_SPECIFIC,
                    role = scoring.target,
                    sector = SchoolSector.STATE,
                    start = start,
                    end = start.plusDays(months.toLong() * ThirdBandRules.DaysPerMonth - 1),
                ),
            ),
        )
    }

    private fun saveGrade() {
        val current = mutableState.value
        if (current.gradeText.isBlank()) {
            run { api.setGrade(null) }
            return
        }
        val parsed = GradeParser.parse(current.gradeText, current.gradeScale)
        if (parsed == null) {
            mutableState.update { it.copy(gradeInvalid = true) }
            return
        }
        viewModelScope.launch {
            when (val outcome = api.setGrade(parsed)) {
                is Outcome.Success -> Unit
                is Outcome.Failure -> mutableState.update { it.copy(gradeInvalid = true, failure = outcome.error) }
            }
        }
    }

    private fun toggleCulture(event: ServiziEvent.CultureToggled) {
        val culture = mutableState.value.scoring.culture
        run { api.setCulture(if (event.item in culture) culture - event.item else culture + event.item) }
    }

    private fun search(text: String) {
        mutableState.update { it.copy(schoolQuery = text) }
        if (text.trim().length < MinQueryLength) {
            mutableState.update { it.copy(schoolResults = emptyList()) }
            return
        }
        viewModelScope.launch {
            val results = withContext(Dispatchers.Default) { catalog.search(SchoolQuery(text = text, limit = ResultLimit)) }
            mutableState.update { if (it.schoolQuery == text) it.copy(schoolResults = results) else it }
        }
    }

    private fun run(block: suspend () -> Outcome<Unit>) {
        viewModelScope.launch {
            when (val outcome = block()) {
                is Outcome.Success -> Unit
                is Outcome.Failure -> mutableState.update { it.copy(failure = outcome.error) }
            }
        }
    }

    private companion object {
        const val MinQueryLength = 3
        const val ResultLimit = 8
    }
}
