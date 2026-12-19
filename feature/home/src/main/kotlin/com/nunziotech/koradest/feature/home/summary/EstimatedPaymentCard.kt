package com.nunziotech.koradest.feature.home.summary

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Insights
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.designsystem.rich.monthTitle
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.domain.calc.ForecastReason
import com.nunziotech.koradest.core.domain.calc.NextPaymentForecast
import com.nunziotech.koradest.feature.home.R
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
internal fun EstimatedPaymentBigCard(
    forecast: NextPaymentForecast,
    today: LocalDate,
    amountsHidden: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillCardHeight: Boolean = false,
) {
    val amount = if (amountsHidden) HiddenAmount else MoneyFormatter.format(forecast.expectedNetCents)
    val range = if (amountsHidden) {
        HiddenAmount
    } else {
        MoneyFormatter.format(forecast.minNetCents) + " – " + MoneyFormatter.format(forecast.maxNetCents)
    }
    val whenText = forecast.expectedDate?.let { date ->
        val days = ChronoUnit.DAYS.between(today, date).toInt()
        if (days > 0) {
            pluralStringResource(R.plurals.home_card_next_payment_days, days, days, shortDate(date))
        } else {
            stringResource(R.string.home_card_next_payment_date, shortDate(date))
        }
    } ?: stringResource(R.string.home_card_estimate_month, monthTitle(forecast.month))
    val reason = stringResource(reasonRes(forecast.reason))
    val accuracy = forecast.typicalErrorPercent?.let { stringResource(R.string.home_card_estimate_accuracy, it) }
    HomeBigFeatureCard(
        title = stringResource(R.string.home_card_estimate_title),
        badgeText = stringResource(R.string.home_card_estimate_badge, forecast.probabilityPercent),
        headline = stringResource(R.string.home_card_estimate_headline, amount),
        detail = listOfNotNull(stringResource(R.string.home_card_estimate_detail, whenText, range), reason, accuracy)
            .joinToString(" · "),
        actionLabel = stringResource(R.string.home_card_estimate_action),
        icon = Icons.Filled.Insights,
        colors = Gradients.Slate,
        index = 1,
        onClick = onClick,
        fillCardHeight = fillCardHeight,
        modifier = modifier,
        help = homeHelp(R.string.home_help_estimate_title, R.string.home_help_estimate_body, R.string.home_help_estimate_why),
    )
}

private fun reasonRes(reason: ForecastReason): Int = when (reason) {
    ForecastReason.STABLE -> R.string.home_card_estimate_reason_stable
    ForecastReason.VARIABLE -> R.string.home_card_estimate_reason_variable
    ForecastReason.FEW_DATA -> R.string.home_card_estimate_reason_few
    ForecastReason.GAPS -> R.string.home_card_estimate_reason_gaps
    ForecastReason.EXTRAS_EXCLUDED -> R.string.home_card_estimate_reason_extras
    ForecastReason.ABSENCES -> R.string.home_card_estimate_reason_absences
}
