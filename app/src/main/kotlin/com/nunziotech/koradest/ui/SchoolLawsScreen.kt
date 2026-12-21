package com.nunziotech.koradest.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.module.schoollaws.ClassifiedLaw
import com.nunziotech.koradest.module.schoollaws.SchoolLawScanner
import com.nunziotech.koradest.module.schoollaws.SchoolLawSearchEngine

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchoolLawsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val allClassified = remember {
        SchoolLawScanner.loadBuiltInCatalog().map(SchoolLawScanner::classify)
    }
    val searchEngine = remember(allClassified) { SchoolLawSearchEngine(allClassified) }

    var query by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf<String?>(null) }
    var selectedContract by remember { mutableStateOf<String?>(null) }

    val filteredTree = remember(allClassified, query, selectedRole, selectedContract) {
        if (query.isNotBlank() || selectedRole != null || selectedContract != null) {
            val base = if (query.isNotBlank()) {
                searchEngine.search(
                    query = query,
                    role = selectedRole,
                    contractType = selectedContract,
                    topK = 20,
                ).matches.map { it.law }
            } else {
                allClassified.filter { law ->
                    val d = law.document
                    (selectedRole == null || d.appliesTo.any { it.equals(selectedRole, ignoreCase = true) }) &&
                        (selectedContract == null || d.contractTypes.any { it.equals(selectedContract, ignoreCase = true) })
                }
            }
            SchoolLawScanner.buildTernaryTree(base.map { it.document })
        } else {
            SchoolLawScanner.buildTernaryTree(allClassified.map { it.document })
        }
    }

    val totalShown = remember(filteredTree) {
        filteredTree.sumOf { node -> node.categories.values.sumOf { it.size } }
    }

    ScreenScaffold(
        title = stringResource(R.string.school_laws_title),
        onBack = onBack,
        modifier = modifier,
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = Spacing.M, vertical = Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            item(key = "laws-intro") {
                Text(
                    text = pluralStringResource(R.plurals.school_laws_count, totalShown, totalShown),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item(key = "laws-search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.school_laws_search_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item(key = "laws-filters") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                    ) {
                        listOf(
                            null to R.string.school_laws_filter_all,
                            "DOCENTE" to R.string.school_laws_role_teacher,
                            "ATA" to R.string.school_laws_role_ata,
                        ).forEach { (roleKey, labelRes) ->
                            FilterChip(
                                selected = selectedRole == roleKey,
                                onClick = { selectedRole = roleKey },
                                label = { Text(stringResource(labelRes)) },
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                    ) {
                        listOf(
                            null to R.string.school_laws_filter_all,
                            "TI" to R.string.school_laws_contract_ti,
                            "TD_30_06" to R.string.school_laws_contract_30_06,
                            "TD_31_08" to R.string.school_laws_contract_31_08,
                            "SUPPLENZA_BREVE" to R.string.school_laws_contract_short,
                        ).forEach { (contractKey, labelRes) ->
                            FilterChip(
                                selected = selectedContract == contractKey,
                                onClick = { selectedContract = contractKey },
                                label = { Text(stringResource(labelRes)) },
                            )
                        }
                    }
                }
            }
            if (filteredTree.isEmpty()) {
                item(key = "laws-empty") {
                    SurfaceCard {
                        Text(
                            text = stringResource(R.string.school_laws_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(Spacing.S),
                        )
                    }
                }
            }
            filteredTree.forEach { node ->
                item(key = "macro-${node.macro.name}") {
                    GroupTitle(node.macro.label)
                }
                node.categories.forEach { (category, laws) ->
                    item(key = "cat-header-${category.name}") {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = Spacing.Xxs),
                        )
                    }
                    items(laws, key = { "law-${it.document.id}" }) { entry ->
                        LawDetailCard(entry, selectedContract)
                    }
                }
            }
        }
    }
}

@Composable
private fun LawDetailCard(
    entry: ClassifiedLaw,
    selectedContract: String?,
) {
    val doc = entry.document
    var expanded by remember(doc.id) { mutableStateOf(false) }
    SurfaceCard(onClick = { expanded = !expanded }) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        ) {
            Text(
                text = doc.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = listOf(doc.source, doc.article).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = doc.summary,
                style = MaterialTheme.typography.bodySmall,
            )
            if (selectedContract != null) {
                doc.rulesByContract[selectedContract]?.let { specific ->
                    Text(
                        text = specific,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            if (expanded) {
                if (doc.formula.isNotBlank()) {
                    Text(
                        text = "Calcolo: ${doc.formula}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                    )
                }
                if (doc.practicalAdvice.isNotEmpty()) {
                    Text(
                        text = "Consigli pratici:\n" + doc.practicalAdvice.joinToString("\n") { "• $it" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                if (doc.procedureSteps.isNotEmpty()) {
                    Text(
                        text = "Procedura:\n" + doc.procedureSteps.joinToString("\n"),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                if (doc.sanctionsOrDeadlines.isNotBlank()) {
                    Text(
                        text = "Scadenze/sanzioni: ${doc.sanctionsOrDeadlines}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (doc.qa.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                        Text(
                            text = "Domande frequenti:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        doc.qa.forEach { qa ->
                            Text(
                                text = "D: ${qa.question}\nR: ${qa.answer}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.school_laws_tap_expand),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
