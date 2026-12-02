package com.nunziotech.koradest.feature.servizi.career

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.Stat
import com.nunziotech.koradest.core.designsystem.rich.StatGrid
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.rich.entranceProgress
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.module.scoring.CareerEngine
import com.nunziotech.koradest.module.scoring.PermanentRequirement
import com.nunziotech.koradest.module.scoring.ServiceKind
import com.nunziotech.koradest.module.scoring.ServicePeriod
import com.nunziotech.koradest.module.scoring.ThirdBandEngine
import com.nunziotech.koradest.module.scoring.ThirdBandResult

private const val MonthDays = 30
private const val FullCircle = 360f
private const val TopAngle = -90f

private fun LazyListScope.title(key: String, text: Int) {
    item(key = key) { GroupTitle(stringResource(text), Modifier.semantics { heading() }) }
}

@Composable
internal fun ActionButton(text: String, icon: ImageVector, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
        Text(text)
    }
}

@Composable
private fun duration(days: Int): String {
    val months = days / MonthDays
    val rest = days % MonthDays
    return stringResource(
        R.string.career_duration,
        pluralStringResource(R.plurals.career_months, months, months),
        pluralStringResource(R.plurals.career_days, rest, rest),
    )
}

@Composable
private fun Big(text: String) {
    Text(text, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, color = OnGradient)
}

@Composable
private fun Body(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, color = OnGradient)
}

@Composable
private fun Header(icon: ImageVector, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), verticalAlignment = Alignment.CenterVertically) {
        GlassBadge(icon)
        Text(text, style = MaterialTheme.typography.titleMedium, color = OnGradient)
    }
}

