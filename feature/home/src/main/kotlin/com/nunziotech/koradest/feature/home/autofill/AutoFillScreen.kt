package com.nunziotech.koradest.feature.home.autofill

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GuideCard
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.home.Guides
import com.nunziotech.koradest.feature.home.R

@Composable
fun AutoFillRoute(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: AutoFillViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val failure = state.failure?.message()
    val applied = state.applied?.let { pluralStringResource(R.plurals.autofill_applied, it, it) }
    LaunchedEffect(failure, applied) {
        val text = failure ?: applied ?: return@LaunchedEffect
        snackbar.showSnackbar(text)
        viewModel.feedbackShown()
    }
    ScreenScaffold(
        title = stringResource(R.string.autofill_title),
        modifier = modifier,
        onBack = onBack,
        snackbarHostState = snackbar,
    ) { padding ->
        if (state.loading) {
            LoadingState(Modifier.padding(padding))
        } else {
            LazyColumn(
                modifier = Modifier.padding(padding).fillMaxSize(),
                contentPadding = PaddingValues(Spacing.S),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                item(key = "guide") { GuideCard(Guides.AUTOFILL) }
                if (state.proposals.isEmpty()) {
                    item(key = "empty") {
                        Explanation(
                            stringResource(
                                if (state.hasNoipa) R.string.autofill_complete else R.string.autofill_connect,
                            ),
                        )
                    }
                } else {
                    items(state.proposals.size, key = { state.proposals[it].id }) { index ->
                        val proposal = state.proposals[index]
                        ProposalRow(proposal, proposal.id !in state.skipped) { viewModel.toggle(proposal.id) }
                    }
                    item(key = "apply") {
                        ExpressiveButton(
                            onClick = viewModel::apply,
                            enabled = !state.busy && state.selected.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
                        ) {
                            Icon(
                                Icons.Filled.AutoFixHigh,
                                contentDescription = null,
                                modifier = Modifier.padding(end = Spacing.Xs),
                            )
                            Text(
                                pluralStringResource(
                                    R.plurals.autofill_apply, state.selected.size, state.selected.size,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun Proposal.icon(): ImageVector = when (this) {
    is Proposal.Name -> Icons.Filled.Person
    is Proposal.Residence, is Proposal.Domicile -> Icons.Filled.Home
    is Proposal.Reach -> Icons.Filled.ContactPhone
    is Proposal.Service -> Icons.Filled.Work
    is Proposal.SalaryAccount -> Icons.Filled.AccountBalance
}

@Composable
private fun ProposalRow(proposal: Proposal, selected: Boolean, onToggle: () -> Unit) {
    val title: String
    val detail: String
    when (proposal) {
        is Proposal.Name -> {
            title = stringResource(R.string.autofill_name)
            detail = stringResource(
                R.string.autofill_name_detail, proposal.identity.firstName, proposal.identity.lastName,
            )
        }
        is Proposal.Residence -> {
            title = stringResource(R.string.autofill_residence)
            detail = with(proposal.address) { "$street, $postalCode $city $province" }
        }
        is Proposal.Domicile -> {
            title = stringResource(R.string.autofill_domicile)
            detail = with(proposal.address) { "$street, $postalCode $city $province" }
        }
        is Proposal.Reach -> {
            title = stringResource(R.string.autofill_contacts)
            detail = with(proposal.contacts) {
                listOf(email, mobile, landline).filter { it.isNotBlank() }.joinToString(" · ")
            }
        }
        is Proposal.Service -> {
            title = stringResource(R.string.autofill_service, proposal.period.schoolName)
            detail = "${shortDate(proposal.period.start)} → ${shortDate(proposal.period.end)} · " +
                stringResource(R.string.autofill_hours, proposal.period.weeklyHours)
        }
        is Proposal.SalaryAccount -> {
            title = stringResource(R.string.autofill_account)
            detail = stringResource(R.string.autofill_account_detail, proposal.account.name, proposal.account.lastFour)
        }
    }
    ListRow(
        icon = proposal.icon(),
        accent = if (selected) Accent.PRIMARY else Accent.NEUTRAL,
        title = title,
        subtitle = detail,
        onClick = onToggle,
        trailing = { Checkbox(checked = selected, onCheckedChange = { onToggle() }) },
    )
}
