package com.nunziotech.koradest.feature.bilancio.wealth

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveSwitch
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.AssetKind
import com.nunziotech.koradest.core.model.FamilyAsset
import com.nunziotech.koradest.core.model.HouseholdMember
import com.nunziotech.koradest.core.model.SavingsGoal
import com.nunziotech.koradest.core.model.SavingsGoalCategory
import com.nunziotech.koradest.feature.bilancio.R
import java.time.LocalDate
import java.util.UUID

@Composable
internal fun NewGoalDialog(
    today: LocalDate,
    onDismiss: () -> Unit,
    onSave: (SavingsGoal) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }
    var monthsText by remember { mutableStateOf("12") }
    var category by remember { mutableStateOf(SavingsGoalCategory.VACATION) }
    var sinking by remember { mutableStateOf(false) }
    val targetCents = parseEurosToCents(targetText)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.wealth_goal_add)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text(stringResource(R.string.wealth_goal_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.take(10) },
                    label = { Text(stringResource(R.string.wealth_goal_target_euros)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = monthsText,
                    onValueChange = { monthsText = it.filter(Char::isDigit).take(3) },
                    label = { Text(stringResource(R.string.wealth_goal_months)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                ChoiceChips(
                    options = SavingsGoalCategory.entries,
                    selected = category,
                    label = { stringResource(it.label()) },
                    onSelected = { category = it },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.wealth_sinking_fund_toggle), modifier = Modifier.weight(1f))
                    ExpressiveSwitch(checked = sinking, onCheckedChange = { sinking = it })
                }
            }
        },
        confirmButton = {
            ExpressiveButton(
                enabled = name.isNotBlank() && targetCents > 0L,
                onClick = {
                    val months = monthsText.toLongOrNull()?.coerceIn(1L, 360L)
                    onSave(
                        SavingsGoal(
                            id = UUID.randomUUID().toString(),
                            name = name.trim(),
                            category = category,
                            targetCents = targetCents,
                            targetDate = months?.let { today.plusMonths(it) },
                            isSinkingFund = sinking,
                        ),
                    )
                },
            ) { Text(stringResource(R.string.budget_save)) }
        },
        dismissButton = { ExpressiveTextButton(onClick = onDismiss) { Text(stringResource(R.string.budget_cancel)) } },
    )
}

@Composable
internal fun ContributeGoalDialog(
    goal: SavingsGoal,
    members: List<HouseholdMember>,
    defaultMemberId: String,
    onDismiss: () -> Unit,
    onConfirm: (Long, String, String) -> Unit,
) {
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedMember by remember { mutableStateOf(defaultMemberId) }
    val amountCents = parseEurosToCents(amountText)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${stringResource(R.string.wealth_goal_contribute)} · ${goal.name}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.take(10) },
                    label = { Text(stringResource(R.string.wealth_contribution_euros)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (members.size >= 2) {
                    ChoiceChips(
                        options = members.map { it.id },
                        selected = selectedMember,
                        label = { id -> members.firstOrNull { it.id == id }?.name.orEmpty() },
                        onSelected = { selectedMember = it },
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(40) },
                    label = { Text(stringResource(R.string.budget_note)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            ExpressiveButton(
                enabled = amountCents > 0L,
                onClick = { onConfirm(amountCents, selectedMember, note.trim()) },
            ) { Text(stringResource(R.string.budget_save)) }
        },
        dismissButton = { ExpressiveTextButton(onClick = onDismiss) { Text(stringResource(R.string.budget_cancel)) } },
    )
}

@Composable
internal fun NewAssetDialog(
    members: List<HouseholdMember>,
    onDismiss: () -> Unit,
    onSave: (FamilyAsset) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var valueText by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(AssetKind.SAVINGS_DEPOSIT) }
    var ownerId by remember { mutableStateOf("") }
    val valueCents = parseEurosToCents(valueText)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.wealth_asset_add)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text(stringResource(R.string.wealth_asset_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it.take(12) },
                    label = { Text(stringResource(R.string.wealth_asset_value_euros)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                ChoiceChips(
                    options = AssetKind.entries,
                    selected = kind,
                    label = { stringResource(it.label()) },
                    onSelected = { kind = it },
                )
                if (members.size >= 2) {
                    ChoiceChips(
                        options = listOf("") + members.map { it.id },
                        selected = ownerId,
                        label = { id ->
                            members.firstOrNull { it.id == id }?.name ?: stringResource(R.string.household_shared_owner)
                        },
                        onSelected = { ownerId = it },
                    )
                }
            }
        },
        confirmButton = {
            ExpressiveButton(
                enabled = name.isNotBlank() && valueCents > 0L,
                onClick = {
                    onSave(
                        FamilyAsset(
                            id = UUID.randomUUID().toString(),
                            name = name.trim(),
                            kind = kind,
                            valueCents = valueCents,
                            ownerMemberId = ownerId,
                        ),
                    )
                },
            ) { Text(stringResource(R.string.budget_save)) }
        },
        dismissButton = { ExpressiveTextButton(onClick = onDismiss) { Text(stringResource(R.string.budget_cancel)) } },
    )
}

