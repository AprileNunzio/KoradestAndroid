package com.nunziotech.koradest.feature.noipa.ui

import com.nunziotech.koradest.feature.noipa.Guides
import com.nunziotech.koradest.feature.noipa.seniority.SeniorityCard
import com.nunziotech.koradest.core.designsystem.rich.GuideCard
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.component.LoadingState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Bar
import com.nunziotech.koradest.core.designsystem.rich.BarChart
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.designsystem.rich.IconBadge
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.Pill
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.rich.countingCents
import com.nunziotech.koradest.core.designsystem.rich.entranceProgress
import com.nunziotech.koradest.core.designsystem.rich.monthTitle
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.rich.shortMonth
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.AdviceKind
import com.nunziotech.koradest.core.domain.calc.SchoolContract
import com.nunziotech.koradest.core.domain.calc.SchoolRecords
import com.nunziotech.koradest.core.domain.repository.SessionState
import com.nunziotech.koradest.feature.noipa.LoginProvider
import com.nunziotech.koradest.feature.noipa.NoipaAnalysis
import com.nunziotech.koradest.feature.noipa.NoipaEvent
import com.nunziotech.koradest.feature.noipa.NoipaSection
import com.nunziotech.koradest.feature.noipa.NoipaTab
import com.nunziotech.koradest.feature.noipa.NoipaUiState
import com.nunziotech.koradest.feature.noipa.R
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import kotlin.math.abs

