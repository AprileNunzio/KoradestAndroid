package com.nunziotech.koradest.core.designsystem.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

const val LargeFontScaleThreshold = 1.3f
const val ExtraLargeFontScaleThreshold = 1.5f
private const val NarrowDisplayWidthDp = 360f

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

@Composable
fun isLargeFontScale(): Boolean = LocalDensity.current.fontScale >= LargeFontScaleThreshold

@Composable
fun isExtraLargeFontScale(): Boolean = LocalDensity.current.fontScale >= ExtraLargeFontScaleThreshold

@Composable
fun shouldStackForAccessibility(): Boolean {
    val density = LocalDensity.current
    val widthDp = LocalWindowInfo.current.containerSize.width / density.density.coerceAtLeast(1f)
    return density.fontScale >= LargeFontScaleThreshold || widthDp < NarrowDisplayWidthDp
}

@Composable
fun FittedSingleLineText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    textAlign: TextAlign = TextAlign.Unspecified,
    minFontSize: TextUnit = 14.sp,
) {
    val resolvedColor = color.takeOrElse { style.color.takeOrElse { LocalContentColor.current } }
    val resolvedMax = if (style.fontSize != TextUnit.Unspecified) style.fontSize else 24.sp
    val resolvedMin = if (minFontSize.value < resolvedMax.value) minFontSize else resolvedMax
    val mergedStyle = style.copy(
        color = resolvedColor,
        fontWeight = fontWeight ?: style.fontWeight,
        textAlign = if (textAlign != TextAlign.Unspecified) textAlign else style.textAlign,
        fontFeatureSettings = style.fontFeatureSettings ?: "tnum",
    )
    BasicText(
        text = text,
        modifier = modifier,
        style = mergedStyle,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(
            minFontSize = resolvedMin,
            maxFontSize = resolvedMax,
            stepSize = 1.sp,
        ),
    )
}

@Composable
fun ResponsiveRowOrColumn(
    modifier: Modifier = Modifier,
    stack: Boolean = shouldStackForAccessibility(),
    horizontalSpacing: Dp = Spacing.S,
    verticalSpacing: Dp = Spacing.Xs,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
) {
    if (stack) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
            horizontalAlignment = horizontalAlignment,
        ) {
            first(Modifier.fillMaxWidth())
            second(Modifier.fillMaxWidth())
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
            verticalAlignment = verticalAlignment,
        ) {
            first(Modifier.weight(1f))
            second(Modifier.weight(1f))
        }
    }
}
