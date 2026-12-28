package com.nunziotech.koradest.feature.home.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import com.nunziotech.koradest.core.designsystem.format.MoneyFormatter
import com.nunziotech.koradest.core.designsystem.help.HelpText
import com.nunziotech.koradest.core.designsystem.help.InfoHelp
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GlassPill
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.HiddenAmount
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.rich.monthTitle
import com.nunziotech.koradest.core.designsystem.rich.shortDate
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.domain.usecase.Dashboard
import com.nunziotech.koradest.feature.home.R
import java.time.YearMonth

@Composable
internal fun HomeBigFeatureCard(
    title: String,
    badgeText: String?,
    headline: String,
    detail: String,
    actionLabel: String,
    icon: ImageVector,
    colors: List<Color>,
    index: Int,
    onClick: () -> Unit,
    fillCardHeight: Boolean,
    modifier: Modifier = Modifier,
    help: HelpText? = null,
) {
    val largeFont = com.nunziotech.koradest.core.designsystem.theme.isLargeFontScale()
    GradientCard(
        colors = colors,
        modifier = modifier.fillMaxWidth().appear(index),
        watermark = icon,
        onClick = onClick,
    ) {
        Column(
            modifier = (if (fillCardHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth()).padding(Spacing.M),
            verticalArrangement = if (fillCardHeight) Arrangement.SpaceBetween else Arrangement.spacedBy(Spacing.S),
        ) {
            val titleStyle = if (largeFont) {
                MaterialTheme.typography.titleSmall
            } else {
                MaterialTheme.typography.titleMedium
            }
            if (badgeText != null && largeFont) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(Spacing.Xs),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        GlassBadge(icon)
                        Text(
                            text = title,
                            style = titleStyle,
                            fontWeight = FontWeight.Bold,
                            color = OnGradient,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        help?.let { HelpOnGradient(it) }
                    }
                    GlassPill(badgeText)
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.Xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.S),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        GlassBadge(icon)
                        Text(
                            text = title,
                            style = titleStyle,
                            fontWeight = FontWeight.Bold,
                            color = OnGradient,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        help?.let { HelpOnGradient(it) }
                    }
                    if (badgeText != null) {
                        GlassPill(badgeText)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
                com.nunziotech.koradest.core.designsystem.theme.FittedSingleLineText(
                    text = headline,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = OnGradient,
                    minFontSize = androidx.compose.ui.unit.TextUnit(18f, androidx.compose.ui.unit.TextUnitType.Sp),
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OnGradient.copy(alpha = 0.92f),
                    maxLines = 3,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = OnGradient.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Filled.ChevronRight,
                    contentDescription = null,
                    tint = OnGradient,
                )
            }
        }
    }
}

@Composable
internal fun HelpOnGradient(help: HelpText) {
    CompositionLocalProvider(LocalContentColor provides OnGradient) { InfoHelp(help) }
}

@Composable
internal fun homeHelp(@androidx.annotation.StringRes title: Int, @androidx.annotation.StringRes body: Int, @androidx.annotation.StringRes why: Int): HelpText =
    HelpText(title = stringResource(title), body = stringResource(body), why = stringResource(why))
