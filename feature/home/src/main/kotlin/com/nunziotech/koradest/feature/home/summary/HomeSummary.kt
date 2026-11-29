package com.nunziotech.koradest.feature.home.summary

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Paid
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.rich.countingCents
import com.nunziotech.koradest.core.designsystem.rich.entranceProgress
import com.nunziotech.koradest.core.designsystem.rich.monthTitle
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.Credit
import com.nunziotech.koradest.core.domain.calc.DueItem
import com.nunziotech.koradest.core.domain.usecase.Dashboard
import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.feature.home.HomeShortcut
import com.nunziotech.koradest.feature.home.R
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private const val Noon = 12
private const val Evening = 18
private const val FullCircle = 360f
private const val TopAngle = -90f
private const val ValidYearDays = 180

internal fun greetingFor(hour: Int): Int = when {
    hour < Noon -> R.string.home_greeting_morning
    hour < Evening -> R.string.home_greeting_afternoon
    else -> R.string.home_greeting_evening
}

internal fun displayName(raw: String, locale: Locale): String = raw.trim().split(Regex("\\s+"))
    .joinToString(" ") { word -> word.lowercase(locale).replaceFirstChar { it.titlecase(locale) } }

@Composable
internal fun HeroCard(dashboard: Dashboard?, modifier: Modifier = Modifier) {
    val locale = LocalLocale.current.platformLocale
    GradientCard(colors = Gradients.Hero, modifier = modifier.appear(0), watermark = Icons.Filled.Hub) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(
                text = dashboard?.let { stringResource(greetingFor(it.now.hour)) }
                    ?: stringResource(R.string.home_welcome),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = OnGradient,
            )
            if (dashboard != null) {
                if (dashboard.userName.isNotBlank()) {
                    Text(
                        text = displayName(dashboard.userName, locale),
                        style = MaterialTheme.typography.titleLarge,
                        color = OnGradient,
                    )
                }
                val day = dashboard.now.format(DateTimeFormatter.ofPattern("EEEE d MMMM", locale))
                Text(
                    text = day.replaceFirstChar { it.titlecase(locale) },
                    style = MaterialTheme.typography.bodyLarge,
                    color = OnGradient,
                )
            }
        }
    }
}

@Composable
private fun CardHeader(icon: ImageVector, title: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassBadge(icon)
        Text(title, style = MaterialTheme.typography.titleMedium, color = OnGradient)
    }
}

@Composable
private fun Amount(cents: Long) {
    Text(
        text = MoneyFormatter.format(countingCents(cents)),
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        color = OnGradient,
    )
}

@Composable
private fun countdown(days: Int): String = when (days) {
    0 -> stringResource(R.string.home_today)
    1 -> stringResource(R.string.home_tomorrow)
    else -> pluralStringResource(R.plurals.home_in_days, days, days)
}

@Composable
internal fun CreditCard(dashboard: Dashboard, onOpen: (HomeShortcut) -> Unit, modifier: Modifier = Modifier) {
    val next = dashboard.credits.next
    val last = dashboard.credits.last
    val today = dashboard.now.toLocalDate()
    GradientCard(
        colors = Gradients.Ocean,
        modifier = modifier.appear(1),
        watermark = Icons.Filled.Paid,
        onClick = { onOpen(HomeShortcut.NOIPA) },
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            when {
                next != null -> {
                    CardHeader(Icons.Filled.CalendarMonth, stringResource(R.string.home_next_credit))
                    Amount(next.amountCents)
                    CreditWhen(next, today)
                    if (last != null) CreditLast(last)
                }
                last != null -> {
                    CardHeader(Icons.Filled.Paid, stringResource(R.string.home_last_credit))
                    Amount(last.amountCents)
                    Text(creditDay(last), style = MaterialTheme.typography.titleMedium, color = OnGradient)
                    Text(
                        text = stringResource(R.string.home_no_next_credit),
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnGradient,
                    )
                }
                else -> {
                    CardHeader(Icons.Filled.Sync, stringResource(R.string.home_connect_title))
                    Text(
                        text = stringResource(R.string.home_connect_message),
                        style = MaterialTheme.typography.bodyLarge,
                        color = OnGradient,
                    )
                    GlassPill(stringResource(R.string.home_connect_action))
                }
            }
        }
    }
}

