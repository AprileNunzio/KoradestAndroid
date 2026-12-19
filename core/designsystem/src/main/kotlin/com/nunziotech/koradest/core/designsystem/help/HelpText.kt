package com.nunziotech.koradest.core.designsystem.help

import androidx.compose.runtime.Immutable

@Immutable
data class HelpText(
    val title: String,
    val body: String,
    val why: String? = null,
    val example: String? = null,
)
