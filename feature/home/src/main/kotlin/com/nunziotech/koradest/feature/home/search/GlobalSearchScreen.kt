package com.nunziotech.koradest.feature.home.search

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.SearchHit
import com.nunziotech.koradest.core.domain.calc.SearchSection
import com.nunziotech.koradest.feature.home.HomeShortcut
import com.nunziotech.koradest.feature.home.R

@Composable
fun GlobalSearchRoute(
    onOpen: (HomeShortcut) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GlobalSearchViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    GlobalSearchScreen(
        state = state,
        onQueryChanged = viewModel::onQueryChanged,
        onOpen = onOpen,
        onBack = onBack,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchScreen(
    state: GlobalSearchUiState,
    onQueryChanged: (String) -> Unit,
    onOpen: (HomeShortcut) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.search_title)) },
                navigationIcon = {
                    ExpressiveIconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.search_back))
                    }
                },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier.widthIn(max = Dimensions.ContentMaxWidth).fillMaxSize(),
                contentPadding = PaddingValues(Spacing.S),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                item(key = "input") {
                    OutlinedTextField(
                        value = state.query,
                        onValueChange = onQueryChanged,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = if (state.query.isNotEmpty()) {
                            {
                                ExpressiveIconButton(onClick = { onQueryChanged("") }) {
                                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.search_clear))
                                }
                            }
                        } else {
                            null
                        },
                        placeholder = { Text(stringResource(R.string.search_placeholder)) },
                    )
                }
                when {
                    state.query.trim().length < 2 -> {
                        item(key = "hint") { Explanation(stringResource(R.string.search_hint)) }
                    }
                    state.hits.isEmpty() -> {
                        item(key = "empty") { Explanation(stringResource(R.string.search_empty)) }
                    }
                    else -> {
                        val grouped = state.hits.groupBy { it.section }
                        grouped.forEach { (section, sectionHits) ->
                            item(key = "group-${section.name}") {
                                GroupTitle(stringResource(sectionLabel(section)))
                            }
                            items(sectionHits, key = { it.id }) { hit ->
                                SearchHitRow(hit = hit, amountsHidden = state.amountsHidden, onOpen = onOpen)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchHitRow(
    hit: SearchHit,
    amountsHidden: Boolean,
    onOpen: (HomeShortcut) -> Unit,
) {
    ListRow(
        icon = sectionIcon(hit.section),
        accent = sectionAccent(hit.section),
        title = hit.title,
        subtitle = hit.subtitle,
        onClick = { onOpen(sectionShortcut(hit.section)) },
        trailing = {
            hit.amountCents?.let { cents ->
                Text(
                    text = if (amountsHidden) HiddenAmount else MoneyFormatter.format(cents),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
    )
}

private fun sectionLabel(section: SearchSection): Int = when (section) {
    SearchSection.PAYSLIP -> R.string.search_section_payslips
    SearchSection.PAYMENT -> R.string.search_section_payments
    SearchSection.BUDGET -> R.string.search_section_budget
    SearchSection.ABSENCE -> R.string.search_section_absences
    SearchSection.SERVICE -> R.string.search_section_services
    SearchSection.TITLE -> R.string.search_section_titles
    SearchSection.VAULT -> R.string.search_section_vault
    SearchSection.SCHOOL -> R.string.search_section_schools
}

private fun sectionIcon(section: SearchSection): ImageVector = when (section) {
    SearchSection.PAYSLIP -> Icons.Filled.Description
    SearchSection.PAYMENT -> Icons.Filled.Payments
    SearchSection.BUDGET -> Icons.Filled.AccountBalanceWallet
    SearchSection.ABSENCE -> Icons.Filled.EventBusy
    SearchSection.SERVICE -> Icons.Filled.Work
    SearchSection.TITLE -> Icons.Filled.WorkspacePremium
    SearchSection.VAULT -> Icons.Filled.Folder
    SearchSection.SCHOOL -> Icons.Filled.School
}

private fun sectionAccent(section: SearchSection): Accent = when (section) {
    SearchSection.PAYSLIP, SearchSection.PAYMENT -> Accent.PRIMARY
    SearchSection.BUDGET -> Accent.SECONDARY
    SearchSection.ABSENCE -> Accent.TERTIARY
    SearchSection.SERVICE, SearchSection.TITLE, SearchSection.SCHOOL -> Accent.PRIMARY
    SearchSection.VAULT -> Accent.NEUTRAL
}

private fun sectionShortcut(section: SearchSection): HomeShortcut = when (section) {
    SearchSection.PAYSLIP, SearchSection.PAYMENT -> HomeShortcut.NOIPA
    SearchSection.BUDGET -> HomeShortcut.BUDGET
    SearchSection.ABSENCE, SearchSection.SERVICE, SearchSection.TITLE, SearchSection.SCHOOL -> HomeShortcut.CAREER
    SearchSection.VAULT -> HomeShortcut.PROFILE
}
