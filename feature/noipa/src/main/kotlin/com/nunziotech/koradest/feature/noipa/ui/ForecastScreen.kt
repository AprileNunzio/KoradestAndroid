package com.nunziotech.koradest.feature.noipa.ui

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.shortMonth
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.calc.AdjustmentForecast
import com.nunziotech.koradest.core.domain.calc.AdjustmentForecaster
import com.nunziotech.koradest.core.domain.calc.EconomicPositionTracker
import com.nunziotech.koradest.core.domain.calc.ForecastConfidence
import com.nunziotech.koradest.core.domain.calc.ForecastReason
import com.nunziotech.koradest.core.domain.calc.GrossNetCalculator
import com.nunziotech.koradest.core.domain.calc.NextPaymentForecast
import com.nunziotech.koradest.core.domain.calc.NextPaymentForecaster
import com.nunziotech.koradest.core.domain.calc.ServicePeriod
import com.nunziotech.koradest.feature.noipa.NoipaUiState
import com.nunziotech.koradest.feature.noipa.R
import java.math.BigDecimal

internal fun forecastContent(state: NoipaUiState): LazyListScope.() -> Unit = {
    val payslips = state.snapshot.payslips
    val year = state.today.year
    val adjustment = AdjustmentForecaster.forecast(year, payslips)
    val nextPayment = NextPaymentForecaster.forecast(payslips, state.today, state.absenceDeductionCents)
    val position = EconomicPositionTracker.detect(payslips)
    val periods = state.derived.contracts.map { ServicePeriod(it.start, it.end) }
    if (adjustment == null && nextPayment == null && position == null) {
        item(key = "forecast-empty") { Explanation(stringResource(R.string.noipa_analysis_empty)) }
    }
    adjustment?.let { item(key = "forecast-adjustment") { AdjustmentCard(it, state.amountsHidden) } }
    nextPayment?.let { item(key = "forecast-next") { NextPaymentCard(it, state.amountsHidden) } }
    adjustment?.let {
        item(key = "forecast-calculator") { GrossNetCard(it, year, state.amountsHidden) }
        item(key = "forecast-half") { HalfNetCard(it, year, state.amountsHidden) }
    }
    item(key = "forecast-position") { PositionCard(position?.monthlyCents, periods, state) }
    item(key = "forecast-disclaimer") { Explanation(stringResource(R.string.noipa_fc_disclaimer)) }
}

@Composable
private fun amount(cents: Long, hidden: Boolean): String = if (hidden) HiddenAmount else MoneyFormatter.format(cents)

@Composable
private fun ForecastCard(title: String, hint: String, content: @Composable () -> Unit) {
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Explanation(hint)
            content()
        }
    }
}

@Composable
private fun AdjustmentCard(forecast: AdjustmentForecast, hidden: Boolean) {
    val confidence = when (forecast.confidence) {
        ForecastConfidence.HIGH -> R.string.noipa_fc_confidence_high
        ForecastConfidence.MEDIUM -> R.string.noipa_fc_confidence_medium
        ForecastConfidence.LOW -> R.string.noipa_fc_confidence_low
    }
    ForecastCard(
        stringResource(R.string.noipa_fc_adjustment_title, forecast.year),
        stringResource(R.string.noipa_fc_adjustment_hint),
    ) {
        LabelValue(stringResource(R.string.noipa_fc_projected_gross), amount(forecast.projectedGrossCents, hidden))
        LabelValue(stringResource(R.string.noipa_fc_expected_tax), amount(forecast.expectedIrpefCents, hidden))
        LabelValue(stringResource(R.string.noipa_fc_withheld), amount(forecast.projectedWithheldCents, hidden))
        val label = if (forecast.adjustmentCents >= 0L) R.string.noipa_fc_to_pay else R.string.noipa_fc_to_receive
        LabelValue(stringResource(label), amount(kotlin.math.abs(forecast.adjustmentCents), hidden))
        LabelValue(stringResource(R.string.noipa_fc_confidence), stringResource(confidence))
    }
}

