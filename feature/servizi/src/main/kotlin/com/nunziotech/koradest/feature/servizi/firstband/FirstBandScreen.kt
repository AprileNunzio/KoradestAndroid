package com.nunziotech.koradest.feature.servizi.firstband

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LooksOne
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.EmptyState
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.feature.servizi.R

@Composable
fun FirstBandRoute(
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    ScreenScaffold(
        title = stringResource(R.string.first_band_title),
        modifier = modifier,
        onBack = onBack,
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            EmptyState(
                icon = Icons.Filled.LooksOne,
                title = stringResource(R.string.first_band_unavailable_title),
                message = stringResource(R.string.servizi_first_band_note),
            )
        }
    }
}
