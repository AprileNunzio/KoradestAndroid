package com.nunziotech.koradest.feature.noipa.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.feature.noipa.R
import java.time.LocalDate

@Composable
internal fun creditLabel(date: LocalDate, today: LocalDate): String = stringResource(
    if (date.isAfter(today)) R.string.noipa_credit_expected else R.string.noipa_credit_date,
    shortDate(date),
)