@Composable
private fun Ring(progress: Float, label: String) {
    val entrance = entranceProgress(progress)
    Box(modifier = Modifier.size(88.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(88.dp)) {
            val width = 9.dp.toPx()
            val box = Size(size.width - width, size.height - width)
            val corner = Offset(width / 2f, width / 2f)
            drawArc(Color.White.copy(alpha = 0.22f), 0f, FullCircle, false, corner, box, style = Stroke(width))
            drawArc(
                Color.White, TopAngle, FullCircle * progress * entrance, false, corner, box,
                style = Stroke(width, cap = StrokeCap.Round),
            )
        }
        Text(label, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = OnGradient)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RequirementCard(requirement: PermanentRequirement) {
    GradientCard(
        colors = if (requirement.reached) Gradients.Forest else Gradients.Ocean,
        modifier = Modifier.appear(0),
        watermark = Icons.Filled.WorkspacePremium,
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Header(Icons.Filled.WorkspacePremium, stringResource(R.string.career_requirement))
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.M),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Ring(requirement.progress, "${(requirement.progress * 100).toInt()}%")
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                    Big(duration(requirement.days))
                    Body(
                        if (requirement.reached) {
                            stringResource(R.string.career_requirement_reached)
                        } else {
                            stringResource(R.string.career_requirement_missing, duration(requirement.missingDays))
                        },
                    )
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                val date = requirement.reachedOn
                if (date != null && !requirement.reached) {
                    GlassPill(stringResource(R.string.career_requirement_date, shortDate(date)), icon = Icons.Filled.EventAvailable)
                } else if (!requirement.reached) {
                    GlassPill(
                        stringResource(R.string.career_requirement_planned, duration(requirement.daysWithPlanned)),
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
private fun ScoreCard(state: CareerUiState, onEvent: (CareerEvent) -> Unit) {
    val now = state.scoreToday ?: return
    val later = state.scoreEndOfYear ?: return
    GradientCard(
        colors = Gradients.Violet,
        modifier = Modifier.appear(1),
        watermark = Icons.Filled.EmojiEvents,
        onClick = { onEvent(CareerEvent.TabSelected(CareerTab.SCORES)) },
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Header(Icons.Filled.EmojiEvents, stringResource(R.string.career_score_today))
            Big(PointsFormatter.format(now.totalMilli))
            Body(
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

internal fun LazyListScope.summaryPage(
    state: CareerUiState,
    onEvent: (CareerEvent) -> Unit,
    onExportPdf: () -> Unit,
) {
    val requirement = state.requirement ?: return
    item(key = "requirement") { RequirementCard(requirement) }
    state.permanentToday?.let { permanent ->
        item(key = "permanent") {
            ListRow(
                icon = Icons.Filled.WorkspacePremium,
                accent = Accent.SECONDARY,
                title = stringResource(R.string.career_permanent_score),
                subtitle = stringResource(
                    R.string.career_permanent_detail,
                    PointsFormatter.format(permanent.cultureMilli),
                    PointsFormatter.format(permanent.serviceMilli),
                ),
                highlight = PointsFormatter.format(permanent.totalMilli),
            )
        }
    }
    item(key = "score") { ScoreCard(state, onEvent) }
    state.checklist?.let { status ->
        item(key = "checklist") { CareerChecklistCard(status) }
    }
    state.teacherSummary?.let { teacher ->
        item(key = "teacher") { TeacherSummaryCard(teacher) }
    }
    item(key = "export-pdf") {
        ActionButton(
            stringResource(R.string.career_export_pdf),
            Icons.Filled.CloudDownload,
            onExportPdf,
        )
    }
    val missing = buildList {
        if (state.scoring.services.isEmpty()) add(R.string.career_missing_services to CareerTab.SERVICES)
        if (state.scoring.grade == null) add(R.string.career_missing_grade to CareerTab.TITLES)
        if (state.scoring.titles.isEmpty()) add(R.string.career_missing_titles to CareerTab.TITLES)
    }
    if (state.importable.isNotEmpty()) {
        item(key = "import") {
            ActionButton(
                pluralStringResource(R.plurals.career_import_offer, state.importable.size, state.importable.size),
                Icons.Filled.CloudDownload,
            ) { onEvent(CareerEvent.ImportToggled(true)) }
        }
    }
    if (missing.isNotEmpty()) {
        title("missing-title", R.string.career_missing)
        items(missing.size, key = { "missing-$it" }) { index ->
            ListRow(
                icon = Icons.Filled.Info,
                accent = Accent.TERTIARY,
                title = stringResource(missing[index].first),
                onClick = { onEvent(CareerEvent.TabSelected(missing[index].second)) },
            )
        }
    }
    title("numbers-title", R.string.career_numbers)
    item(key = "numbers") {
        val served = state.scoring.services.flatMap {
            CareerEngine.pieces(it.start, minOf(it.end, state.today), emptyList())
        }
        StatGrid(
            listOf(
                Stat(
                    stringResource(R.string.career_total_service),
                    duration(CareerEngine.merge(served).sumOf(CareerEngine::commercialDays)),
                ),
                Stat(stringResource(R.string.career_unpaid), duration(state.unpaidDays)),
                Stat(stringResource(R.string.career_contracts), state.scoring.services.size.toString()),
                Stat(
                    stringResource(R.string.career_planned_contracts),
                    state.scoring.services.count { it.end.isAfter(state.today) }.toString(),
                ),
                Stat(stringResource(R.string.career_titles_count), state.scoring.titles.size.toString()),
                Stat(stringResource(R.string.career_planned_absences), state.plannedAbsences.toString()),
            ),
        )
    }
    title("projection-title", R.string.career_projection)
    projectionRows(state)
    item(key = "disclaimer") { Explanation(stringResource(R.string.career_disclaimer)) }
}

private fun LazyListScope.projectionRows(state: CareerUiState) {
    val highest = state.projection.maxOfOrNull { it.result.totalMilli }?.coerceAtLeast(1) ?: return
    items(state.projection.size, key = { "point-$it" }) { index ->
        val point = state.projection[index]
        SurfaceCard {
            Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                LabelValue(
                    if (point.date == state.today) stringResource(R.string.career_today) else shortDate(point.date),
                    stringResource(R.string.career_points, PointsFormatter.format(point.result.totalMilli)),
                )
                LinearProgressIndicator(
                    progress = { point.result.totalMilli.toFloat() / highest },
                    drawStopIndicator = {},
                    modifier = Modifier.fillMaxWidth().heightIn(min = 8.dp),
                )
                Explanation(stringResource(R.string.career_point_requirement, duration(point.requirementDays)))
            }
        }
    }
}

internal fun LazyListScope.servicesPage(
    state: CareerUiState,
    onEvent: (CareerEvent) -> Unit,
    onPickPolisPdf: () -> Unit,
) {
    item(key = "add") {
        ActionButton(stringResource(R.string.career_add_service), Icons.Filled.Add) { onEvent(CareerEvent.NewService) }
    }
    if (state.importable.isNotEmpty()) {
        item(key = "import") {
            ActionButton(
                pluralStringResource(R.plurals.career_import_offer, state.importable.size, state.importable.size),
                Icons.Filled.CloudDownload,
            ) { onEvent(CareerEvent.ImportToggled(true)) }
        }
    }
    item(key = "import-polis") {
        ActionButton(
            stringResource(R.string.career_polis_import),
            Icons.Filled.UploadFile,
            onPickPolisPdf,
        )
    }
    if (state.scoring.services.isEmpty()) {
        item(key = "empty") { Explanation(stringResource(R.string.career_services_empty)) }
        return
    }
    val years = state.scoring.services.groupBy { ThirdBandEngine.schoolYearOf(it.start) }.toSortedMap(reverseOrder())
    years.forEach { (year, services) ->
        item(key = "year-$year") {
            GroupTitle(
                stringResource(R.string.career_school_year, year, (year + 1) % 100),
                Modifier.semantics { heading() },
            )
        }
        val ordered = services.sortedByDescending { it.start }
        items(ordered.size, key = { "service-${ordered[it].id}" }) { index ->
            ServiceRow(ordered[index], state, onEvent)
        }
    }
}

@Composable
private fun ServiceRow(period: ServicePeriod, state: CareerUiState, onEvent: (CareerEvent) -> Unit) {
    val future = period.start.isAfter(state.today)
    val running = !future && !period.end.isBefore(state.today)
    val role = period.role?.let { stringResource(it.labelRes()) } ?: stringResource(
        if (period.kind == ServiceKind.STATE_ADMINISTRATION) {
            R.string.career_nature_administration
        } else {
            R.string.career_nature_school
        },
    )
    val days = CareerEngine.commercialDays(period.start..period.end)
    ListRow(
        icon = Icons.Filled.Work,
        accent = when {
            future -> Accent.TERTIARY
            running -> Accent.PRIMARY
            else -> Accent.NEUTRAL
        },
        title = role,
        highlight = when {
            future -> stringResource(R.string.career_planned)
            running -> stringResource(R.string.career_ongoing)
            else -> null
        },
        subtitle = listOfNotNull(
            "${shortDate(period.start)} → ${shortDate(period.end)} · ${duration(days)}",
            period.schoolName.takeIf { it.isNotBlank() },
            stringResource(period.sector.labelRes()),
            period.schoolCode.takeIf { it.isNotBlank() },
            stringResource(contractLabel(period.contract)) + " · " +
                stringResource(R.string.career_hours_row, period.weeklyHours, period.fullHours),
            period.protocol.takeIf { it.isNotBlank() }?.let { stringResource(R.string.career_protocol_row, it) },
            period.notes.takeIf { it.isNotBlank() },
        ).joinToString("\n"),
        onClick = { onEvent(CareerEvent.EditService(period.id)) },
    )
}

internal fun LazyListScope.titlesPage(state: CareerUiState, onEvent: (CareerEvent) -> Unit) {
    title("grade-title", R.string.career_grade)
    item(key = "grade") {
        SurfaceCard {
            Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                Explanation(stringResource(R.string.career_grade_hint))
                ChoiceChips(
                    options = GradeParser.Scales,
                    selected = state.gradeScale,
                    label = { stringResource(R.string.career_scale, it) },
                    onSelected = { onEvent(CareerEvent.GradeChanged(state.gradeText, it)) },
                )
                OutlinedTextField(
                    value = state.gradeText,
                    onValueChange = { onEvent(CareerEvent.GradeChanged(it.take(6), state.gradeScale)) },
                    label = { Text(stringResource(R.string.career_grade_value)) },
                    isError = state.gradeInvalid,
                    supportingText = if (state.gradeInvalid) {
                        { Text(stringResource(R.string.career_grade_invalid)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                ActionButton(stringResource(R.string.career_grade_save), Icons.Filled.School) {
                    onEvent(CareerEvent.GradeSaved)
                }
                state.scoreToday?.let {
                    LabelValue(stringResource(R.string.career_grade_points), PointsFormatter.format(it.gradeMilli))
                }
            }
        }
    }
    title("titles-title", R.string.career_titles)
    item(key = "add-title") {
        ActionButton(stringResource(R.string.career_add_title), Icons.Filled.Add) { onEvent(CareerEvent.NewTitle) }
    }
    if (state.scoring.titles.isEmpty()) {
        item(key = "titles-empty") { Explanation(stringResource(R.string.career_titles_empty)) }
    }
    val titles = state.scoring.titles.sortedByDescending { it.obtainedOn }
    val counted = state.scoreEndOfYear?.culture.orEmpty().associate { it.item to it.milli }
    items(titles.size, key = { "title-${titles[it].id}" }) { index ->
        val item = titles[index]
        val points = item.kind.culture?.let { counted[it] }
        ListRow(
            icon = item.kind.icon(),
            accent = if (item.obtainedOn.isAfter(state.today)) Accent.TERTIARY else Accent.PRIMARY,
            title = item.name,
            highlight = if (item.obtainedOn.isAfter(state.today)) stringResource(R.string.career_planned) else null,
            subtitle = listOfNotNull(
                stringResource(item.kind.labelRes()),
                shortDate(item.obtainedOn),
                item.issuer.takeIf { it.isNotBlank() },
                item.grade.takeIf { it.isNotBlank() },
            ).joinToString(" · "),
            onClick = { onEvent(CareerEvent.EditTitle(item.id)) },
            trailing = {
                Text(
                    points?.let { "+" + PointsFormatter.format(it) } ?: stringResource(R.string.career_no_points),
                    style = MaterialTheme.typography.labelLarge,
                )
            },
        )
    }
    if (titles.isNotEmpty()) {
        item(key = "titles-note") { Explanation(stringResource(R.string.career_titles_note)) }
    }
}

internal fun LazyListScope.scoresPage(state: CareerUiState, onEvent: (CareerEvent) -> Unit) {
    val result = state.scoreToday ?: return
    item(key = "score") { ScoreCard(state, onEvent) }
    state.teacherSummary?.let { teacher ->
        item(key = "teacher-score") { TeacherSummaryCard(teacher) }
    }
    title("breakdown-title", R.string.career_breakdown)
    item(key = "breakdown") { Breakdown(result) }
    title("profiles-title", R.string.career_profiles)
    items(state.profiles.size, key = { "profile-" + state.profiles[it].profile.name }) { index ->
        val row = state.profiles[index]
        ListRow(
            icon = Icons.Filled.EmojiEvents,
            accent = if (row.profile == state.scoring.target) Accent.PRIMARY else Accent.NEUTRAL,
            title = stringResource(row.profile.labelRes()),
            subtitle = stringResource(
                R.string.career_profile_row,
                shortDate(state.endOfYear),
                PointsFormatter.format(row.endOfYearMilli),
                duration(row.requirementDays),
            ),
            onClick = { onEvent(CareerEvent.TargetChanged(row.profile)) },
            trailing = {
                Text(
                    PointsFormatter.format(row.todayMilli),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            },
        )
    }
    state.rules?.let { rules ->
        title("rules-title", R.string.career_rules)
        item(key = "rules") {
            SurfaceCard {
                Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                    Text("${rules.reference} · ${rules.title}", style = MaterialTheme.typography.titleSmall)
                    rules.notes.forEach { Explanation("• $it") }
                    Explanation("• " + stringResource(R.string.career_rule_requirement))
                    Explanation("• " + stringResource(R.string.career_rule_permanent))
                }
            }
        }
    }
}

@Composable
private fun Breakdown(result: ThirdBandResult) {
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            LabelValue(stringResource(R.string.career_grade), PointsFormatter.format(result.gradeMilli))
            result.culture.forEach {
                LabelValue(stringResource(it.item.labelRes()), PointsFormatter.format(it.milli))
            }
            result.years.sortedByDescending { it.schoolYear }.forEach { year ->
                val months = result.services.filter { it.schoolYear == year.schoolYear }.sumOf { it.months }
                LabelValue(
                    stringResource(R.string.career_year_line, year.schoolYear, (year.schoolYear + 1) % 100, months) +
                        if (year.capped) " · " + stringResource(R.string.career_capped) else "",
                    PointsFormatter.format(year.milli),
                )
            }
            if (result.discardedOverlapDays > 0) {
                Explanation(
                    pluralStringResource(
                        R.plurals.career_overlap, result.discardedOverlapDays, result.discardedOverlapDays,
                    ),
                )
            }
            LabelValue(stringResource(R.string.career_total), PointsFormatter.format(result.totalMilli))
        }
    }
}

internal fun LazyListScope.futurePage(state: CareerUiState, onEvent: (CareerEvent) -> Unit) {
    val point = state.future ?: return
    item(key = "date") {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Explanation(stringResource(R.string.career_future_hint))
            val year = state.endOfYear
            ChoiceChips(
                options = listOf(year, year.plusYears(1), year.plusYears(2)),
                selected = state.futureDate,
                label = { shortDate(it) },
                onSelected = { onEvent(CareerEvent.FutureDateSelected(it)) },
            )
            DateField(
                value = state.futureDate,
                onValueChange = { onEvent(CareerEvent.FutureDateSelected(it)) },
                label = stringResource(R.string.career_future_date),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    item(key = "future") {
        GradientCard(colors = Gradients.Berry, watermark = Icons.Filled.AutoGraph) {
            Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                Header(Icons.Filled.AutoGraph, stringResource(R.string.career_future_at, shortDate(point.date)))
                Big(stringResource(R.string.career_points, PointsFormatter.format(point.result.totalMilli)))
                val now = state.scoreToday?.totalMilli ?: 0
                Body(
                    stringResource(
                        R.string.career_future_delta, PointsFormatter.format((point.result.totalMilli - now).coerceAtLeast(0)),
                    ),
                )
                GlassPill(stringResource(R.string.career_point_requirement, duration(point.requirementDays)))
            }
        }
    }
    title("scenario-title", R.string.career_scenarios)
    items(state.scenarios.size, key = { "scenario-" + state.scenarios[it].scenario.name }) { index ->
        val scenario = state.scenarios[index]
        ListRow(
            icon = Icons.Filled.AutoGraph,
            accent = if (scenario.deltaMilli > 0) Accent.PRIMARY else Accent.NEUTRAL,
            title = stringResource(scenario.scenario.labelRes()),
            subtitle = stringResource(R.string.career_scenario_total, PointsFormatter.format(scenario.totalMilli)),
            trailing = {
                Text(
                    "+" + PointsFormatter.format(scenario.deltaMilli.coerceAtLeast(0)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            },
        )
    }
    title("timeline-title", R.string.career_projection)
    projectionRows(state)
}
