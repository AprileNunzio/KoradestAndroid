package com.nunziotech.koradest.feature.bilancio.wealth

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLinearProgress
import com.nunziotech.koradest.core.designsystem.component.ExpressiveIconButton
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.Explanation
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.theme.FittedSingleLineText
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale
import com.nunziotech.koradest.core.domain.calc.GoalProjection
import com.nunziotech.koradest.core.domain.calc.NetWorthSummary
import com.nunziotech.koradest.core.model.FamilyAsset
import com.nunziotech.koradest.core.model.HouseholdMember
import com.nunziotech.koradest.core.model.SavingsGoal
import com.nunziotech.koradest.feature.bilancio.BudgetEvent
import com.nunziotech.koradest.feature.bilancio.BudgetUiState
import com.nunziotech.koradest.feature.bilancio.R
import com.nunziotech.koradest.feature.bilancio.ui.money
import java.time.LocalDate

internal fun LazyListScope.wealthPage(state: BudgetUiState, onEvent: (BudgetEvent) -> Unit) {
    val summary = state.netWorth ?: return
    item(key = "net-worth-hero") {
        NetWorthHeroCard(summary, state.amountsHidden)
    }
    item(key = "goals-section") {
        GoalsSection(
            summary = summary,
            members = state.plan.household.members,
            defaultMemberId = state.plan.household.localOwner?.id.orEmpty(),
            today = state.today,
            hidden = state.amountsHidden,
            onEvent = onEvent,
        )
    }
    item(key = "assets-section") {
        AssetsSection(
            assets = state.plan.assets,
            members = state.plan.household.members,
            hidden = state.amountsHidden,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun NetWorthHeroCard(summary: NetWorthSummary, hidden: Boolean) {
    val negative = summary.netWorthCents < 0L
    val locale = LocalLocale.current.platformLocale
    GradientCard(
        colors = if (negative) Gradients.Sunset else Gradients.Emerald,
        modifier = Modifier.appear(0),
        watermark = Icons.AutoMirrored.Filled.TrendingUp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassBadge(Icons.AutoMirrored.Filled.TrendingUp)
                Text(
                    text = stringResource(R.string.wealth_net_worth_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = OnGradient,
                )
            }
            FittedSingleLineText(
                text = if (hidden) HiddenAmount else MoneyFormatter.format(summary.netWorthCents),
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = OnGradient,
            )
            GlassPill(
                stringResource(R.string.wealth_total_assets, money(summary.totalAssetsCents, hidden)),
                icon = Icons.Filled.AccountBalance,
            )
            GlassPill(
                stringResource(R.string.wealth_total_liabilities, money(summary.totalLiabilitiesCents, hidden)),
                icon = Icons.Filled.Shield,
            )
            val runwayText = if (summary.emergencyRunwayMonths > 0.0) {
                String.format(locale, "%.1f", summary.emergencyRunwayMonths)
            } else {
                "0"
            }
            GlassPill(
                stringResource(R.string.wealth_emergency_runway, runwayText),
                icon = Icons.Filled.Savings,
            )
            if (summary.monthlyGoalsNeededCents > 0L) {
                GlassPill(
                    stringResource(R.string.wealth_monthly_goals_needed, money(summary.monthlyGoalsNeededCents, hidden)),
                    icon = Icons.Filled.EventRepeat,
                )
            }
        }
    }
}

@Composable
private fun GoalsSection(
    summary: NetWorthSummary,
    members: List<HouseholdMember>,
    defaultMemberId: String,
    today: LocalDate,
    hidden: Boolean,
    onEvent: (BudgetEvent) -> Unit,
) {
    var showNewGoal by remember { mutableStateOf(false) }
    var contributeTarget by remember { mutableStateOf<SavingsGoal?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        GroupTitle(
            text = stringResource(R.string.wealth_goals_title),
            modifier = Modifier.semantics { heading() },
            trailing = money(summary.goalsSavedCents, hidden),
        )
        if (summary.goalProjections.isEmpty()) {
            Explanation(stringResource(R.string.wealth_goals_empty))
        } else {
            summary.goalProjections.forEach { proj ->
                GoalCard(
                    projection = proj,
                    hidden = hidden,
                    onContribute = { contributeTarget = proj.goal },
                    onDelete = { onEvent(BudgetEvent.DeleteSavingsGoal(proj.goal.id)) },
                )
            }
        }
        ExpressiveFilledTonalButton(
            onClick = { showNewGoal = true },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
            Text(stringResource(R.string.wealth_goal_add))
        }
    }
    if (showNewGoal) {
        NewGoalDialog(
            today = today,
            onDismiss = { showNewGoal = false },
            onSave = { goal ->
                onEvent(BudgetEvent.SaveSavingsGoal(goal))
                showNewGoal = false
            },
        )
    }
    contributeTarget?.let { goal ->
        ContributeGoalDialog(
            goal = goal,
            members = members,
            defaultMemberId = defaultMemberId,
            onDismiss = { contributeTarget = null },
            onConfirm = { amountCents, memberId, note ->
                onEvent(BudgetEvent.ContributeSavingsGoal(goal.id, amountCents, memberId, note))
                contributeTarget = null
            },
        )
    }
}

@Composable
private fun GoalCard(
    projection: GoalProjection,
    hidden: Boolean,
    onContribute: () -> Unit,
    onDelete: () -> Unit,
) {
    val goal = projection.goal
    SurfaceCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
            verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(goal.category.icon(), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column {
                        Text(goal.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = stringResource(goal.category.label()) +
                                if (goal.isSinkingFund) " · ${stringResource(R.string.wealth_sinking_fund_badge)}" else "",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                ExpressiveIconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.budget_delete))
                }
            }
            ExpressiveLinearProgress(
                progress = { goal.progressFraction },
                modifier = Modifier.fillMaxWidth())
            val progressText = "${money(goal.savedCents, hidden)} / ${money(goal.targetCents, hidden)} (${projection.progressPercent}%)"
            if (isLargeFontScale()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    Text(
                        text = progressText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    ExpressiveFilledTonalButton(onClick = onContribute, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.wealth_goal_contribute))
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = progressText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    ExpressiveFilledTonalButton(onClick = onContribute) {
                        Text(stringResource(R.string.wealth_goal_contribute))
                    }
                }
            }
            if (projection.monthlyRecommendedCents > 0L) {
                val months = projection.monthsRemaining ?: 1
                Text(
                    text = pluralStringResource(
                        R.plurals.wealth_goal_monthly_hint,
                        months,
                        money(projection.monthlyRecommendedCents, hidden),
                        months,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AssetsSection(
    assets: List<FamilyAsset>,
    members: List<HouseholdMember>,
    hidden: Boolean,
    onEvent: (BudgetEvent) -> Unit,
) {
    var showNewAsset by remember { mutableStateOf(false) }
    val memberNames = members.associate { it.id to it.name }
    val largeFont = isLargeFontScale()
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
        GroupTitle(
            text = stringResource(R.string.wealth_assets_title),
            modifier = Modifier.semantics { heading() },
            trailing = money(assets.sumOf { it.valueCents }, hidden),
        )
        if (assets.isEmpty()) {
            Explanation(stringResource(R.string.wealth_assets_empty))
        } else {
            assets.forEach { asset ->
                SurfaceCard {
                    val owner = memberNames[asset.ownerMemberId].orEmpty()
                    val kindLabel = stringResource(asset.kind.label())
                    val subtitle = if (owner.isNotEmpty()) "$kindLabel · $owner" else kindLabel
                    if (largeFont) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
                            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                        ) {
                            Text(asset.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = money(asset.valueCents, hidden),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                ExpressiveIconButton(onClick = { onEvent(BudgetEvent.DeleteFamilyAsset(asset.id)) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.budget_delete))
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(Spacing.S),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(asset.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = money(asset.valueCents, hidden),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                ExpressiveIconButton(onClick = { onEvent(BudgetEvent.DeleteFamilyAsset(asset.id)) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.budget_delete))
                                }
                            }
                        }
                    }
                }
            }
        }
        ExpressiveFilledTonalButton(
            onClick = { showNewAsset = true },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
            Text(stringResource(R.string.wealth_asset_add))
        }
    }
    if (showNewAsset) {
        NewAssetDialog(
            members = members,
            onDismiss = { showNewAsset = false },
            onSave = { asset ->
                onEvent(BudgetEvent.SaveFamilyAsset(asset))
                showNewAsset = false
            },
        )
    }
}
