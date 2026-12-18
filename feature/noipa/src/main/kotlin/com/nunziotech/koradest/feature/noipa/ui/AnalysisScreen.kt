package com.nunziotech.koradest.feature.noipa.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.rich.ExplainCard
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.FlowChart
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.PairedBars
import com.nunziotech.koradest.core.designsystem.rich.PairedValue
import com.nunziotech.koradest.core.designsystem.rich.SummaryCard
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.rich.entranceProgress
import com.nunziotech.koradest.core.designsystem.rich.shortMonth
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.NoipaInsights
import com.nunziotech.koradest.core.domain.calc.PaymentKind
import com.nunziotech.koradest.feature.noipa.NoipaAnalysis
import com.nunziotech.koradest.feature.noipa.NoipaEvent
import com.nunziotech.koradest.feature.noipa.NoipaUiState
import com.nunziotech.koradest.feature.noipa.R
import com.nunziotech.koradest.feature.noipa.salary.label
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private const val YearDays = 365

@Composable
internal fun AnalysisScreen(
    analysis: NoipaAnalysis,
    state: NoipaUiState,
    onEvent: (NoipaEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var chosen by rememberSaveable { mutableIntStateOf(0) }
    val content: LazyListScope.() -> Unit = when (analysis) {
        NoipaAnalysis.ADVICE -> adviceContent(state)
        NoipaAnalysis.PAY -> payContent(state, chosen) { chosen = it }
        NoipaAnalysis.PAYMENTS -> paymentAnalysis(state, chosen) { chosen = it }
        NoipaAnalysis.SALARY -> salaryAnalysis(state)
        NoipaAnalysis.CONTRACTS -> serviceAnalysis(state)
        NoipaAnalysis.SENIORITY -> ({})
        NoipaAnalysis.FORECAST -> forecastContent(state)
    }
    ScreenScaffold(
        title = stringResource(analysis.title()),
        modifier = modifier,
        onBack = { onEvent(NoipaEvent.AnalysisSelected(null)) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            if (state.syncProgress.isLoadingDocumentsAndHistory) {
                item(key = "analysis-loading") {
                    com.nunziotech.koradest.core.designsystem.rich.SectionLoadingCard(
                        title = stringResource(R.string.noipa_section_loading_title),
                        detail = stringResource(R.string.noipa_section_loading_detail, stringResource(analysis.title())),
                    )
                }
            }
            content()
        }
    }
}

private fun NoipaAnalysis.title(): Int = when (this) {
    NoipaAnalysis.ADVICE -> R.string.noipa_mentor
    NoipaAnalysis.PAY -> R.string.noipa_analysis_pay
    NoipaAnalysis.PAYMENTS -> R.string.noipa_analysis_payments
    NoipaAnalysis.SALARY -> R.string.noipa_analysis_salary
    NoipaAnalysis.CONTRACTS -> R.string.noipa_analysis_contracts
    NoipaAnalysis.SENIORITY -> R.string.noipa_seniority_title
    NoipaAnalysis.FORECAST -> R.string.noipa_fc_title
}

private fun LazyListScope.noData() {
    item(key = "no-data") { Explanation(stringResource(R.string.noipa_analysis_empty)) }
}

private fun adviceContent(state: NoipaUiState): LazyListScope.() -> Unit = {
    val advice = adviceFor(state)
    if (advice.isEmpty()) noData()
    items(advice.size, key = { advice[it].kind.name }) { index ->
        AdviceCard(advice[index], state.amountsHidden, Modifier.appear(index))
    }
    item(key = "disclaimer") { Explanation(stringResource(R.string.noipa_mentor_disclaimer)) }
}

private fun monthName(month: Int): String =
    Month.of(month).getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault()).replaceFirstChar { it.titlecase() }

@Composable
private fun money(cents: Long, hidden: Boolean): String = if (hidden) HiddenAmount else MoneyFormatter.format(cents)

@Composable
private fun ChartCard(title: String, hint: String, content: @Composable () -> Unit) {
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Explanation(hint)
            content()
        }
    }
}

