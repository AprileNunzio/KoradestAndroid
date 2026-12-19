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
import com.nunziotech.koradest.core.designsystem.rich.ChoiceChips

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
    ChoiceChips(
        options = listOf(false, true),
        selected = state.detailed,
        label = { stringResource(if (it) R.string.ds_detail_detailed else R.string.ds_detail_simple) },
        onSelected = state::update,
    )
}
