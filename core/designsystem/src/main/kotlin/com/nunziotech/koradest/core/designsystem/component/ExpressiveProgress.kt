package com.nunziotech.koradest.core.designsystem.component

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LoadingIndicatorDefaults
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveLoading(modifier: Modifier = Modifier, color: Color = Color.Unspecified) {
    LoadingIndicator(modifier = modifier, color = color.takeOrElse { LoadingIndicatorDefaults.indicatorColor })
}

@Composable
fun ExpressiveLinearProgress(
    modifier: Modifier = Modifier,
    progress: (() -> Float)? = null,
    color: Color = Color.Unspecified,
    trackColor: Color = Color.Unspecified,
    wavy: Boolean = true,
) {
    val indicator = color.takeOrElse { WavyProgressIndicatorDefaults.indicatorColor }
    val track = trackColor.takeOrElse { WavyProgressIndicatorDefaults.trackColor }
    if (!wavy) {
        if (progress == null) {
            LinearProgressIndicator(modifier = modifier, color = indicator, trackColor = track)
        } else {
            LinearProgressIndicator(progress = progress, modifier = modifier, color = indicator, trackColor = track, drawStopIndicator = {})
        }
    } else if (progress == null) {
        LinearWavyProgressIndicator(modifier = modifier, color = indicator, trackColor = track)
    } else {
        LinearWavyProgressIndicator(progress = progress, modifier = modifier, color = indicator, trackColor = track)
    }
}