@Composable
private fun monthName(month: YearMonth): String =
    month.month.getDisplayName(TextStyle.FULL_STANDALONE, LocalLocale.current.platformLocale)

@Composable
private fun creditDay(credit: Credit): String = credit.date?.let { shortDate(it) } ?: monthTitle(credit.month)

@Composable
private fun CreditWhen(credit: Credit, today: LocalDate) {
    val date = credit.date
    Text(
        text = if (date != null) {
            stringResource(R.string.home_credit_on, shortDate(date))
        } else {
            stringResource(R.string.home_credit_month, monthName(credit.month))
        },
        style = MaterialTheme.typography.titleLarge,
        color = OnGradient,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
        verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
    ) {
        val days = credit.daysFrom(today)
        if (days != null) {
            GlassPill(countdown(days), icon = Icons.Filled.Schedule)
        } else {
            GlassPill(stringResource(R.string.home_date_pending), icon = Icons.Filled.Schedule)
        }
        if (credit.count > 1) {
            GlassPill(pluralStringResource(R.plurals.home_payments, credit.count, credit.count))
        }
    }
}

@Composable
private fun CreditLast(last: Credit) {
    Text(
        text = stringResource(R.string.home_last_credit_line, MoneyFormatter.format(last.amountCents), creditDay(last)),
        style = MaterialTheme.typography.bodyMedium,
        color = OnGradient,
    )
}

@Composable
internal fun BudgetCard(dashboard: Dashboard, onOpen: (HomeShortcut) -> Unit, modifier: Modifier = Modifier) {
    val picture = dashboard.month
    GradientCard(
        colors = if (picture.availableCents < 0L) Gradients.Sunset else Gradients.Emerald,
        modifier = modifier.appear(2),
        watermark = Icons.Filled.AccountBalanceWallet,
        onClick = { onOpen(HomeShortcut.BUDGET) },
    ) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            if (!dashboard.budgetStarted) {
                CardHeader(Icons.Filled.AccountBalanceWallet, stringResource(R.string.home_budget_start_title))
                Text(
                    text = stringResource(R.string.home_budget_start_message),
                    style = MaterialTheme.typography.bodyLarge,
                    color = OnGradient,
                )
                GlassPill(stringResource(R.string.home_budget_start_action))
            } else {
                val month = monthName(picture.month)
                CardHeader(
                    Icons.Filled.AccountBalanceWallet,
                    stringResource(
                        if (picture.availableCents < 0L) R.string.home_missing_in else R.string.home_available_in,
                        month,
                    ),
                )
                Amount(kotlin.math.abs(picture.availableCents))
                if (picture.dailyCents > 0L) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.home_per_day,
                            picture.remainingDays,
                            MoneyFormatter.format(picture.dailyCents),
                            picture.remainingDays,
                        ),
                        style = MaterialTheme.typography.bodyLarge,
                        color = OnGradient,
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    val income = picture.receivedCents + picture.expectedCents
                    GlassPill(stringResource(R.string.home_incomes, MoneyFormatter.format(income)))
                    GlassPill(stringResource(R.string.home_spent, MoneyFormatter.format(picture.spentCents)))
                    if (picture.toPayCents > 0L) {
                        GlassPill(stringResource(R.string.home_to_pay, MoneyFormatter.format(picture.toPayCents)))
                    }
                }
            }
        }
    }
}

