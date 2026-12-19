package com.nunziotech.koradest.feature.servizi.career.home

import androidx.compose.foundation.clickable
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.feature.servizi.career.CareerEvent
import com.nunziotech.koradest.feature.servizi.career.CareerTab
import com.nunziotech.koradest.feature.servizi.career.CareerUiState
import com.nunziotech.koradest.module.scoring.TitleKind

private data class GuidanceStep(
    val done: Boolean,
    val labelRes: Int,
    val onAction: () -> Unit,
)

@Composable
internal fun CareerHomeGuidanceCard(
    state: CareerUiState,
    onEvent: (CareerEvent) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenGlossary: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasServices = state.scoring.services.isNotEmpty()
    val allClassified = hasServices && state.scoring.services.none { !it.isClassified }
    val hasTitles = state.scoring.titles.isNotEmpty()
    val hasApps = state.scoring.applications.isNotEmpty()
    val ciadRequired = state.checklist?.ciadRequired == true
    val hasCiadOrNotNeeded = !ciadRequired ||
        state.scoring.titles.any { it.kind == TitleKind.DIGITAL_LITERACY }

    val steps = listOf(
        GuidanceStep(
            done = allClassified,
            labelRes = if (hasServices) {
                R.string.career_guide_step_classify_services
            } else {
                R.string.career_guide_step_add_services
            },
            onAction = { onEvent(CareerEvent.TabSelected(CareerTab.SERVICES)) },
        ),
        GuidanceStep(
            done = hasTitles,
            labelRes = R.string.career_guide_step_add_titles,
            onAction = { onEvent(CareerEvent.TabSelected(CareerTab.TITLES)) },
        ),
        GuidanceStep(
            done = hasApps,
            labelRes = R.string.career_guide_step_add_application,
            onAction = { onEvent(CareerEvent.TabSelected(CareerTab.APPLICATIONS)) },
        ),
        GuidanceStep(
            done = hasCiadOrNotNeeded,
            labelRes = R.string.career_guide_step_ciad_or_profile,
            onAction = if (ciadRequired) {
                { onEvent(CareerEvent.TabSelected(CareerTab.TITLES)) }
            } else {
                onOpenProfile
            },
        ),
    )
    val completed = steps.count { it.done }
    val nextStep = steps.firstOrNull { !it.done }
    val progress = completed.toFloat() / steps.size.toFloat()

    SurfaceCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (nextStep == null) Icons.Filled.CheckCircle else Icons.Filled.Flag,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = if (nextStep == null) {
                        stringResource(R.string.career_guide_complete_title)
                    } else {
                        stringResource(R.string.career_guide_progress_title, completed, steps.size)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
            }
            ExpressiveLinearProgress(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
            )
            if (nextStep != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimensions.MinTouchTarget)
                        .clickable(onClick = nextStep.onAction),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.S, vertical = Spacing.Xs),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(nextStep.labelRes),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(Icons.Filled.ChevronRight, contentDescription = null)
                    }
                }
            }
            ExpressiveFilledTonalButton(
                onClick = onOpenGlossary,
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                    contentDescription = null,
                    modifier = Modifier.padding(end = Spacing.Xs),
                )
                Text(stringResource(R.string.career_glossary_open_button))
            }
        }
    }
}