@Composable
private fun NextPaymentCard(forecast: NextPaymentForecast, hidden: Boolean) {
    ForecastCard(
        stringResource(R.string.noipa_fc_next_title),
        stringResource(R.string.noipa_fc_next_hint),
    ) {
        LabelValue(stringResource(R.string.noipa_fc_next_month), shortMonth(forecast.month))
        LabelValue(stringResource(R.string.noipa_fc_next_net), amount(forecast.expectedNetCents, hidden))
        LabelValue(
            stringResource(R.string.noipa_fc_next_range),
            amount(forecast.minNetCents, hidden) + " – " + amount(forecast.maxNetCents, hidden),
        )
        if (forecast.absenceDeductionCents > 0L) {
            LabelValue(stringResource(R.string.noipa_fc_next_absences), "-" + amount(forecast.absenceDeductionCents, hidden))
        }
        LabelValue(stringResource(R.string.noipa_fc_probability), "${forecast.probabilityPercent}%")
        Explanation(stringResource(forecastReasonRes(forecast.reason)))
        forecast.typicalErrorPercent?.let {
            LabelValue(stringResource(R.string.noipa_fc_typical_error), "$it%")
        }
        ExpressiveLinearProgress(
            progress = { forecast.probabilityPercent / 100f },
            modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun GrossNetCard(forecast: AdjustmentForecast, year: Int, hidden: Boolean) {
    var input by rememberSaveable { mutableStateOf("") }
    val extraCents = remember(input) { parseCents(input) }
    ForecastCard(
        stringResource(R.string.noipa_fc_calc_title),
        stringResource(R.string.noipa_fc_calc_hint),
    ) {
        OutlinedTextField(
            value = input,
            onValueChange = { input = it.filter { c -> c.isDigit() || c == ',' || c == '.' }.take(MaxInput) },
            label = { Text(stringResource(R.string.noipa_fc_calc_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
        )
        if (extraCents != null && extraCents > 0L) {
            val net = GrossNetCalculator.extraNetCents(forecast.projectedGrossCents, extraCents * MonthsInYear, year)
            LabelValue(stringResource(R.string.noipa_fc_calc_gross_year), amount(extraCents * MonthsInYear, hidden))
            LabelValue(stringResource(R.string.noipa_fc_calc_net_year), amount(net, hidden))
            LabelValue(stringResource(R.string.noipa_fc_calc_net_month), amount(net / MonthsInYear, hidden))
        }
    }
}

@Composable
private fun HalfNetCard(forecast: AdjustmentForecast, year: Int, hidden: Boolean) {
    var open by rememberSaveable { mutableStateOf(false) }
    ForecastCard(
        stringResource(R.string.noipa_fc_half_title),
        stringResource(R.string.noipa_fc_half_hint),
    ) {
        ExpressiveTextButton(onClick = { open = !open }, modifier = Modifier.heightIn(min = Dimensions.MinTouchTarget)) {
            Text(stringResource(if (open) R.string.noipa_fc_half_hide else R.string.noipa_fc_half_show))
        }
        if (open) {
            val parts = GrossNetCalculator.annual(forecast.projectedGrossCents, year)
            LabelValue(stringResource(R.string.noipa_fc_projected_gross), amount(parts.grossCents, hidden))
            LabelValue(stringResource(R.string.noipa_fc_half_social), amount(parts.socialCents, hidden))
            LabelValue(stringResource(R.string.noipa_fc_expected_tax), amount(parts.irpefCents, hidden))
            LabelValue(stringResource(R.string.noipa_fc_half_net), amount(parts.netCents, hidden))
        }
    }
}

@Composable
private fun PositionCard(monthlyCents: Long?, periods: List<ServicePeriod>, state: NoipaUiState) {
    val eligibility = EconomicPositionTracker.eligibility(periods, state.today)
    ForecastCard(
        stringResource(R.string.noipa_fc_position_title),
        stringResource(R.string.noipa_fc_position_hint),
    ) {
        monthlyCents?.let {
            LabelValue(stringResource(R.string.noipa_fc_position_amount), amount(it, state.amountsHidden))
        }
        ExpressiveLinearProgress(
            progress = { eligibility.monthsServed.coerceAtMost(eligibility.monthsRequired).toFloat() / eligibility.monthsRequired },
            modifier = Modifier.fillMaxWidth())
        if (eligibility.eligible) {
            Text(stringResource(R.string.noipa_fc_position_ok), style = MaterialTheme.typography.bodyLarge)
        } else {
            Text(
                pluralStringResource(
                    R.plurals.noipa_fc_position_missing,
                    eligibility.monthsMissing,
                    eligibility.monthsMissing,
                ),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

private fun parseCents(raw: String): Long? =
    raw.replace(',', '.').toBigDecimalOrNull()
        ?.multiply(BigDecimal(CentsPerEuro))
        ?.toLong()

private const val MonthsInYear = 12L
private const val CentsPerEuro = 100
private const val MaxInput = 9

private fun forecastReasonRes(reason: ForecastReason): Int = when (reason) {
    ForecastReason.STABLE -> R.string.noipa_fc_reason_stable
    ForecastReason.VARIABLE -> R.string.noipa_fc_reason_variable
    ForecastReason.FEW_DATA -> R.string.noipa_fc_reason_few
    ForecastReason.GAPS -> R.string.noipa_fc_reason_gaps
    ForecastReason.EXTRAS_EXCLUDED -> R.string.noipa_fc_reason_extras
    ForecastReason.ABSENCES -> R.string.noipa_fc_reason_absences
}
