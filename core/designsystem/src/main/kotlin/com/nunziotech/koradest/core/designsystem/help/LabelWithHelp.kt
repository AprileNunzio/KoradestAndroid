package com.nunziotech.koradest.core.designsystem.help

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle

@Composable
fun LabelWithHelp(
    label: String,
    help: HelpText,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = style, modifier = Modifier.weight(1f, fill = false))
        InfoHelp(help)
        trailing?.invoke(this)
    }
}
