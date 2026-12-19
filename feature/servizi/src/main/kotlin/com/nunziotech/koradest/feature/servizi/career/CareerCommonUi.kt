package com.nunziotech.koradest.feature.servizi.career

import androidx.activity.compose.BackHandler
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import com.nunziotech.koradest.core.designsystem.help.HelpGroupTitle
import com.nunziotech.koradest.core.designsystem.help.HelpText
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.rich.entranceProgress
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.FittedSingleLineText
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.isExtraLargeFontScale
import com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.module.scoring.PermanentRequirement

private const val MonthDays = 30
private const val FullCircle = 360f
private const val TopAngle = -90f
private val ButtonHeight = 56.dp

internal fun LazyListScope.sectionTitle(key: String, text: Int, helpBody: Int? = null, helpWhy: Int? = null) {
    item(key = key) {
        if (helpBody == null) {
            GroupTitle(stringResource(text), Modifier.semantics { heading() })
        } else {
            HelpGroupTitle(
                text = stringResource(text),
                help = HelpText(
                    title = stringResource(text),
                    body = stringResource(helpBody),
                    why = helpWhy?.let { stringResource(it) },
                ),
                modifier = Modifier.semantics { heading() },
            )
        }
    }
}

@Composable
internal fun ActionButton(text: String, icon: ImageVector, onClick: () -> Unit) {
    ExpressiveFilledTonalButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
        Text(text)
    }
}

@Composable
internal fun durationText(days: Int): String {
    val months = days / MonthDays
    val rest = days % MonthDays
    return stringResource(
        R.string.career_duration,
        pluralStringResource(R.plurals.career_months, months, months),
        pluralStringResource(R.plurals.career_days, rest, rest),
    )
}

@Composable
internal fun HeroBigText(text: String) {
    Text(
        text,
        style = if (isExtraLargeFontScale()) {
            MaterialTheme.typography.headlineMedium
        } else {
            MaterialTheme.typography.headlineLarge
        },
        fontWeight = FontWeight.ExtraBold,
        color = OnGradient,
    )
}

@Composable
internal fun HeroBodyText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, color = OnGradient)
}

@Composable
internal fun HeroHeader(icon: ImageVector, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        GlassBadge(icon)
        Text(text, style = MaterialTheme.typography.titleMedium, color = OnGradient)
    }
}

