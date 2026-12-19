package com.nunziotech.koradest.core.designsystem.help

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.R
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.Pill

enum class Certainty { CONFIRMED, FORECAST, MISSING }

@Composable
fun CertaintyChip(certainty: Certainty, modifier: Modifier = Modifier) {
    val (text, accent) = when (certainty) {
        Certainty.CONFIRMED -> stringResource(R.string.ds_certainty_confirmed) to Accent.PRIMARY
        Certainty.FORECAST -> stringResource(R.string.ds_certainty_forecast) to Accent.SECONDARY
        Certainty.MISSING -> stringResource(R.string.ds_certainty_missing) to Accent.TERTIARY
    }
    Pill(text = text, accent = accent, modifier = modifier)
}