private const val ChartMonths = 12

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoipaHome(state: NoipaUiState, snackbar: SnackbarHostState, onEvent: (NoipaEvent) -> Unit) {
    ScreenScaffold(
        title = stringResource(R.string.noipa_title),
        snackbarHostState = snackbar,
        actions = {
            if (state.hasData) {
                IconButton(onClick = { onEvent(NoipaEvent.AmountsToggled) }) {
                    Icon(
                        imageVector = if (state.amountsHidden) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = stringResource(
                            if (state.amountsHidden) R.string.noipa_show_amounts else R.string.noipa_hide_amounts,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        if (state.loading) {
            LoadingState(Modifier.padding(padding))
        } else {
            PullToRefreshBox(
                isRefreshing = state.busy,
                onRefresh = { onEvent(NoipaEvent.RefreshClicked) },
                modifier = Modifier.padding(padding).fillMaxSize(),
            ) {
                if (state.hasData) Dashboard(state, onEvent) else Welcome(state, onEvent)
            }
        }
    }
}

@Composable
private fun Dashboard(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit) {
    val saved = rememberSaveableStateHolder()
    BackHandler(enabled = state.tab != NoipaTab.TODAY) { onEvent(NoipaEvent.TabSelected(NoipaTab.TODAY)) }
    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = state.tab.ordinal) {
            NoipaTab.entries.forEach { tab ->
                Tab(
                    selected = tab == state.tab,
                    onClick = { onEvent(NoipaEvent.TabSelected(tab)) },
                    text = { Text(stringResource(tab.label()), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }
        if (state.busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        AnimatedContent(
            targetState = state.tab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            modifier = Modifier.weight(1f),
            label = "noipa-tab",
        ) { tab ->
            saved.SaveableStateProvider(tab.name) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(Spacing.S),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    if (tab == NoipaTab.TODAY) {
                        item(key = "sync") { SyncCard(state, onEvent) }
                    }
                    item(key = "guide") {
                        GuideCard(
                            when (tab) {
                                NoipaTab.TODAY -> Guides.TODAY
                                NoipaTab.PAY -> Guides.PAY
                                NoipaTab.DOCUMENTS -> Guides.DOCUMENTS
                                NoipaTab.PROFILE -> Guides.PROFILE
                            },
                        )
                    }
                    when (tab) {
                        NoipaTab.TODAY -> todayPage(state, onEvent)
                        NoipaTab.PAY -> payPage(state, onEvent)
                        NoipaTab.DOCUMENTS -> sectionTiles(
                            listOf(NoipaSection.CERTIFICATES, NoipaSection.CONTRACTS, NoipaSection.SEVERANCE),
                            state,
                            onEvent,
                        )
                        NoipaTab.PROFILE -> personalContent(state, onEvent)()
                    }
                }
            }
        }
    }
}


private fun NoipaTab.label(): Int = when (this) {
    NoipaTab.TODAY -> R.string.noipa_tab_today
    NoipaTab.PAY -> R.string.noipa_tab_pay
    NoipaTab.DOCUMENTS -> R.string.noipa_tab_documents
    NoipaTab.PROFILE -> R.string.noipa_tab_profile
}

private fun LazyListScope.todayPage(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit) {
    item(key = "hero") { Hero(state, onEvent) }
    item(key = "seniority") {
        SeniorityCard(onClick = { onEvent(NoipaEvent.AnalysisSelected(NoipaAnalysis.SENIORITY)) })
    }
    val details = state.archive.payments.associateBy { it.reference }
    val next = SchoolRecords.payments(state.archive.school)
        .filter { it.isUpcoming(state.today, details[it.reference]) }
        .minByOrNull { it.paidIn }
    if (next != null) {
        item(key = "next-payment") {
            UpcomingPaymentCard(next, details[next.reference], state.today, state.amountsHidden, Modifier.appear(1)) {
                onEvent(NoipaEvent.PaymentSelected(next.reference))
            }
        }
    }
    val active = SchoolRecords.contracts(state.archive.school).firstOrNull { it.isActive(state.today) }
    if (active != null) {
        item(key = "contract") { CurrentContract(active, state.today) { onEvent(NoipaEvent.SectionSelected(NoipaSection.CONTRACTS)) } }
    }
    state.snapshot.certificates.maxByOrNull { it.taxYear }?.let { certificate ->
        item(key = "certificate") {
            ListRow(
                icon = Icons.Filled.Description,
                accent = Accent.TERTIARY,
                title = stringResource(R.string.noipa_cu_title, certificate.taxYear),
                subtitle = stringResource(R.string.noipa_open_certificate),
                modifier = Modifier.appear(2),
                onClick = { onEvent(NoipaEvent.CertificateSelected(certificate.id)) },
            ) { Icon(Icons.Filled.ChevronRight, contentDescription = null) }
        }
    }
    val advice = adviceFor(state).filterNot { it.kind == AdviceKind.NEXT_PAYMENT }
    if (advice.isNotEmpty()) {
        item(key = "mentor") {
            MentorHeader(advice.size, Modifier.appear(3)) { onEvent(NoipaEvent.AnalysisSelected(NoipaAnalysis.ADVICE)) }
        }
        item(key = "top-advice") { AdviceCard(advice.first(), state.amountsHidden, Modifier.appear(4)) }
    }
}

@Composable
private fun CurrentContract(contract: SchoolContract, today: LocalDate, onClick: () -> Unit) {
    val total = ChronoUnit.DAYS.between(contract.start, contract.end) + 1
    val elapsed = ChronoUnit.DAYS.between(contract.start, today) + 1
    val entrance = entranceProgress(contract.start)
    SurfaceCard(modifier = Modifier.appear(1), onClick = onClick) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(Icons.Filled.School, Accent.SECONDARY)
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.noipa_current_contract), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = stringResource(R.string.noipa_period, shortDate(contract.start), shortDate(contract.end)),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Icon(Icons.Filled.ChevronRight, contentDescription = null)
            }
            LinearProgressIndicator(
                progress = { (elapsed.toFloat() / total).coerceIn(0f, 1f) * entrance },
                modifier = Modifier.fillMaxWidth().height(10.dp),
                drawStopIndicator = {},
            )
            Text(
                text = stringResource(R.string.noipa_days_left, (total - elapsed).toInt()),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

private fun LazyListScope.payPage(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit) {
    sectionTiles(listOf(NoipaSection.PAYSLIPS, NoipaSection.PAYMENTS, NoipaSection.SALARY), state, onEvent)
    if (state.snapshot.payslips.any { it.netCents > 0L }) {
        item(key = "analysis") { AnalysisButton { onEvent(NoipaEvent.AnalysisSelected(NoipaAnalysis.PAY)) } }
        item(key = "stats") { QuickStats(state) }
        if (!state.amountsHidden) item(key = "trend") { Trend(state) }
    }
}

private fun LazyListScope.sectionTiles(sections: List<NoipaSection>, state: NoipaUiState, onEvent: (NoipaEvent) -> Unit) {
    items(sections.size, key = { sections[it].name }) { index ->
        val section = sections[index]
        SectionTile(section, count(section, state), Modifier.appear(index)) {
            onEvent(NoipaEvent.SectionSelected(section))
        }
    }
}

@Composable
private fun Hero(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit) {
    val paid = remember(state.snapshot.payslips) { state.snapshot.payslips.filter { it.netCents > 0L } }
    val latest = paid.firstOrNull()
    val difference = remember(paid) {
        val months = paid.groupBy { it.referenceMonth }.toSortedMap().values.map { entries -> entries.sumOf { it.netCents } }
        if (months.size < 2) null else months[months.lastIndex] - months[months.lastIndex - 1]
    }
    GradientCard(
        colors = Gradients.Hero,
        modifier = Modifier.appear(0),
        watermark = Icons.Filled.AccountBalanceWallet,
        onClick = latest?.let { { onEvent(NoipaEvent.PayslipSelected(it.id)) } },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            val name = state.snapshot.profile?.displayName.orEmpty()
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassBadge(Icons.Filled.AccountBalanceWallet)
                Column {
                    Text(
                        text = if (name.isBlank()) stringResource(R.string.noipa_hello)
                        else stringResource(R.string.noipa_hello_name, name),
                        style = MaterialTheme.typography.titleMedium,
                        color = OnGradient,
                    )
                    if (latest != null) {
                        Text(
                            text = stringResource(R.string.noipa_latest_salary, monthTitle(latest.referenceMonth)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnGradient,
                        )
                    }
                }
            }
            if (latest != null) {
                val shown = countingCents(latest.netCents)
                Text(
                    text = if (state.amountsHidden) HiddenAmount else MoneyFormatter.format(shown),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = OnGradient,
                )
                if (difference != null && difference != 0L && !state.amountsHidden) {
                    GlassPill(
                        text = stringResource(
                            if (difference > 0L) R.string.noipa_more_than_before else R.string.noipa_less_than_before,
                            MoneyFormatter.format(abs(difference)),
                        ),
                        icon = if (difference > 0L) Icons.AutoMirrored.Filled.TrendingUp
                        else Icons.AutoMirrored.Filled.TrendingDown,
                    )
                }
            }
            val credit = latest?.let {
                SchoolRecords.creditDates(SchoolRecords.payments(state.archive.school), state.archive.payments)[
                    it.referenceMonth to it.netCents,
                ]
            }
            if (credit != null) {
                GlassPill(creditLabel(credit, state.today), icon = Icons.Filled.CalendarMonth)
            }
            if (latest != null) {
                Text(
                    text = stringResource(R.string.noipa_tap_to_open),
                    style = MaterialTheme.typography.labelLarge,
                    color = OnGradient,
                )
            }
        }
    }
}

@Composable
private fun QuickStats(state: NoipaUiState) {
    val paid = state.snapshot.payslips.filter { it.netCents > 0L }
    val year = paid.maxOfOrNull { it.referenceMonth.year } ?: return
    val ofYear = paid.filter { it.referenceMonth.year == year }
    val total = ofYear.sumOf { it.netCents }
    val average = total / ofYear.map { it.referenceMonth }.distinct().size.coerceAtLeast(1)
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        StatCard(
            icon = Icons.Filled.Savings,
            accent = Accent.PRIMARY,
            label = stringResource(R.string.noipa_stat_year, year),
            value = if (state.amountsHidden) HiddenAmount else MoneyFormatter.format(countingCents(total)),
            modifier = Modifier.weight(1f).fillMaxHeight().appear(1),
        )
        StatCard(
            icon = Icons.Filled.CalendarMonth,
            accent = Accent.TERTIARY,
            label = stringResource(R.string.noipa_stat_average),
            value = if (state.amountsHidden) HiddenAmount else MoneyFormatter.format(countingCents(average)),
            modifier = Modifier.weight(1f).fillMaxHeight().appear(2),
        )
    }
}

@Composable
private fun StatCard(icon: ImageVector, accent: Accent, label: String, value: String, modifier: Modifier = Modifier) {
    SurfaceCard(modifier = modifier) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            IconBadge(icon, accent)
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SyncCard(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit) {
    val connected = state.session is SessionState.Active
    val synced = state.archive.syncedAt?.let {
        DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)
            .withZone(ZoneId.systemDefault())
            .format(it)
    }
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.S)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(if (state.busy) R.string.noipa_syncing else R.string.noipa_saved_on_phone),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = if (synced != null) stringResource(R.string.noipa_last_sync, synced)
                        else stringResource(R.string.noipa_never_synced),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                FilledTonalButton(
                    onClick = { onEvent(NoipaEvent.RefreshClicked) },
                    enabled = !state.busy,
                    modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget),
                ) {
                    Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs).size(18.dp))
                    Text(stringResource(R.string.noipa_update))
                }
            }
            if (state.busy) {
                Text(stringResource(R.string.noipa_sync_wait), style = MaterialTheme.typography.bodySmall)
            }
            if (connected && !state.busy) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Pill(stringResource(R.string.noipa_session_active), Accent.SECONDARY)
                }
            }
        }
    }
}

