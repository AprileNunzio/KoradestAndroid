package com.nunziotech.koradest.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.NoipaSyncProgress
import com.nunziotech.koradest.core.model.NoipaSyncStage

/**
 * Barra discreta in cima all'app visibile solo durante la sincronizzazione NoiPA in background,
 * per mostrare in tempo reale l'avanzamento mentre l'utente naviga liberamente.
 */
@Composable
internal fun NoipaLiveSyncBar(
    progress: NoipaSyncProgress,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(visible = progress.active, modifier = modifier) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = Spacing.M, vertical = Spacing.Xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(stageLabelRes(progress.stage)),
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${progress.completedSteps}/${progress.totalSteps}",
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                LinearProgressIndicator(
                    progress = { progress.fraction },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private fun stageLabelRes(stage: NoipaSyncStage): Int = when (stage) {
    NoipaSyncStage.IDLE -> R.string.sync_bar_generic
    NoipaSyncStage.PROFILE_AND_PAYSLIPS -> R.string.sync_bar_profile_payslips
    NoipaSyncStage.RECENT_CONTRACTS_AND_PAYMENTS -> R.string.sync_bar_contracts
    NoipaSyncStage.PAYMENT_DETAILS -> R.string.sync_bar_payments
    NoipaSyncStage.DOCUMENTS_AND_SALARY -> R.string.sync_bar_documents
    NoipaSyncStage.ARCHIVE_HISTORY -> R.string.sync_bar_history
}
