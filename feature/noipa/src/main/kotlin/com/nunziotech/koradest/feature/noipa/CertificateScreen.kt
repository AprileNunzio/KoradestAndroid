package com.nunziotech.koradest.feature.noipa

import androidx.compose.foundation.layout.Arrangement
import com.nunziotech.koradest.core.designsystem.component.ExpressiveLoading
import com.nunziotech.koradest.core.designsystem.component.ExpressiveButton
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.feature.noipa.pdf.PdfViewerScreen

@Composable
internal fun CertificateRoute(
    certificate: TaxCertificate,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CertificateViewModel = hiltViewModel(key = certificate.id),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(certificate.id) { viewModel.load(certificate) }
    val document = state.pdf
    if (document != null) {
        PdfViewerScreen(
            title = stringResource(R.string.noipa_cu_title, certificate.taxYear),
            document = document,
            onBack = onBack,
            modifier = modifier,
        )
        return
    }
    ScreenScaffold(
        title = stringResource(R.string.noipa_cu_title, certificate.taxYear),
        modifier = modifier,
        onBack = onBack,
    ) { padding ->
        val failure = state.failure?.message()
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(Spacing.M),
            verticalArrangement = Arrangement.spacedBy(Spacing.S),
        ) {
            if (state.loading) item(key = "loading") { ExpressiveLoading() }
            if (failure != null) {
                item(key = "failure") { Text(failure, style = MaterialTheme.typography.bodyMedium) }
                item(key = "retry") {
                    ExpressiveButton(
                        onClick = { viewModel.load(certificate) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
                    ) { Text(stringResource(R.string.noipa_view_pdf)) }
                }
            }
        }
    }
}
