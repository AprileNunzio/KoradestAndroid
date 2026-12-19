package com.nunziotech.koradest.feature.servizi.career.home

import androidx.annotation.StringRes
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.servizi.R

private enum class GlossaryCategory(@StringRes val labelRes: Int) {
    PAY(R.string.glossary_cat_pay),
    RANKINGS(R.string.glossary_cat_rankings),
    CONTRACTS(R.string.glossary_cat_contracts),
}

private data class GlossaryTerm(
    val badge: String,
    val category: GlossaryCategory,
    @StringRes val termRes: Int,
    @StringRes val meaningRes: Int,
)

private val GlossaryTerms = listOf(
    GlossaryTerm("RPD", GlossaryCategory.PAY, R.string.glossary_rpd_term, R.string.glossary_rpd_desc),
    GlossaryTerm("CIA", GlossaryCategory.PAY, R.string.glossary_cia_term, R.string.glossary_cia_desc),
    GlossaryTerm("CIAD", GlossaryCategory.RANKINGS, R.string.glossary_ciad_term, R.string.glossary_ciad_desc),
    GlossaryTerm("24 MESI", GlossaryCategory.RANKINGS, R.string.glossary_24m_term, R.string.glossary_24m_desc),
    GlossaryTerm("NOTA L", GlossaryCategory.RANKINGS, R.string.glossary_notal_term, R.string.glossary_notal_desc),
    GlossaryTerm("GPS / GAE", GlossaryCategory.RANKINGS, R.string.glossary_gps_term, R.string.glossary_gps_desc),
    GlossaryTerm("COMPORTO", GlossaryCategory.CONTRACTS, R.string.glossary_comporto_term, R.string.glossary_comporto_desc),
    GlossaryTerm("ART. 70", GlossaryCategory.CONTRACTS, R.string.glossary_art70_term, R.string.glossary_art70_desc),
    GlossaryTerm("30 GIU / 31 AGO", GlossaryCategory.CONTRACTS, R.string.glossary_june_aug_term, R.string.glossary_june_aug_desc),
)

@Composable
internal fun SchoolGlossaryDialog(onDismiss: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<GlossaryCategory?>(null) }

    val resolved = GlossaryTerms.map { entry ->
        Triple(entry, stringResource(entry.termRes), stringResource(entry.meaningRes))
    }
    val needle = query.trim().lowercase()
    val filtered = resolved.filter { (entry, term, desc) ->
        val matchesCategory = selectedCategory == null || entry.category == selectedCategory
        val matchesQuery = needle.isEmpty() ||
            entry.badge.lowercase().contains(needle) ||
            term.lowercase().contains(needle) ||
            desc.lowercase().contains(needle)
        matchesCategory && matchesQuery
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            ScreenScaffold(
                title = stringResource(R.string.career_glossary_title),
                onBack = onDismiss,
            ) { padding ->
                LazyColumn(
                    modifier = Modifier.padding(padding).fillMaxSize(),
                    contentPadding = PaddingValues(Spacing.M),
                    verticalArrangement = Arrangement.spacedBy(Spacing.S),
                ) {
                    item(key = "header") {
                        GradientCard(
                            colors = Gradients.Ocean,
                            watermark = Icons.AutoMirrored.Filled.MenuBook,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                                horizontalArrangement = Arrangement.spacedBy(Spacing.M),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                GlassBadge(Icons.AutoMirrored.Filled.MenuBook)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                                ) {
                                    Text(
                                        text = stringResource(R.string.career_glossary_title),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = OnGradient,
                                    )
                                    Text(
                                        text = stringResource(R.string.career_glossary_subtitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = OnGradient.copy(alpha = 0.92f),
                                    )
                                }
                            }
                        }
                    }
                    item(key = "search") {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text(stringResource(R.string.career_glossary_search)) },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = if (query.isNotEmpty()) {
                                {
                                    ExpressiveIconButton(onClick = { query = "" }) {
                                        Icon(
                                            imageVector = Icons.Filled.Clear,
                                            contentDescription = stringResource(R.string.career_glossary_close),
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                            singleLine = true,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    item(key = "categories") {
                        val options: List<GlossaryCategory?> = listOf(null) + GlossaryCategory.entries
                        ChoiceChips(
                            options = options,
                            selected = selectedCategory,
                            label = { cat ->
                                stringResource(cat?.labelRes ?: R.string.career_services_filter_all)
                            },
                            onSelected = { selectedCategory = it },
                        )
                    }
                    if (filtered.isEmpty()) {
                        item(key = "empty") {
                            SurfaceCard {
                                Text(
                                    text = stringResource(R.string.career_glossary_empty),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { it.first.badge }) { (entry, term, desc) ->
                            GlossaryEntryCard(entry = entry, title = term, description = desc)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlossaryEntryCard(
    entry: GlossaryTerm,
    title: String,
    description: String,
) {
    val accent = when (entry.category) {
        GlossaryCategory.PAY -> Accent.PRIMARY
        GlossaryCategory.RANKINGS -> Accent.SECONDARY
        GlossaryCategory.CONTRACTS -> Accent.TERTIARY
    }
    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
            ) {
                Pill(text = entry.badge, accent = accent)
                Text(
                    text = stringResource(entry.category.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
