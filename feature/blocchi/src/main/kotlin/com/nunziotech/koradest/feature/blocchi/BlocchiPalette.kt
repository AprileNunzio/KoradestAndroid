package com.nunziotech.koradest.feature.blocchi

import androidx.compose.ui.graphics.Color

internal object BlocchiPalette {

    private val colors = listOf(
        Color(0xFF26C6DA),
        Color(0xFFFFCA28),
        Color(0xFFAB47BC),
        Color(0xFF66BB6A),
        Color(0xFFEF5350),
        Color(0xFF42A5F5),
        Color(0xFFFF7043),
    )

    fun forId(colorId: Int): Color = colors[(colorId - 1).coerceIn(0, colors.lastIndex)]
}
