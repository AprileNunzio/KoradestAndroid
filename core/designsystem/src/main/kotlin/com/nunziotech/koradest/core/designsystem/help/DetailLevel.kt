package com.nunziotech.koradest.core.designsystem.help

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import com.nunziotech.koradest.core.designsystem.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.ui.Modifier
import com.nunziotech.koradest.core.designsystem.theme.Dimensions

private const val PrefsName = "koradest_detail_level"

@Stable
class DetailLevelState internal constructor(
    private val context: Context,
    private val pageKey: String,
    initial: Boolean,
) {
    var detailed: Boolean by mutableStateOf(initial)
        private set

    fun update(value: Boolean) {
        detailed = value
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE).edit { putBoolean(pageKey, value) }
    }
}

@Composable
fun rememberDetailLevel(pageKey: String): DetailLevelState {
    val context = LocalContext.current.applicationContext
    return remember(pageKey) {
        val stored = context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE).getBoolean(pageKey, false)
        DetailLevelState(context, pageKey, stored)
    }
}

@Composable
fun DetailLevelToggle(state: DetailLevelState) {
    Row(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        listOf(false, true).forEachIndexed { index, detailed ->
            val shapes = if (index == 0) {
                ButtonGroupDefaults.connectedLeadingButtonShapes()
            } else {
                ButtonGroupDefaults.connectedTrailingButtonShapes()
            }
            ToggleButton(
                checked = state.detailed == detailed,
                onCheckedChange = { state.update(detailed) },
                shapes = shapes,
                modifier = Modifier.weight(1f).heightIn(min = Dimensions.MinTouchTarget),
            ) {
                Text(stringResource(if (detailed) R.string.ds_detail_detailed else R.string.ds_detail_simple))
            }
        }
    }
}
