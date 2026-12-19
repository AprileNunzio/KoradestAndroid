package com.nunziotech.koradest.core.designsystem.help

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle

@Composable
fun HelpHeader(text: String, help: HelpText, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SectionHeader(text, modifier = Modifier.weight(1f))
        InfoHelp(help)
    }
}

@Composable
fun HelpGroupTitle(text: String, help: HelpText, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GroupTitle(text = text, modifier = Modifier.weight(1f), trailing = trailing)
        InfoHelp(help)
    }
}
