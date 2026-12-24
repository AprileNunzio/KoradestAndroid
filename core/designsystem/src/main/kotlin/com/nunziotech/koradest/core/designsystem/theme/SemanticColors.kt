package com.nunziotech.koradest.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Centralized high-contrast semantic colors (WCAG 2.1 AA) shared across
 * NoiPA, Bilancio, Home, and Carriera. Always pair color with an icon,
 * sign (+ / −), or status label so color is never the sole indicator.
 */
object SemanticColors {
    val IncomeGradient: List<Color> = listOf(Color(0xFF14532D), Color(0xFF16A34A))
    val ExpenseGradient: List<Color> = listOf(Color(0xFF7F1D1D), Color(0xFFDC2626))
    val PendingGradient: List<Color> = listOf(Color(0xFF78350F), Color(0xFFD97706))

    @Composable
    fun income(): Color = if (isSystemInDarkTheme()) Color(0xFF4ADE80) else Color(0xFF15803D)

    @Composable
    fun incomeContainer(): Color = if (isSystemInDarkTheme()) Color(0xFF052E16) else Color(0xFFDCFCE7)

    @Composable
    fun expense(): Color = if (isSystemInDarkTheme()) Color(0xFFF87171) else Color(0xFFB91C1C)

    @Composable
    fun expenseContainer(): Color = if (isSystemInDarkTheme()) Color(0xFF450A0A) else Color(0xFFFEE2E2)

    @Composable
    fun warning(): Color = if (isSystemInDarkTheme()) Color(0xFFFBBF24) else Color(0xFFB45309)

    @Composable
    fun warningContainer(): Color = if (isSystemInDarkTheme()) Color(0xFF451A03) else Color(0xFFFEF3C7)

    @Composable
    fun info(): Color = if (isSystemInDarkTheme()) Color(0xFF60A5FA) else Color(0xFF1D4ED8)

    @Composable
    fun infoContainer(): Color = if (isSystemInDarkTheme()) Color(0xFF172554) else Color(0xFFDBEAFE)
}