@Composable
internal fun ProgressRing(progress: Float, label: String) {
    val entrance = entranceProgress(progress)
    val ringSize = 88.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.35f)
    Box(modifier = Modifier.size(ringSize), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(ringSize)) {
            val width = 9.dp.toPx()
            val box = Size(size.width - width, size.height - width)
            val corner = Offset(width / 2f, width / 2f)
            drawArc(Color.White.copy(alpha = 0.22f), 0f, FullCircle, false, corner, box, style = Stroke(width))
            drawArc(
                Color.White,
                TopAngle,
                FullCircle * progress * entrance,
                false,
                corner,
                box,
                style = Stroke(width, cap = StrokeCap.Round),
            )
        }
        FittedSingleLineText(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = OnGradient,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RequirementCard(requirement: PermanentRequirement) {
    GradientCard(
        colors = if (requirement.reached) Gradients.Forest else Gradients.Ocean,
        modifier = Modifier.appear(0),
        watermark = Icons.Filled.WorkspacePremium,
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            HeroHeader(Icons.Filled.WorkspacePremium, stringResource(R.string.career_requirement))
            val ringLabel = "${(requirement.progress * 100).toInt()}%"
            val statusText = if (requirement.reached) {
                stringResource(R.string.career_requirement_reached)
            } else {
                stringResource(R.string.career_requirement_missing, durationText(requirement.missingDays))
            }
            if (isLargeFontScale()) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
                    ProgressRing(requirement.progress, ringLabel)
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                        HeroBigText(durationText(requirement.days))
                        HeroBodyText(statusText)
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.M),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ProgressRing(requirement.progress, ringLabel)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                        HeroBigText(durationText(requirement.days))
                        HeroBodyText(statusText)
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                val date = requirement.reachedOn
                if (date != null && !requirement.reached) {
                    GlassPill(
                        stringResource(R.string.career_requirement_date, shortDate(date)),
                        icon = Icons.Filled.EventAvailable,
                    )
                } else if (!requirement.reached) {
                    GlassPill(
                        stringResource(R.string.career_requirement_planned, durationText(requirement.daysWithPlanned)),
                        icon = Icons.Filled.Schedule,
                    )
                }
                if (requirement.ongoing) GlassPill(stringResource(R.string.career_ongoing))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ScoreCard(state: CareerUiState, onEvent: (CareerEvent) -> Unit) {
    val now = state.scoreToday ?: return
    val later = state.scoreEndOfYear ?: return
    GradientCard(
        colors = Gradients.Violet,
        modifier = Modifier.appear(1),
        watermark = Icons.Filled.EmojiEvents,
        onClick = { onEvent(CareerEvent.TabSelected(CareerTab.SCORES)) },
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            HeroHeader(Icons.Filled.EmojiEvents, stringResource(R.string.career_score_today))
            HeroBigText(PointsFormatter.format(now.totalMilli))
            HeroBodyText(
                stringResource(
                    R.string.career_score_later,
                    shortDate(state.endOfYear),
                    PointsFormatter.format(later.totalMilli),
                    PointsFormatter.format(later.totalMilli - now.totalMilli),
                ),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                GlassPill(stringResource(R.string.career_score_titles, PointsFormatter.format(now.cultureMilli)))
                GlassPill(stringResource(R.string.career_score_service, PointsFormatter.format(now.serviceMilli)))
            }
        }
    }
}

internal fun LazyListScope.projectionRows(state: CareerUiState) {
    val highest = state.projection.maxOfOrNull { it.result.totalMilli }?.coerceAtLeast(1) ?: return
    items(state.projection.size, key = { "point-$it" }) { index ->
        val point = state.projection[index]
        SurfaceCard {
            Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                LabelValue(
                    if (point.date == state.today) stringResource(R.string.career_today) else shortDate(point.date),
                    stringResource(R.string.career_points, PointsFormatter.format(point.result.totalMilli)),
                )
                ExpressiveLinearProgress(
                    wavy = false,
                    progress = { point.result.totalMilli.toFloat() / highest },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 8.dp),
                )
                Explanation(stringResource(R.string.career_point_requirement, durationText(point.requirementDays)))
            }
        }
    }
}

@Composable
internal fun CareerFormScaffold(
    title: String,
    isNew: Boolean,
    ready: Boolean,
    snackbar: SnackbarHostState,
    onEvent: (CareerEvent) -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    BackHandler { onEvent(CareerEvent.FormDismissed) }
    ScreenScaffold(
        title = title,
        modifier = modifier,
        onBack = { onEvent(CareerEvent.FormDismissed) },
        snackbarHostState = snackbar,
        actions = {
            if (!isNew) {
                ExpressiveIconButton(onClick = { onEvent(CareerEvent.DeleteRequested) }) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.career_delete))
                }
            }
        },
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            val horizontalPadding = if (maxWidth >= Dimensions.MediumWidthLimit) Spacing.L else Spacing.M
            Column(
                modifier = Modifier
                    .widthIn(max = Dimensions.ContentMaxWidth)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = horizontalPadding, vertical = Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                content()
                if (!ready) Explanation(stringResource(R.string.career_form_missing))
                ExpressiveButton(
                    onClick = { onEvent(CareerEvent.FormSaved) },
                    enabled = ready,
                    modifier = Modifier.fillMaxWidth().heightIn(min = ButtonHeight),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
                    Text(stringResource(R.string.career_save))
                }
            }
        }
    }
}
