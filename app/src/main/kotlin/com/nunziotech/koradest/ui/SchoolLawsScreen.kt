package com.nunziotech.koradest.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.module.schoollaws.SchoolLawScanner

@Composable
fun SchoolLawsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tree = remember {
        SchoolLawScanner.buildTernaryTree(SchoolLawScanner.loadBuiltInCatalog())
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
                    text = stringResource(R.string.school_laws_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            tree.forEach { node ->
                item(key = "macro-${node.macro.name}") {
                    GroupTitle(node.macro.label)
                }
                node.categories.forEach { (category, laws) ->
                    item(key = "cat-${category.name}") {
                        SurfaceCard {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(Spacing.S),
                                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                            ) {
                                Text(category.label, style = MaterialTheme.typography.titleMedium)
                                laws.forEach { entry ->
                                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                                        Text(
                                            text = entry.document.title,
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        Text(
                                            text = "${entry.document.source} · ${entry.document.article}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = entry.document.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        if (entry.document.practicalAdvice.isNotEmpty()) {
                                            Text(
                                                text = "Consigli pratici:\n" + entry.document.practicalAdvice.joinToString("\n") { "• $it" },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                            )
                                        }
                                        if (entry.document.procedureSteps.isNotEmpty()) {
                                            Text(
                                                text = "Procedura:\n" + entry.document.procedureSteps.joinToString("\n"),
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                        if (entry.document.sanctionsOrDeadlines.isNotBlank()) {
                                            Text(
                                                text = "Scadenze/sanzioni: ${entry.document.sanctionsOrDeadlines}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