internal fun parseEurosToCents(raw: String): Long {
    val clean = raw.trim().replace(',', '.')
    val value = clean.toDoubleOrNull() ?: return 0L
    return (value * 100.0).toLong().coerceAtLeast(0L)
}

internal fun SavingsGoalCategory.icon(): ImageVector = when (this) {
    SavingsGoalCategory.VACATION -> Icons.Filled.BeachAccess
    SavingsGoalCategory.EMERGENCY_FUND -> Icons.Filled.Shield
    SavingsGoalCategory.HOME -> Icons.Filled.Home
    SavingsGoalCategory.CAR -> Icons.Filled.DirectionsCar
    SavingsGoalCategory.CHILDREN_EDUCATION -> Icons.Filled.School
    SavingsGoalCategory.HEALTH -> Icons.Filled.HealthAndSafety
    SavingsGoalCategory.HOLIDAYS_GIFTS -> Icons.Filled.CardGiftcard
    SavingsGoalCategory.ANNUAL_BILLS -> Icons.Filled.EventRepeat
    SavingsGoalCategory.CUSTOM -> Icons.Filled.Savings
}

internal fun SavingsGoalCategory.label(): Int = when (this) {
    SavingsGoalCategory.VACATION -> R.string.wealth_goal_cat_vacation
    SavingsGoalCategory.EMERGENCY_FUND -> R.string.wealth_goal_cat_emergency
    SavingsGoalCategory.HOME -> R.string.wealth_goal_cat_home
    SavingsGoalCategory.CAR -> R.string.wealth_goal_cat_car
    SavingsGoalCategory.CHILDREN_EDUCATION -> R.string.wealth_goal_cat_children
    SavingsGoalCategory.HEALTH -> R.string.wealth_goal_cat_health
    SavingsGoalCategory.HOLIDAYS_GIFTS -> R.string.wealth_goal_cat_gifts
    SavingsGoalCategory.ANNUAL_BILLS -> R.string.wealth_goal_cat_annual
    SavingsGoalCategory.CUSTOM -> R.string.wealth_goal_cat_custom
}

internal fun AssetKind.label(): Int = when (this) {
    AssetKind.SAVINGS_DEPOSIT -> R.string.wealth_asset_kind_deposit
    AssetKind.INVESTMENT_ETF -> R.string.wealth_asset_kind_etf
    AssetKind.REAL_ESTATE -> R.string.wealth_asset_kind_real_estate
    AssetKind.VEHICLE_ASSET -> R.string.wealth_asset_kind_vehicle
    AssetKind.PENSION_FUND -> R.string.wealth_asset_kind_pension
    AssetKind.OTHER_ASSET -> R.string.wealth_asset_kind_other
}
