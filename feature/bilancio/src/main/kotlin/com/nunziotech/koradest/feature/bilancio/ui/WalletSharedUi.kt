package com.nunziotech.koradest.feature.bilancio.ui

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveFilledTonalButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.rich.countingCents
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.FittedSingleLineText
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.AccountKind

internal fun AccountKind.icon(): ImageVector = when (this) {
    AccountKind.CHECKING -> Icons.Filled.AccountBalance
    AccountKind.SAVINGS -> Icons.Filled.Savings
    AccountKind.PREPAID -> Icons.Filled.CreditCard
    AccountKind.CASH -> Icons.Filled.Wallet
}

internal fun LazyListScope.walletSectionTitle(key: String, text: Int) {
    item(key = key) { GroupTitle(stringResource(text), Modifier.semantics { heading() }) }
}

internal fun LazyListScope.walletAddButton(key: String, text: Int, onClick: () -> Unit) {
    item(key = key) { WalletActionButton(stringResource(text), Icons.Filled.Add, onClick) }
}

@Composable
internal fun WalletActionButton(text: String, icon: ImageVector, onClick: () -> Unit) {
    ExpressiveFilledTonalButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
        Text(text)
    }
}

@Composable
internal fun WalletAmount(text: String) {
    FittedSingleLineText(
        text = text,
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        color = OnGradient,
    )
}

@Composable
internal fun WalletCardHeader(icon: ImageVector, title: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Xs), verticalAlignment = Alignment.CenterVertically) {
        GlassBadge(icon)
        Text(title, style = MaterialTheme.typography.titleMedium, color = OnGradient)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WalletPills(content: @Composable () -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.Xxs),
        verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
    ) { content() }
}

@Composable
internal fun WalletHero(
    colors: List<Color>,
    icon: ImageVector,
    title: String,
    cents: Long,
    pills: List<String>,
    hidden: Boolean,
) {
    GradientCard(colors = colors, modifier = Modifier.appear(0), watermark = icon) {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            WalletCardHeader(icon, title)
            val shown = countingCents(cents)
            WalletAmount(if (hidden) HiddenAmount else MoneyFormatter.format(shown))
            WalletPills { pills.forEach { GlassPill(it) } }
        }
    }
}
