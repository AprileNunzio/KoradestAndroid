package com.nunziotech.koradest.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.nunziotech.koradest.core.designsystem.component.AdaptiveGrid
import com.nunziotech.koradest.core.designsystem.component.AmountText
import com.nunziotech.koradest.core.designsystem.component.AppCard
import com.nunziotech.koradest.core.designsystem.component.KoradestNavigationSuite
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.component.KpiCard
import com.nunziotech.koradest.core.designsystem.component.LabeledProgress
import com.nunziotech.koradest.core.designsystem.component.NavDestination
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.model.MovementType
import kotlinx.collections.immutable.persistentListOf

object ShowcaseTags {
    const val Title = "Koradest"
    const val Retry = "retry"
}

@Composable
fun Showcase(selectedKey: String = "home") {
    var key by remember { mutableStateOf(selectedKey) }
    val destinations = remember {
        persistentListOf(
            NavDestination("home", "Home", Icons.Outlined.Home, Icons.Filled.Home),
            NavDestination("budget", "Bilancio", Icons.Outlined.AccountBalanceWallet, Icons.Filled.AccountBalanceWallet),
            NavDestination("school", "Scuola", Icons.Outlined.School, Icons.Filled.School),
        )
    }
    KoradestNavigationSuite(destinations = destinations, selectedKey = key, onSelect = { key = it }) {
        ScreenScaffold(title = ShowcaseTags.Title, onBack = {}) { padding ->
            AdaptiveGrid(modifier = Modifier.padding(padding)) {
                item(span = { GridItemSpan(maxLineSpan) }) { SectionHeader("Panoramica") }
                item { KpiCard("Netto mensile", "1.500,00 €", supporting = "Accredito il 23", icon = Icons.Filled.AccountBalanceWallet) }
                item { KpiCard("Giorni di servizio", "142", supporting = "su 180 richiesti", icon = Icons.Filled.School) }
                item { LabeledProgress("Comporto utilizzato", "12 giorni su 540", 12f / 540f) }
                item { AppCard("Ferie", Icons.Filled.BeachAccess, onClick = {}, subtitle = "Registra e consulta le assenze") }
                item { AppCard("Impostazioni", Icons.Filled.Settings, onClick = {}) }
                item(span = { GridItemSpan(maxLineSpan) }) { SectionHeader("Movimenti") }
                item { AmountText(cents = 150_000, type = MovementType.INCOME) }
                item { AmountText(cents = 4_550, type = MovementType.EXPENSE) }
                item {
                    Column {
                        KoradestTextField(value = "12,3x", onValueChange = {}, label = "Importo", errorMessage = "Importo non valido")
                    }
                }
                item { Box { Button(onClick = {}) { Text("Salva") } } }
            }
        }
    }
}
