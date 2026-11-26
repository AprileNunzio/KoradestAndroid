package com.nunziotech.koradest.feature.servizi

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.component.ChoiceField
import com.nunziotech.koradest.core.designsystem.component.DateField
import com.nunziotech.koradest.core.designsystem.component.KoradestTextField
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.module.schools.Management
import com.nunziotech.koradest.module.schools.School
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.SchoolSector
import com.nunziotech.koradest.module.scoring.ServiceKind
import com.nunziotech.koradest.module.scoring.ServicePeriod
import java.time.LocalDate
import java.util.UUID

@Composable
internal fun ServiceDialog(
    target: AtaProfile,
    query: String,
    results: List<School>,
    onQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (ServicePeriod) -> Unit,
) {
    var kind by remember { mutableStateOf(ServiceKind.PROFILE_SPECIFIC) }
    var sector by remember { mutableStateOf(SchoolSector.STATE) }
    var role by remember { mutableStateOf(target) }
    var start by remember { mutableStateOf<LocalDate?>(null) }
    var end by remember { mutableStateOf<LocalDate?>(null) }
    var school by remember { mutableStateOf<School?>(null) }
    var invalid by remember { mutableStateOf(false) }
    val invalidText = stringResource(R.string.servizi_error_invalid)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.servizi_add_service)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                ChoiceField(
                    value = kind,
                    options = ServiceKind.entries,
                    optionLabel = { stringResource(it.labelRes()) },
                    onSelect = { kind = it },
                    label = stringResource(R.string.servizi_service_kind),
                )
                if (kind == ServiceKind.PROFILE_SPECIFIC) {
                    ChoiceField(
                        value = role,
                        options = AtaProfile.entries,
                        optionLabel = { stringResource(it.labelRes()) },
                        onSelect = { role = it },
                        label = stringResource(R.string.servizi_service_role),
                    )
                }
                KoradestTextField(
                    value = query,
                    onValueChange = { school = null; onQueryChange(it) },
                    label = stringResource(R.string.servizi_school_search),
                    supportingText = school?.let { "${it.code} · ${it.name}" } ?: stringResource(R.string.servizi_school_search_hint),
                )
                if (school == null) {
                    results.forEach { found ->
                        Text(
                            text = "${found.name} · ${found.municipality} (${found.provinceCode}) · ${found.code}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    school = found
                                    sector = if (found.management == Management.STATE) SchoolSector.STATE else SchoolSector.NON_STATE
                                }
                                .padding(vertical = Spacing.Xs),
                        )
                    }
                }
                ChoiceField(
                    value = sector,
                    options = SchoolSector.entries,
                    optionLabel = { stringResource(it.labelRes()) },
                    onSelect = { sector = it },
                    label = stringResource(R.string.servizi_service_sector),
                )
                DateField(
                    value = start,
                    onValueChange = { start = it; invalid = false },
                    label = stringResource(R.string.servizi_service_start),
                    errorMessage = invalidText.takeIf { invalid && start == null },
                )
                DateField(
                    value = end,
                    onValueChange = { end = it; invalid = false },
                    label = stringResource(R.string.servizi_service_end),
                    errorMessage = invalidText.takeIf { invalid },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val from = start
                    val to = end
                    if (from == null || to == null || to.isBefore(from)) {
                        invalid = true
                    } else {
                        onConfirm(
                            ServicePeriod(
                                id = UUID.randomUUID().toString(),
                                kind = kind,
                                role = role.takeIf { kind == ServiceKind.PROFILE_SPECIFIC },
                                sector = sector,
                                start = from,
                                end = to,
                                schoolCode = school?.code.orEmpty(),
                                schoolName = school?.name.orEmpty().take(MaxNameLength),
                            ),
                        )
                    }
                },
            ) { Text(stringResource(R.string.servizi_confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.servizi_cancel)) } },
    )
}

private const val MaxNameLength = 160
