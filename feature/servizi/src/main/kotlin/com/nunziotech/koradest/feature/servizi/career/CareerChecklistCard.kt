package com.nunziotech.koradest.feature.servizi.career

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.rich.LabelValue
import com.nunziotech.koradest.core.designsystem.rich.SurfaceCard
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.feature.servizi.R
import com.nunziotech.koradest.module.scoring.CareerChecklistStatus

@Composable
internal fun CareerChecklistCard(status: CareerChecklistStatus) {
    val ok = stringResource(R.string.career_check_ok)
    val missing = stringResource(R.string.career_check_missing)
    SurfaceCard {
        Column(modifier = Modifier.padding(Spacing.S), verticalArrangement = Arrangement.spacedBy(Spacing.Xxs)) {
            Text(stringResource(R.string.career_checklist_title), style = MaterialTheme.typography.titleMedium)
            LabelValue(stringResource(R.string.career_check_grade), if (status.hasAccessGrade) ok else missing)
            if (status.ciadRequired) {
                LabelValue(stringResource(R.string.career_check_ciad), if (status.hasCiad) ok else missing)
            }
            LabelValue(stringResource(R.string.career_check_24m), if (status.has24Months) ok else missing)
            LabelValue(stringResource(R.string.career_check_schools), if (status.allSchoolsCoded) ok else missing)
        }
    }
}