@Composable
private fun Trend(state: NoipaUiState) {
    val bars = remember(state.snapshot.payslips) {
        state.snapshot.payslips
            .filter { it.netCents > 0L }
            .groupBy { it.referenceMonth }
            .toSortedMap()
            .entries.toList()
            .takeLast(ChartMonths)
            .map { (month, entries) -> month to entries.sumOf { it.netCents } }
    }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val current = bars.firstOrNull { it.first.toString() == selected } ?: bars.lastOrNull() ?: return
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Text(stringResource(R.string.noipa_trend), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(R.string.noipa_trend_value, monthTitle(current.first), MoneyFormatter.format(current.second)),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            BarChart(
                bars = bars.map { (month, cents) ->
                    Bar(
                        key = month.toString(),
                        label = shortMonth(month),
                        spoken = stringResource(R.string.noipa_trend_value, monthTitle(month), MoneyFormatter.format(cents)),
                        value = cents,
                    )
                },
                selectedKey = current.first.toString(),
                onSelected = { selected = it },
            )
        }
    }
}

@Composable
private fun SectionTile(section: NoipaSection, count: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val style = section.style()
    GradientCard(colors = style.gradient, modifier = modifier, watermark = style.icon, onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            horizontalArrangement = Arrangement.spacedBy(Spacing.M),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassBadge(style.icon)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                Text(
                    text = stringResource(style.title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = OnGradient,
                )
                Text(
                    text = stringResource(style.description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnGradient,
                )
            }
            if (count > 0) GlassPill(count.toString())
        }
    }
}