private fun payContent(state: NoipaUiState, chosen: Int, onChosen: (Int) -> Unit): LazyListScope.() -> Unit = {
    val years = NoipaInsights.payYears(state.snapshot.payslips)
    if (years.isEmpty()) {
        noData()
    } else {
        val year = years.firstOrNull { it.year == chosen } ?: years.first()
        val comparison = NoipaInsights.compare(years, year.year)
        item(key = "years") { ChoiceChips(years.map { it.year }, year.year, { it.toString() }, onChosen) }
        item(key = "facts") {
            ChartCard(
                stringResource(R.string.noipa_facts_title, year.year),
                stringResource(R.string.noipa_facts_hint),
            ) {
                LabelValue(stringResource(R.string.noipa_year_total), money(year.totalCents, state.amountsHidden))
                LabelValue(stringResource(R.string.noipa_stat_average), money(year.averageCents, state.amountsHidden))
                year.bestMonth?.let {
                    LabelValue(
                        stringResource(R.string.noipa_best_month, monthName(it)),
                        money(year.months.getValue(it), state.amountsHidden),
                    )
                }
                year.lowestMonth?.let {
                    LabelValue(
                        stringResource(R.string.noipa_lowest_month, monthName(it)),
                        money(year.months.getValue(it), state.amountsHidden),
                    )
                }
            }
        }
        if (comparison != null && !state.amountsHidden) {
            item(key = "comparison") {
                ChartCard(
                    stringResource(R.string.noipa_compare_title, year.year, year.year - 1),
                    stringResource(R.string.noipa_compare_hint, comparison.comparedMonths),
                ) {
                    LabelValue(
                        stringResource(R.string.noipa_difference),
                        (if (comparison.differenceCents > 0L) "+" else "") +
                            MoneyFormatter.format(comparison.differenceCents) + " (" + comparison.percent + "%)",
                    )
                    PairedBars(
                        values = (1..12).map { month ->
                            val before = comparison.previous.months[month] ?: 0L
                            val now = comparison.current.months[month] ?: 0L
                            PairedValue(
                                label = shortMonth(YearMonth.of(year.year, month)).take(1),
                                spoken = stringResource(
                                    R.string.noipa_compare_spoken,
                                    monthName(month),
                                    MoneyFormatter.format(before),
                                    MoneyFormatter.format(now),
                                ),
                                first = before,
                                second = now,
                            )
                        },
                        firstName = (year.year - 1).toString(),
                        secondName = year.year.toString(),
                    )
                }
            }
        }
        if (!state.amountsHidden && year.running.size > 1) {
            item(key = "flow") {
                ChartCard(stringResource(R.string.noipa_flow_title), stringResource(R.string.noipa_flow_hint)) {
                    FlowChart(
                        year.running,
                        stringResource(R.string.noipa_flow_spoken, MoneyFormatter.format(year.totalCents)),
                    )
                    LabelValue(stringResource(R.string.noipa_year_total), MoneyFormatter.format(year.totalCents))
                }
            }
        }
        if (years.size > 1) {
            item(key = "history") {
                ChartCard(stringResource(R.string.noipa_history_title), stringResource(R.string.noipa_history_hint)) {
                    ShareRows(
                        years.map { Triple(it.year.toString() + " · " + it.months.size, it.totalCents, it.totalCents) },
                        state.amountsHidden,
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareRows(rows: List<Triple<String, Long, Long>>, hidden: Boolean) {
    val highest = rows.maxOfOrNull { it.third }?.coerceAtLeast(1L) ?: 1L
    val entrance = entranceProgress(rows.size)
    rows.forEach { (label, cents, weight) ->
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, modifier = Modifier.weight(1f))
                Text(money(cents, hidden), style = MaterialTheme.typography.titleSmall)
            }
            LinearProgressIndicator(
                progress = { (weight.toFloat() / highest).coerceIn(0f, 1f) * entrance },
                modifier = Modifier.fillMaxWidth(),
                drawStopIndicator = {},
            )
        }
    }
}

private fun PaymentKind.label(): Int = when (this) {
    PaymentKind.ORDINARY -> R.string.noipa_kind_ordinary
    PaymentKind.ARREARS -> R.string.noipa_kind_arrears
    PaymentKind.ACCESSORY -> R.string.noipa_kind_accessory
    PaymentKind.SUBSTITUTE -> R.string.noipa_kind_substitute
    PaymentKind.OTHER -> R.string.noipa_kind_other
}

private fun paymentAnalysis(state: NoipaUiState, chosen: Int, onChosen: (Int) -> Unit): LazyListScope.() -> Unit = {
    val payments = state.derived.payments
    if (payments.isEmpty()) {
        noData()
    } else {
        val years = payments.map { it.paidIn.year }.distinct().sortedDescending()
        val year = chosen.takeIf { it in years } ?: years.first()
        val selected = payments.filter { it.paidIn.year == year }
        item(key = "years") { ChoiceChips(years, year, { it.toString() }, onChosen) }
        item(key = "kinds") {
            ChartCard(stringResource(R.string.noipa_kinds_title), stringResource(R.string.noipa_kinds_hint)) {
                val rows = NoipaInsights.paymentKinds(selected).map { (kind, cents) ->
                    Triple(stringResource(kind.label()), cents, cents)
                }
                ShareRows(rows, state.amountsHidden)
            }
        }
        item(key = "by-year") {
            ChartCard(stringResource(R.string.noipa_history_title), stringResource(R.string.noipa_payment_history_hint)) {
                ShareRows(
                    years.map { candidate ->
                        val total = payments.filter { it.paidIn.year == candidate }.sumOf { it.amountCents }
                        Triple(candidate.toString(), total, total)
                    },
                    state.amountsHidden,
                )
            }
        }
        NoipaInsights.usualPayableDay(state.archive.payments)?.let { day ->
            item(key = "usual") {
                ExplainCard(
                    icon = Icons.Filled.Info,
                    accent = Accent.SECONDARY,
                    title = stringResource(R.string.noipa_usual_day_title),
                    message = stringResource(R.string.noipa_usual_day, day),
                    more = stringResource(R.string.noipa_usual_day_more),
                )
            }
        }
    }
}

private fun salaryAnalysis(state: NoipaUiState): LazyListScope.() -> Unit = {
    val salaries = state.archive.salaries.sortedByDescending { it.year }
    val salaryYears = salaries.map { it.year }.toSet()
    val historicalWithholdings = state.archive.records
        .filter { it.kind == com.nunziotech.koradest.core.model.NoipaRecordKind.WITHHOLDINGS }
        .mapNotNull { record ->
            val year = Regex("\\b(19|20)\\d{2}\\b").find(record.title)?.value?.toIntOrNull()
                ?: return@mapNotNull null
            if (year in salaryYears) return@mapNotNull null
            val total = record.fields.sumOf { it.amountCents ?: 0L }
            if (total <= 0L) null else year to total
        }
    val allWithholdingsByYear = (
        salaries.mapNotNull { salary ->
            val total = salary.withholdings.sumOf { it.amountCents }
                .takeIf { it > 0L }
                ?: (salary.grossCents - salary.netCents).coerceAtLeast(0L)
            if (total > 0L) salary.year to total else null
        } + historicalWithholdings
        ).sortedByDescending { it.first }

    if (salaries.isEmpty() && allWithholdingsByYear.isEmpty()) {
        noData()
    } else {
        if (salaries.isNotEmpty()) {
            item(key = "gross") {
                ChartCard(stringResource(R.string.noipa_gross_years), stringResource(R.string.noipa_gross_years_hint)) {
                    ShareRows(salaries.map { Triple(it.year.toString(), it.grossCents, it.grossCents) }, state.amountsHidden)
                }
            }
            item(key = "net") {
                ChartCard(stringResource(R.string.noipa_net_years), stringResource(R.string.noipa_net_years_hint)) {
                    ShareRows(salaries.map { Triple(it.year.toString(), it.netCents, it.netCents) }, state.amountsHidden)
                }
            }
        }
        if (allWithholdingsByYear.isNotEmpty()) {
            item(key = "withholdings-years") {
                ChartCard(
                    stringResource(R.string.noipa_withholdings_years),
                    stringResource(R.string.noipa_withholdings_years_hint),
                ) {
                    ShareRows(
                        allWithholdingsByYear.map { (year, cents) -> Triple(year.toString(), cents, cents) },
                        state.amountsHidden,
                    )
                }
            }
            if (allWithholdingsByYear.size >= 2) {
                val (latestYear, latestCents) = allWithholdingsByYear[0]
                val (prevYear, prevCents) = allWithholdingsByYear[1]
                val delta = latestCents - prevCents
                item(key = "withholdings-compare") {
                    val deltaText = money(kotlin.math.abs(delta), state.amountsHidden)
                    val messageRes = when {
                        delta > 0L -> R.string.noipa_withholdings_compare_up
                        delta < 0L -> R.string.noipa_withholdings_compare_down
                        else -> R.string.noipa_withholdings_compare_same
                    }
                    ExplainCard(
                        icon = Icons.AutoMirrored.Filled.CompareArrows,
                        accent = Accent.SECONDARY,
                        title = stringResource(R.string.noipa_withholdings_compare_title, latestYear.toString(), prevYear.toString()),
                        message = if (delta == 0L) {
                            stringResource(messageRes, latestYear.toString(), prevYear.toString())
                        } else {
                            stringResource(messageRes, latestYear.toString(), deltaText, prevYear.toString())
                        },
                        more = stringResource(R.string.noipa_withholdings_compare_more),
                    )
                }
            }
        }
        val latest = salaries.firstOrNull()
        val withheld = latest?.withholdings?.filter { it.amountCents > 0L }?.sortedByDescending { it.amountCents }.orEmpty()
        if (latest != null && withheld.isNotEmpty()) {
            item(key = "withheld") {
                ChartCard(
                    stringResource(R.string.noipa_where_it_goes, latest.year),
                    stringResource(R.string.noipa_where_it_goes_hint),
                ) {
                    val rows = withheld.map { component ->
                        val percent = if (latest.grossCents > 0L) component.amountCents * 100 / latest.grossCents else 0L
                        Triple(
                            stringResource(component.key.label()) + " · " + percent + "%",
                            component.amountCents,
                            component.amountCents,
                        )
                    }
                    ShareRows(rows, state.amountsHidden)
                }
            }
        }
    }
}

private fun serviceAnalysis(state: NoipaUiState): LazyListScope.() -> Unit = {
    val contracts = state.derived.contracts
    val years = NoipaInsights.serviceYears(contracts, state.today)
    if (years.isEmpty()) {
        noData()
    } else {
        item(key = "total") {
            SummaryCard(
                label = stringResource(R.string.noipa_service_total),
                value = years.sumOf { it.days }.toString(),
                colors = Gradients.Berry,
                icon = Icons.Filled.School,
                supporting = stringResource(R.string.noipa_service_total_hint, contracts.size),
            )
        }
        item(key = "per-year") {
            ChartCard(stringResource(R.string.noipa_service_years), stringResource(R.string.noipa_service_years_hint)) {
                val entrance = entranceProgress(years.size)
                years.sortedByDescending { it.firstYear }.forEach { year ->
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                        LabelValue(
                            "${year.firstYear}/${year.firstYear + 1}",
                            pluralStringResource(R.plurals.noipa_days, year.days, year.days),
                        )
                        LinearProgressIndicator(
                            progress = { (year.days.toFloat() / YearDays).coerceIn(0f, 1f) * entrance },
                            modifier = Modifier.fillMaxWidth(),
                            drawStopIndicator = {},
                        )
                    }
                }
            }
        }
        item(key = "note") {
            ExplainCard(
                icon = Icons.AutoMirrored.Filled.CompareArrows,
                accent = Accent.SECONDARY,
                title = stringResource(R.string.noipa_service_note_title),
                message = stringResource(R.string.noipa_service_note),
                more = stringResource(R.string.noipa_service_note_more),
            )
        }
    }
}
