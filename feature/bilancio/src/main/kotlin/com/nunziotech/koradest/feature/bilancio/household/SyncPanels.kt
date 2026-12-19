package com.nunziotech.koradest.feature.bilancio.household

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveSwitch
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.ResponsiveRowOrColumn
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale
import com.nunziotech.koradest.core.domain.calc.ConflictResolution
import com.nunziotech.koradest.core.model.SyncConflict
import com.nunziotech.koradest.feature.bilancio.BudgetEvent
import com.nunziotech.koradest.feature.bilancio.BudgetUiState
import com.nunziotech.koradest.feature.bilancio.R
import com.nunziotech.koradest.feature.bilancio.ui.money

@Composable
internal fun ConflictsSection(
    conflicts: List<SyncConflict>,
    hidden: Boolean,
    onEvent: (BudgetEvent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        GroupTitle(stringResource(R.string.sync_conflicts_title), Modifier.semantics { heading() })
        Explanation(stringResource(R.string.sync_conflicts_explain))
        conflicts.forEach { conflict ->
            SurfaceCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(Spacing.S),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    Text(
                        text = "${shortDate(conflict.localEntry.date)} · ${conflict.remotePeerName}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.sync_conflict_local), style = MaterialTheme.typography.labelMedium)
                            Text(conflict.localEntry.description, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(money(conflict.localEntry.amountCents, hidden), style = MaterialTheme.typography.titleSmall)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.sync_conflict_remote), style = MaterialTheme.typography.labelMedium)
                            Text(conflict.remoteEntry.description, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(money(conflict.remoteEntry.amountCents, hidden), style = MaterialTheme.typography.titleSmall)
                        }
                    }
                    if (isLargeFontScale()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                        ) {
                            ExpressiveFilledTonalButton(
                                onClick = { onEvent(BudgetEvent.ResolveSyncConflict(conflict.id, ConflictResolution.KEEP_LOCAL)) },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(stringResource(R.string.sync_keep_mine)) }
                            ExpressiveFilledTonalButton(
                                onClick = { onEvent(BudgetEvent.ResolveSyncConflict(conflict.id, ConflictResolution.KEEP_REMOTE)) },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(stringResource(R.string.sync_keep_partner)) }
                            ExpressiveOutlinedButton(
                                onClick = { onEvent(BudgetEvent.ResolveSyncConflict(conflict.id, ConflictResolution.KEEP_BOTH)) },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(stringResource(R.string.sync_keep_both)) }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                        ) {
                            ExpressiveFilledTonalButton(
                                onClick = { onEvent(BudgetEvent.ResolveSyncConflict(conflict.id, ConflictResolution.KEEP_LOCAL)) },
                                modifier = Modifier.weight(1f),
                            ) { Text(stringResource(R.string.sync_keep_mine), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            ExpressiveFilledTonalButton(
                                onClick = { onEvent(BudgetEvent.ResolveSyncConflict(conflict.id, ConflictResolution.KEEP_REMOTE)) },
                                modifier = Modifier.weight(1f),
                            ) { Text(stringResource(R.string.sync_keep_partner), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            ExpressiveOutlinedButton(
                                onClick = { onEvent(BudgetEvent.ResolveSyncConflict(conflict.id, ConflictResolution.KEEP_BOTH)) },
                                modifier = Modifier.weight(1f),
                            ) { Text(stringResource(R.string.sync_keep_both), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun P2pSyncSection(state: BudgetUiState, onEvent: (BudgetEvent) -> Unit) {
    val sync = state.syncState
    val peers = state.plan.household.trustedPeers
    var showPairDialog by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        GroupTitle(stringResource(R.string.sync_p2p_title), Modifier.semantics { heading() })
        SurfaceCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(Spacing.S),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.sync_lan_scanner_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        stringResource(R.string.sync_lan_scanner_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ExpressiveSwitch(
                    checked = sync.scanning,
                    onCheckedChange = { onEvent(BudgetEvent.ToggleLanDiscovery(it)) },
                )
            }
        }
        if (sync.hostingPairing && sync.pairingPayload.isNotBlank()) {
            PairingHostCard(
                payload = sync.pairingPayload,
                shortCode = sync.pairingShortCode,
                onStop = { onEvent(BudgetEvent.StopPairingHost) },
            )
        } else {
            ResponsiveRowOrColumn(
                horizontalSpacing = Spacing.Xs,
                first = { itemModifier ->
                    ExpressiveButton(
                        onClick = { onEvent(BudgetEvent.StartPairingHost) },
                        modifier = itemModifier,
                    ) {
                        Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xxs))
                        Text(stringResource(R.string.sync_show_qr))
                    }
                },
                second = { itemModifier ->
                    ExpressiveFilledTonalButton(
                        onClick = { showPairDialog = true },
                        modifier = itemModifier,
                    ) {
                        Icon(Icons.Filled.Devices, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xxs))
                        Text(stringResource(R.string.sync_pair_partner))
                    }
                },
            )
        }
        if (peers.isEmpty()) {
            Explanation(stringResource(R.string.sync_no_peers))
        } else {
            val largeFont = isLargeFontScale()
            peers.forEach { peer ->
                val discovered = sync.discoveredPeers.firstOrNull { it.peerId == peer.peerId }
                SurfaceCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(Spacing.S),
                        verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    ) {
                        if (largeFont) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                            ) {
                                Text(peer.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = discovered?.let { "${it.host}:${it.port}" }
                                        ?: stringResource(R.string.sync_peer_offline),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (discovered != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = peer.fingerprint.take(16),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs, Alignment.End),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ExpressiveFilledTonalButton(
                                        enabled = discovered != null && !sync.syncing,
                                        onClick = { onEvent(BudgetEvent.SyncWithPeer(peer.peerId)) },
                                    ) {
                                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xxs))
                                        Text(stringResource(R.string.sync_now))
                                    }
                                    ExpressiveIconButton(onClick = { onEvent(BudgetEvent.RemoveTrustedPeer(peer.peerId)) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.budget_delete))
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(peer.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = discovered?.let { "${it.host}:${it.port}" }
                                            ?: stringResource(R.string.sync_peer_offline),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (discovered != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = peer.fingerprint.take(16),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    ExpressiveFilledTonalButton(
                                        enabled = discovered != null && !sync.syncing,
                                        onClick = { onEvent(BudgetEvent.SyncWithPeer(peer.peerId)) },
                                    ) {
                                        Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xxs))
                                        Text(stringResource(R.string.sync_now))
                                    }
                                    ExpressiveIconButton(onClick = { onEvent(BudgetEvent.RemoveTrustedPeer(peer.peerId)) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.budget_delete))
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.sync_auto_background),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                            )
                            ExpressiveSwitch(
                                checked = peer.autoSyncEnabled,
                                onCheckedChange = { onEvent(BudgetEvent.TogglePeerAutoSync(peer.peerId, it)) },
                            )
                        }
                    }
                }
            }
        }
    }
    if (showPairDialog) {
        PairDeviceDialog(
            onDismiss = { showPairDialog = false },
            onPair = { payload ->
                onEvent(BudgetEvent.PairWithPayload(payload))
                showPairDialog = false
            },
        )
    }
}
