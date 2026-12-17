package com.nunziotech.koradest.core.stage3d

import androidx.compose.ui.graphics.Color

fun Color.lighten(amount: Float): Color = mixWith(Color.White, amount)

fun Color.darken(amount: Float): Color = mixWith(Color.Black, amount)

fun Color.mixWith(other: Color, amount: Float): Color {
    val t = amount.coerceIn(0f, 1f)
    return Color(
        red = red + (other.red - red) * t,
        green = green + (other.green - green) * t,
        blue = blue + (other.blue - blue) * t,
        alpha = alpha,
    )
}
