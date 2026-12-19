package com.nunziotech.koradest.feature.noipa.declarations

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
import com.nunziotech.koradest.core.model.PaymentSelfDeclaration
import com.nunziotech.koradest.feature.noipa.R
import com.nunziotech.koradest.feature.noipa.pdf.PdfViewerScreen
import com.nunziotech.koradest.feature.noipa.ui.ResponsiveDetailContainer

@Composable
internal fun SelfDeclarationRoute(
    declaration: PaymentSelfDeclaration,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SelfDeclarationViewModel = hiltViewModel(key = declaration.id),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val title = declaration.title.ifBlank { stringResource(R.string.noipa_self_declarations_title) }
    LaunchedEffect(declaration.id) { viewModel.load(declaration) }
    val document = state.pdf
    if (document != null) {
        PdfViewerScreen(
            title = title,
            document = document,
            onBack = onBack,
            modifier = modifier,
        )
        return
    }
    ScreenScaffold(
        title = title,
        modifier = modifier,
        onBack = onBack,
    ) { padding ->
        val failure = state.failure?.message()
        ResponsiveDetailContainer(modifier = Modifier.padding(padding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                if (state.loading) item(key = "loading") { ExpressiveLoading() }
                if (failure != null) {
                    item(key = "failure") { Text(failure, style = MaterialTheme.typography.bodyMedium) }
                    item(key = "retry") {
                        ExpressiveButton(
                            onClick = { viewModel.load(declaration) },
                            modifier = Modifier.fillMaxWidth().heightIn(min = Dimensions.MinTouchTarget),
                        ) { Text(stringResource(R.string.noipa_view_pdf)) }
                    }
                }
            }
        }
    }
}
