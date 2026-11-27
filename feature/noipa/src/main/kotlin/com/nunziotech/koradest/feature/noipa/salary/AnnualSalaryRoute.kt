package com.nunziotech.koradest.feature.noipa.salary

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.feature.noipa.R

@Composable
internal fun AnnualSalaryRoute(snackbar: SnackbarHostState, viewModel: AnnualSalaryViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val applied = stringResource(R.string.noipa_salary_applied)
    val failure = state.failure.takeIf { state.salary != null }?.message()
    LaunchedEffect(state.appliedNotice, failure) {
        when {
            state.appliedNotice -> snackbar.showSnackbar(applied)
            failure != null -> snackbar.showSnackbar(failure)
        }
        if (state.appliedNotice || failure != null) viewModel.onEvent(AnnualSalaryEvent.FeedbackShown)
    }
    AnnualSalarySection(state = state, onEvent = viewModel::onEvent)
}