@Composable
internal fun DueRow(due: DueItem, today: LocalDate, onOpen: (HomeShortcut) -> Unit, modifier: Modifier = Modifier) {
    val income = due.category.type == MovementType.INCOME
    val overdue = due.date.isBefore(today)
    ListRow(
        icon = Icons.Filled.EventRepeat,
        accent = if (income) Accent.PRIMARY else Accent.TERTIARY,
        title = due.description.ifBlank {
            stringResource(if (income) R.string.home_due_income else R.string.home_due_expense)
        },
        subtitle = stringResource(if (overdue) R.string.home_overdue else R.string.home_due_on, shortDate(due.date)),
        modifier = modifier.appear(3),
        onClick = { onOpen(HomeShortcut.BUDGET) },
        trailing = {
            Text(
                text = (if (income) "+" else "-") + MoneyFormatter.format(due.amountCents),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
    )
}

@Composable
private fun Ring(progress: Float, label: String, modifier: Modifier = Modifier) {
    val entrance = entranceProgress(progress)
    Box(modifier = modifier.size(96.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(96.dp)) {
            val width = 10.dp.toPx()
            val box = Size(size.width - width, size.height - width)
            val corner = Offset(width / 2f, width / 2f)
            drawArc(Color.White.copy(alpha = 0.22f), 0f, FullCircle, false, corner, box, style = Stroke(width))
            drawArc(
                color = Color.White,
                startAngle = TopAngle,
                sweepAngle = FullCircle * progress.coerceIn(0f, 1f) * entrance,
                useCenter = false,
                topLeft = corner,
                size = box,
                style = Stroke(width, cap = StrokeCap.Round),
            )
        }
        Text(label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = OnGradient)
    }
}

@Composable
internal fun ServiceCard(dashboard: Dashboard, onOpen: (HomeShortcut) -> Unit, modifier: Modifier = Modifier) {
    val service = dashboard.service
    val today = dashboard.now.toLocalDate()
    GradientCard(
        colors = Gradients.Violet,
        modifier = modifier.appear(4),
        watermark = Icons.Filled.School,
        onClick = { onOpen(HomeShortcut.CAREER) },
    ) {
        if (service == null) {
            Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                CardHeader(Icons.Filled.School, stringResource(R.string.home_no_service_title))
                Text(
                    text = stringResource(R.string.home_no_service_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnGradient,
                )
                GlassPill(stringResource(R.string.home_no_service_action))
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(Spacing.S),
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Ring(service.daysThisYear.toFloat() / ValidYearDays, service.daysThisYear.toString())
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                ) {
                    Text(
                        text = stringResource(
                            if (service.isRunning(today)) R.string.home_service_running else R.string.home_service_last,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = OnGradient,
                    )
                    Text(
                        text = service.schoolName.ifBlank { stringResource(R.string.home_service_unnamed) },
                        style = MaterialTheme.typography.titleMedium,
                        color = OnGradient,
                    )
                    val details = listOfNotNull(
                        service.schoolCode.takeIf { it.isNotBlank() },
                        service.contract?.let { stringResource(contractLabel(it)) },
                        "${shortDate(service.start)} → ${shortDate(service.end)}",
                    )
                    Text(details.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = OnGradient)
                    Text(
                        text = stringResource(R.string.home_service_days, service.daysThisYear, ValidYearDays),
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnGradient,
                    )
                }
            }
        }
    }
}

private fun contractLabel(contract: ContractType): Int = when (contract) {
    ContractType.PERMANENT -> R.string.home_contract_permanent
    ContractType.FIXED_TERM_UNTIL_31_AUGUST -> R.string.home_contract_august
    ContractType.FIXED_TERM_UNTIL_30_JUNE -> R.string.home_contract_june
    ContractType.SHORT_SUBSTITUTION -> R.string.home_contract_short
}

@Composable
internal fun SickLeaveCard(dashboard: Dashboard, onOpen: (HomeShortcut) -> Unit, modifier: Modifier = Modifier) {
    val sick = dashboard.sickLeave
    val days = pluralStringResource(R.plurals.home_days, sick.daysInWindow, sick.daysInWindow)
    ListRow(
        icon = Icons.Filled.EventBusy,
        accent = Accent.SECONDARY,
        title = stringResource(R.string.home_sick),
        subtitle = if (sick.tiersApplicable) {
            pluralStringResource(R.plurals.home_days_left, sick.daysRemaining, sick.daysRemaining)
        } else {
            stringResource(R.string.home_sick_not_applicable)
        },
        modifier = modifier.appear(5),
        onClick = { onOpen(HomeShortcut.CAREER) },
        trailing = { Text(days, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
    )
}
