package com.nunziotech.koradest.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.module.schoollaws.ClassifiedLaw
import com.nunziotech.koradest.module.schoollaws.LawMacroArea
import com.nunziotech.koradest.module.schoollaws.SchoolLawScanner
import com.nunziotech.koradest.module.schoollaws.SchoolLawSearchEngine

private data class MacroVisual(
    val gradient: List<Color>,
    val icon: ImageVector,
)

private fun LawMacroArea.visual(): MacroVisual = when (this) {
    LawMacroArea.ASSENZE_E_CONGEDI -> MacroVisual(Gradients.Ocean, Icons.Filled.EventBusy)
    LawMacroArea.CONTRATTO_E_RETRIBUZIONE -> MacroVisual(Gradients.Emerald, Icons.Filled.AccountBalance)
    LawMacroArea.DIRITTI_E_TUTELE -> MacroVisual(Gradients.Violet, Icons.Filled.Shield)
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SchoolLawsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onAskKora: (String) -> Unit = {},
    onOpenGenitori: () -> Unit = {},
    viewModel: SchoolLawsViewModel = androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel(),
) {
    val userDefaults by viewModel.userDefaults.collectAsStateWithLifecycle()
    val allClassified = remember {
        SchoolLawScanner.loadBuiltInCatalog().map(SchoolLawScanner::classify)
    }
    val searchEngine = remember(allClassified) { SchoolLawSearchEngine(allClassified) }

    var query by remember { mutableStateOf("") }
    var selectedSubRole by remember { mutableStateOf<com.nunziotech.koradest.module.schoollaws.SchoolSubRole?>(null) }
    var selectedRole by remember { mutableStateOf<String?>(null) }
    var selectedContract by remember { mutableStateOf<String?>(null) }
    var defaultsApplied by remember { mutableStateOf(false) }
    var selectedLaw by remember { mutableStateOf<ClassifiedLaw?>(null) }
    var showDeadlines by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(userDefaults) {
        if (!defaultsApplied && (userDefaults.subRole != null || userDefaults.contractCode != null)) {
            selectedSubRole = userDefaults.subRole
            selectedRole = userDefaults.subRole?.macroRole
            selectedContract = userDefaults.contractCode
            defaultsApplied = true
        }
    }

    val filteredTree = remember(allClassified, query, selectedRole, selectedSubRole, selectedContract) {
        if (query.isNotBlank() || selectedRole != null || selectedContract != null || selectedSubRole != null) {
            val base = if (query.isNotBlank()) {
                searchEngine.search(
                    query = query,
                    role = selectedRole,
                    contractType = selectedContract,
                    topK = 50,
                    subRole = selectedSubRole?.code,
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
        Box(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier.widthIn(max = Dimensions.ContentMaxWidth),
                contentPadding = PaddingValues(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                item(key = "laws-hero") {
                    GradientCard(
                        colors = Gradients.Ocean,
                        modifier = Modifier.appear(0),
                        watermark = Icons.Filled.Gavel,
                    ) {
                        Column(
                            modifier = Modifier.padding(Spacing.S),
                            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                        ) {
                            GlassBadge(Icons.AutoMirrored.Filled.MenuBook)
                            Text(
                                text = stringResource(R.string.school_laws_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = OnGradient,
                            )
                            Text(
                                text = pluralStringResource(R.plurals.school_laws_count, totalShown, totalShown),
                                style = MaterialTheme.typography.bodyMedium,
                                color = OnGradient.copy(alpha = 0.92f),
                            )
                            Spacer(Modifier.height(Spacing.Xxs))
                            Surface(
                                onClick = { showDeadlines = true },
                                shape = CircleShape,
                                color = OnGradient.copy(alpha = 0.2f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = Spacing.S, vertical = Spacing.Xxs),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CalendarMonth,
                                        contentDescription = null,
                                        tint = OnGradient,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.school_laws_deadlines_button),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = OnGradient,
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "laws-search") {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(stringResource(R.string.school_laws_search_hint)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(
                                        imageVector = Icons.Filled.Clear,
                                        contentDescription = null,
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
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
                                val selected = selectedRole == roleKey && selectedSubRole == null
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedRole = roleKey
                                        selectedSubRole = null
                                    },
                                    label = { Text(stringResource(labelRes)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                        ) {
                            com.nunziotech.koradest.module.schoollaws.SchoolSubRole.entries.forEach { sub ->
                                val selected = selectedSubRole == sub
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (selected) {
                                            selectedSubRole = null
                                        } else {
                                            selectedSubRole = sub
                                            selectedRole = sub.macroRole
                                        }
                                    },
                                    label = { Text(sub.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    ),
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
                                val selected = selectedContract == contractKey
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedContract = contractKey },
                                    label = { Text(stringResource(labelRes)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    ),
                                )
                            }
                        }
                    }
                }

                if (filteredTree.isEmpty()) {
                    item(key = "laws-empty") {
                        SurfaceCard {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(Spacing.M),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(32.dp),
                                )
                                Text(
                                    text = stringResource(R.string.school_laws_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                filteredTree.forEach { node ->
                    val visual = node.macro.visual()
                    item(key = "macro-${node.macro.name}") {
                        MacroAreaHeader(
                            title = node.macro.label,
                            visual = visual,
                        )
                    }
                    node.categories.forEach { (category, laws) ->
                        item(key = "cat-header-${category.name}") {
                            Row(
                                modifier = Modifier.padding(top = Spacing.Xxs, start = Spacing.Xxs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(Brush.linearGradient(visual.gradient), CircleShape),
                                )
                                Text(
                                    text = category.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        text = laws.size.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        items(laws, key = { "law-${it.document.id}" }) { entry ->
                            LawTitleRow(
                                title = entry.document.title,
                                gradient = visual.gradient,
                                onClick = { selectedLaw = entry },
                            )
                        }
                    }
                }
            }
        }
    }

    selectedLaw?.let { entry ->
        ModalBottomSheet(
            onDismissRequest = { selectedLaw = null },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            LawDetailSheetContent(
                entry = entry,
                selectedContract = selectedContract,
                selectedSubRole = selectedSubRole,
                onClose = { selectedLaw = null },
                onAskKora = {
                    val roleHint = selectedSubRole?.label ?: selectedRole ?: "personale scolastico"
                    val prompt = "Spiegami in modo semplice come funziona per $roleHint: ${entry.document.title}"
                    selectedLaw = null
                    onAskKora(prompt)
                },
                onOpenGenitori = {
                    selectedLaw = null
                    onOpenGenitori()
                },
            )
        }
    }

    if (showDeadlines) {
        ModalBottomSheet(
            onDismissRequest = { showDeadlines = false },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            SchoolDeadlinesSheetContent(onClose = { showDeadlines = false })
        }
    }
}

@Composable
private fun MacroAreaHeader(
    title: String,
    visual: MacroVisual,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = Spacing.Xs)
            .background(Brush.linearGradient(visual.gradient), MaterialTheme.shapes.large),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.S, vertical = Spacing.Xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Icon(
                imageVector = visual.icon,
                contentDescription = null,
                tint = OnGradient,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = OnGradient,
            )
        }
    }
}

@Composable
private fun LawTitleRow(
    title: String,
    gradient: List<Color>,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.S, vertical = Spacing.S),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(28.dp)
                    .background(Brush.verticalGradient(gradient), RoundedCornerShape(4.dp)),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LawDetailSheetContent(
    entry: ClassifiedLaw,
    selectedContract: String?,
    selectedSubRole: com.nunziotech.koradest.module.schoollaws.SchoolSubRole?,
    onClose: () -> Unit,
    onAskKora: () -> Unit,
    onOpenGenitori: () -> Unit,
) {
    val doc = entry.document
    val visual = entry.path.macro.visual()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.M)
            .padding(bottom = Spacing.Xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        // Vibrant header banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(visual.gradient), MaterialTheme.shapes.extraLarge)
                .padding(Spacing.M),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = OnGradient.copy(alpha = 0.2f),
                    ) {
                        Text(
                            text = entry.path.category.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = OnGradient,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.school_laws_close),
                            tint = OnGradient,
                        )
                    }
                }
                Text(
                    text = doc.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = OnGradient,
                )
                val refLine = listOf(doc.source, doc.article, doc.aranReference)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                if (refLine.isNotBlank()) {
                    Text(
                        text = refLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = OnGradient.copy(alpha = 0.92f),
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                ) {
                    val yearPill = stringResource(R.string.school_laws_year_badge, doc.year, doc.lastVerifiedYear)
                    Surface(shape = CircleShape, color = OnGradient.copy(alpha = 0.16f)) {
                        Text(
                            text = yearPill,
                            style = MaterialTheme.typography.labelSmall,
                            color = OnGradient,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    doc.appliesTo.forEach { role ->
                        Surface(shape = CircleShape, color = OnGradient.copy(alpha = 0.16f)) {
                            Text(
                                text = role,
                                style = MaterialTheme.typography.labelSmall,
                                color = OnGradient,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }

        // Sintesi
        DetailSectionCard(
            icon = Icons.Filled.Description,
            title = stringResource(R.string.school_laws_section_summary),
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Text(
                text = doc.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        // Regole per profilo scolastico (CS, AA, AT, DSGA, Docenti)
        if (doc.rulesByRole.isNotEmpty()) {
            DetailSectionCard(
                icon = Icons.Filled.Shield,
                title = "Regole per il tuo profilo",
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                    doc.rulesByRole.forEach { (roleKey, rule) ->
                        val isHighlighted = selectedSubRole?.code == roleKey
                        val roleLabel = com.nunziotech.koradest.module.schoollaws.SchoolSubRole.entries
                            .firstOrNull { it.code == roleKey }?.label ?: roleKey
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (isHighlighted) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(Spacing.Xs),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = roleLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isHighlighted) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                )
                                Text(
                                    text = rule,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Regole per contratto
        if (doc.rulesByContract.isNotEmpty()) {
            DetailSectionCard(
                icon = Icons.Filled.Balance,
                title = stringResource(R.string.school_laws_section_contracts),
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                    doc.rulesByContract.forEach { (contractKey, rule) ->
                        val isHighlighted = selectedContract == contractKey
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (isHighlighted) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(Spacing.Xs),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = contractDisplayName(contractKey),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isHighlighted) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                )
                                Text(
                                    text = rule,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isHighlighted) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Formula / Calcolo
        if (doc.formula.isNotBlank()) {
            DetailSectionCard(
                icon = Icons.Filled.Calculate,
                title = stringResource(R.string.school_laws_section_formula),
                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = doc.formula,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(Spacing.S),
                    )
                }
            }
        }

        // Procedura passo passo
        if (doc.procedureSteps.isNotEmpty()) {
            DetailSectionCard(
                icon = Icons.Filled.FormatListNumbered,
                title = stringResource(R.string.school_laws_section_procedure),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.primary,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                    doc.procedureSteps.forEachIndexed { idx, step ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Consigli pratici
        if (doc.practicalAdvice.isNotEmpty()) {
            DetailSectionCard(
                icon = Icons.Filled.Lightbulb,
                title = stringResource(R.string.school_laws_section_advice),
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                contentColor = MaterialTheme.colorScheme.secondary,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                    doc.practicalAdvice.forEach { advice ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        ) {
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = advice,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // Scadenze / Sanzioni
        if (doc.sanctionsOrDeadlines.isNotBlank()) {
            DetailSectionCard(
                icon = Icons.Filled.Warning,
                title = stringResource(R.string.school_laws_section_deadlines),
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
            ) {
                Text(
                    text = doc.sanctionsOrDeadlines,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        // Domande frequenti (Q&A)
        if (doc.qa.isNotEmpty()) {
            DetailSectionCard(
                icon = Icons.AutoMirrored.Filled.HelpOutline,
                title = stringResource(R.string.school_laws_section_faq),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.tertiary,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                    doc.qa.forEach { qa ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(Spacing.S),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = qa.question,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = qa.answer,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (entry.path.category == com.nunziotech.koradest.module.schoollaws.LawCategory.MATERNITA ||
            entry.path.category == com.nunziotech.koradest.module.schoollaws.LawCategory.SICUREZZA
        ) {
            androidx.compose.material3.OutlinedButton(
                onClick = onOpenGenitori,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
            ) {
                Text("Apri in Mamme e Papà (Calcolatori & Istanze)")
            }
        }

        Button(
            onClick = onAskKora,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(Spacing.Xs))
            Text(
                text = stringResource(R.string.school_laws_ask_kora),
                fontWeight = FontWeight.SemiBold,
            )
        }

        Spacer(Modifier.height(Spacing.S))
    }
}

private data class SchoolDeadline(
    val period: String,
    val title: String,
    val description: String,
    val gradient: List<Color>,
)

@Composable
private fun SchoolDeadlinesSheetContent(
    onClose: () -> Unit,
) {
    val deadlines = remember {
        listOf(
            SchoolDeadline(
                period = "12 Gennaio",
                title = "Cassa allargata & CU altro datore",
                description = "Termine per consegnare la CU di un altro datore alla scuola/RTS così da unificare il conguaglio NoiPA.",
                gradient = Gradients.Ocean,
            ),
            SchoolDeadline(
                period = "Febbraio (entro 28/02)",
                title = "Conguaglio IRPEF e addizionali",
                description = "Verifica nel cedolino NoiPA eventuale credito/debito fiscale e recupero cuneo o trattamento integrativo.",
                gradient = Gradients.Sunset,
            ),
            SchoolDeadline(
                period = "Marzo (metà mese)",
                title = "Certificazione Unica (CU) & GPS",
                description = "Rilascio della CU NoiPA (e INPS se NASpI). Negli anni di aggiornamento, apertura domanda GPS su Istanze Online.",
                gradient = Gradients.Violet,
            ),
            SchoolDeadline(
                period = "Giugno – Luglio",
                title = "NASpI, ferie e 150 preferenze",
                description = "Precari al 30/06: domanda NASpI entro 68 giorni dalla scadenza. Invio domanda estiva 150 preferenze GPS.",
                gradient = Gradients.Emerald,
            ),
            SchoolDeadline(
                period = "Agosto – Settembre",
                title = "Presa di servizio e rinnovi",
                description = "Immissioni in ruolo, nomine da algoritmo GPS, presa di servizio del 1° settembre e adeguamenti stipendiali.",
                gradient = Gradients.Ocean,
            ),
            SchoolDeadline(
                period = "Dicembre (15–18)",
                title = "Tredicesima mensilità",
                description = "Pagamento della tredicesima su NoiPA e controllo del cedolino speciale di fine anno.",
                gradient = Gradients.Berry,
            ),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Spacing.M)
            .padding(bottom = Spacing.Xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = stringResource(R.string.school_laws_deadlines_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.school_laws_close),
                )
            }
        }
        deadlines.forEach { item ->
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(Spacing.S),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height(52.dp)
                            .background(Brush.verticalGradient(item.gradient), RoundedCornerShape(4.dp)),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.period,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailSectionCard(
    icon: ImageVector,
    title: String,
    containerColor: Color,
    contentColor: Color,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                )
            }
            content()
        }
    }
}

@Composable
private fun contractDisplayName(key: String): String = when (key) {
    "TI" -> stringResource(R.string.school_laws_contract_ti)
    "TD_30_06" -> stringResource(R.string.school_laws_contract_30_06)
    "TD_31_08" -> stringResource(R.string.school_laws_contract_31_08)
    "SUPPLENZA_BREVE" -> stringResource(R.string.school_laws_contract_short)
    else -> key
}