private fun count(section: NoipaSection, state: NoipaUiState): Int = when (section) {
    NoipaSection.PAYSLIPS -> state.snapshot.payslips.size
    NoipaSection.PAYMENTS -> SchoolRecords.payments(state.archive.school).size
    NoipaSection.SALARY -> state.archive.salaries.size
    NoipaSection.CERTIFICATES -> state.snapshot.certificates.size
    NoipaSection.CONTRACTS -> SchoolRecords.contracts(state.archive.school).size
    NoipaSection.SEVERANCE -> SchoolRecords.severance(state.archive.school).size
    NoipaSection.PERSONAL -> 0
}

@Composable
private fun Welcome(state: NoipaUiState, onEvent: (NoipaEvent) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(1),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.L),
        verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
    ) {
        item(key = "icon") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                IconBadge(Icons.Filled.CloudDownload, Accent.PRIMARY, Modifier.size(88.dp))
                Text(
                    text = stringResource(R.string.noipa_welcome_title),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Text(stringResource(R.string.noipa_empty_message), style = MaterialTheme.typography.bodyLarge)
            }
        }
        item(key = "buttons") {
            if (state.busy) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    CircularProgressIndicator()
                    Text(stringResource(R.string.noipa_sync_wait), modifier = Modifier.padding(top = Spacing.S))
                }
            } else if (state.session is SessionState.Active) {
                Button(
                    onClick = { onEvent(NoipaEvent.RefreshClicked) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(stringResource(R.string.noipa_update)) }
            } else {
                LoginButtons { onEvent(NoipaEvent.LoginClicked(it)) }
            }
        }
    }
}

@Composable
private fun LoginButtons(onSelected: (LoginProvider) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.S)) {
        Button(
            onClick = { onSelected(LoginProvider.SPID) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Icon(Icons.Filled.Fingerprint, contentDescription = null, modifier = Modifier.padding(end = ButtonDefaults.IconSpacing))
            Text(stringResource(R.string.noipa_sign_in_spid))
        }
        OutlinedButton(
            onClick = { onSelected(LoginProvider.CIE) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) { Text(stringResource(R.string.noipa_sign_in_cie)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LoginChooserSheet(onSelected: (LoginProvider) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.L).padding(bottom = Spacing.Xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Text(
                text = stringResource(R.string.noipa_chooser_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(R.string.noipa_chooser_message), style = MaterialTheme.typography.bodyLarge)
            LoginButtons(onSelected)
        }
    }
}
