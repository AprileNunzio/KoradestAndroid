package com.nunziotech.koradest.feature.privacy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.usecase.ResetFamilyBudgetUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BudgetResetUiState(
    val step: Int = 0,
    val confirmation: String = "",
    val resetting: Boolean = false,
    val resetDoneCount: Int? = null,
    val failure: AppError? = null,
) {
    val confirmed: Boolean
        get() = confirmation.trim().equals(BudgetResetViewModel.ConfirmationWord, ignoreCase = false)
}

sealed interface BudgetResetEvent {
    data object OpenStep1 : BudgetResetEvent
    data object ProceedStep2 : BudgetResetEvent
    data object Dismiss : BudgetResetEvent
    data class ConfirmationChanged(val value: String) : BudgetResetEvent
    data object Confirm : BudgetResetEvent
}

@HiltViewModel
class BudgetResetViewModel @Inject constructor(
    private val resetFamilyBudget: ResetFamilyBudgetUseCase,
) : ViewModel() {

    private val mutableState = MutableStateFlow(BudgetResetUiState())
    val state: StateFlow<BudgetResetUiState> = mutableState.asStateFlow()

    fun onEvent(event: BudgetResetEvent) {
        when (event) {
            BudgetResetEvent.OpenStep1 -> mutableState.update {
                it.copy(step = 1, confirmation = "", resetDoneCount = null, failure = null)
            }
            BudgetResetEvent.ProceedStep2 -> mutableState.update {
                it.copy(step = 2, confirmation = "")
            }
            BudgetResetEvent.Dismiss -> mutableState.update {
                if (it.resetting) it else it.copy(step = 0, confirmation = "")
            }
            is BudgetResetEvent.ConfirmationChanged -> mutableState.update {
                it.copy(confirmation = event.value)
            }
            BudgetResetEvent.Confirm -> executeReset()
        }
    }

    private fun executeReset() {
        val current = mutableState.value
        if (!current.confirmed || current.resetting) return
        mutableState.update { it.copy(resetting = true) }
        viewModelScope.launch {
            when (val outcome = resetFamilyBudget()) {
                is Outcome.Success -> mutableState.update {
                    it.copy(resetting = false, step = 0, confirmation = "", resetDoneCount = outcome.value)
                }
                is Outcome.Failure -> mutableState.update {
                    it.copy(resetting = false, step = 0, confirmation = "", failure = outcome.error)
                }
            }
        }
    }

    companion object {
        const val ConfirmationWord = "AZZERA"
    }
}

@Composable
internal fun BudgetResetSection(
    viewModel: BudgetResetViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Text(
            text = stringResource(R.string.budget_reset_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.Xxs),
        )
        ExpressiveButton(
            onClick = { viewModel.onEvent(BudgetResetEvent.OpenStep1) },
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
        ) {
            Text(stringResource(R.string.budget_reset_action))
        }
        state.resetDoneCount?.let {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.budget_reset_done),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(Spacing.S),
                )
            }
        }
        state.failure?.let {
            Text(
                text = it.message(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = Spacing.Xxs),
            )
        }
    }

    if (state.step == 1) {
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(BudgetResetEvent.Dismiss) },
            title = { Text(stringResource(R.string.budget_reset_step1_title)) },
            text = { Text(stringResource(R.string.budget_reset_step1_message)) },
            confirmButton = {
                ExpressiveTextButton(onClick = { viewModel.onEvent(BudgetResetEvent.ProceedStep2) }) {
                    Text(stringResource(R.string.budget_reset_step1_continue))
                }
            },
            dismissButton = {
                ExpressiveTextButton(onClick = { viewModel.onEvent(BudgetResetEvent.Dismiss) }) {
                    Text(stringResource(R.string.erasure_cancel))
                }
            },
        )
    } else if (state.step == 2) {
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(BudgetResetEvent.Dismiss) },
            title = { Text(stringResource(R.string.budget_reset_step2_title)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    Text(stringResource(R.string.budget_reset_step2_message, BudgetResetViewModel.ConfirmationWord))
                    KoradestTextField(
                        value = state.confirmation,
                        onValueChange = { viewModel.onEvent(BudgetResetEvent.ConfirmationChanged(it)) },
                        label = stringResource(R.string.budget_reset_confirmation_label),
                    )
                }
            },
            confirmButton = {
                ExpressiveTextButton(
                    onClick = { viewModel.onEvent(BudgetResetEvent.Confirm) },
                    enabled = state.confirmed && !state.resetting,
                ) {
                    Text(
                        text = stringResource(R.string.budget_reset_confirm),
                        color = if (state.confirmed && !state.resetting) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            },
            dismissButton = {
                ExpressiveTextButton(
                    onClick = { viewModel.onEvent(BudgetResetEvent.Dismiss) },
                    enabled = !state.resetting,
                ) {
                    Text(stringResource(R.string.erasure_cancel))
                }
            },
        )
    }
}
