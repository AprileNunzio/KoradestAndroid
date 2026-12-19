package com.nunziotech.koradest.feature.bilancio.household

import android.content.ClipData
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveOutlinedButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.theme.ResponsiveRowOrColumn
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.HouseholdMember
import com.nunziotech.koradest.feature.bilancio.R
import java.security.MessageDigest
import java.util.UUID

@Composable
internal fun PairingHostCard(
    payload: String,
    shortCode: String,
    onStop: () -> Unit,
) {
    val context = LocalContext.current
    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    text = stringResource(R.string.sync_pairing_active_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            PairingMatrixVisual(payload = payload)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = shortCode,
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = Spacing.M, vertical = Spacing.Xs),
                )
            }
            Text(
                text = stringResource(R.string.sync_pairing_active_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ResponsiveRowOrColumn(
                horizontalSpacing = Spacing.Xs,
                first = { itemModifier ->
                    ExpressiveFilledTonalButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("koradest-sync", payload))
                        },
                        modifier = itemModifier,
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xxs))
                        Text(stringResource(R.string.sync_copy_code))
                    }
                },
                second = { itemModifier ->
                    ExpressiveOutlinedButton(onClick = onStop, modifier = itemModifier) {
                        Text(stringResource(R.string.sync_stop_hosting))
                    }
                },
            )
        }
    }
}

@Composable
private fun PairingMatrixVisual(payload: String) {
    val grid = remember(payload) { buildDeterministicMatrix(payload, 21) }
    Box(
        modifier = Modifier
            .size(180.dp)
            .background(Color.White, MaterialTheme.shapes.medium)
            .padding(12.dp),
    ) {
        Canvas(modifier = Modifier.size(156.dp)) {
            val count = grid.size
            val cell = size.width / count.toFloat()
            for (r in 0 until count) {
                for (c in 0 until count) {
                    if (grid[r][c]) {
                        drawRect(
                            color = Color(0xFF111827),
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell, cell),
                        )
                    }
                }
            }
        }
    }
}

private fun buildDeterministicMatrix(payload: String, size: Int): Array<BooleanArray> {
    val matrix = Array(size) { BooleanArray(size) }
    val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
    fun drawFinder(top: Int, left: Int) {
        for (r in 0..6) {
            for (c in 0..6) {
                val border = r == 0 || r == 6 || c == 0 || c == 6
                val center = r in 2..4 && c in 2..4
                matrix[top + r][left + c] = border || center
            }
        }
    }
    drawFinder(0, 0)
    drawFinder(0, size - 7)
    drawFinder(size - 7, 0)
    var bitIdx = 0
    for (r in 0 until size) {
        for (c in 0 until size) {
            val inFinder = (r < 8 && c < 8) || (r < 8 && c >= size - 8) || (r >= size - 8 && c < 8)
            if (!inFinder) {
                val byteVal = digest[(bitIdx / 8) % digest.size].toInt()
                matrix[r][c] = ((byteVal shr (bitIdx % 8)) and 1) == 1
                bitIdx++
            }
        }
    }
    return matrix
}

@Composable
internal fun PairDeviceDialog(
    onDismiss: () -> Unit,
    onPair: (String) -> Unit,
) {
    var payload by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.sync_pair_partner_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                Text(
                    text = stringResource(R.string.sync_pair_partner_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = payload,
                    onValueChange = { payload = it.trim() },
                    label = { Text(stringResource(R.string.sync_pair_payload_label)) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            ExpressiveButton(
                enabled = payload.startsWith("koradest-sync://"),
                onClick = { onPair(payload) },
            ) { Text(stringResource(R.string.sync_pair_confirm)) }
        },
        dismissButton = { ExpressiveTextButton(onClick = onDismiss) { Text(stringResource(R.string.budget_cancel)) } },
    )
}

@Composable
internal fun HouseholdMemberDialog(
    existing: HouseholdMember?,
    nextAccentIndex: Int,
    hasOwner: Boolean,
    onDismiss: () -> Unit,
    onSave: (HouseholdMember) -> Unit,
) {
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var incomeText by remember(existing) {
        mutableStateOf(
            existing?.monthlyIncomeCents?.takeIf { it > 0L }?.let { (it / 100L).toString() }.orEmpty(),
        )
    }
    val incomeCents = (incomeText.trim().replace(',', '.').toDoubleOrNull()?.times(100.0)?.toLong() ?: 0L)
        .coerceAtLeast(0L)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (existing == null) R.string.household_member_add else R.string.household_member_edit,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(36) },
                    label = { Text(stringResource(R.string.household_member_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = incomeText,
                    onValueChange = { incomeText = it.take(10) },
                    label = { Text(stringResource(R.string.household_member_income_optional)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            ExpressiveButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        HouseholdMember(
                            id = existing?.id ?: UUID.randomUUID().toString(),
                            name = name.trim(),
                            accentIndex = existing?.accentIndex ?: nextAccentIndex,
                            monthlyIncomeCents = incomeCents,
                            isLocalOwner = existing?.isLocalOwner ?: !hasOwner,
                        ),
                    )
                },
            ) { Text(stringResource(R.string.budget_save)) }
        },
        dismissButton = { ExpressiveTextButton(onClick = onDismiss) { Text(stringResource(R.string.budget_cancel)) } },
    )
}
