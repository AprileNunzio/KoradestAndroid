package com.nunziotech.koradest.feature.noipa

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.core.designsystem.component.AmountText
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.component.SectionHeader
import com.nunziotech.koradest.core.designsystem.component.message
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import com.nunziotech.koradest.core.model.MovementType
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.core.model.PayslipLine
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun PayslipDetailRoute(
    payslip: Payslip,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PayslipDetailViewModel = hiltViewModel(key = payslip.id),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val failure = state.failure?.message()
    val addedMessage = stringResource(R.string.noipa_added_to_budget)
    val description = stringResource(R.string.noipa_budget_description, monthLabel(payslip))
    LaunchedEffect(state.failure, state.addedToBudget) {
        when {
            failure != null -> snackbar.showSnackbar(failure)
            state.addedToBudget -> snackbar.showSnackbar(addedMessage)
        }
        if (failure != null || state.addedToBudget) viewModel.feedbackShown()
    }
    ScreenScaffold(
        title = monthLabel(payslip),
        modifier = modifier,
        onBack = onBack,
        snackbarHostState = snackbar,
    ) { padding ->
        PayslipDetailContent(
            payslip = payslip,
            state = state,
            onViewPdf = { viewModel.loadPdf(payslip) },
            onAddToBudget = { viewModel.addToBudget(payslip, description) },
            modifier = Modifier.padding(padding),
        )
    }
}

@Composable
private fun PayslipDetailContent(
    payslip: Payslip,
    state: PayslipDetailState,
    onViewPdf: () -> Unit,
    onAddToBudget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.M),
        verticalArrangement = Arrangement.spacedBy(Spacing.S),
    ) {
        item(key = "totals") {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.Xs)) {
                TotalRow(stringResource(R.string.noipa_net), payslip.netCents, MovementType.INCOME)
                if (payslip.hasBreakdown) {
                    TotalRow(stringResource(R.string.noipa_gross), payslip.grossCents, null)
                    TotalRow(stringResource(R.string.noipa_deductions), payslip.deductionsCents, MovementType.EXPENSE)
                }
            }
        }
        item(key = "actions") {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.S), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onViewPdf,
                    enabled = !state.pdfLoading && state.pdf == null,
                    modifier = Modifier.weight(1f).heightIn(min = Dimensions.MinTouchTarget),
                ) {
                    if (state.pdfLoading) CircularProgressIndicator(modifier = Modifier.padding(end = Spacing.Xs).padding(2.dp))
                    else Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
                    Text(stringResource(R.string.noipa_view_pdf))
                }
                OutlinedButton(
                    onClick = onAddToBudget,
                    modifier = Modifier.weight(1f).heightIn(min = Dimensions.MinTouchTarget),
                ) {
                    Icon(Icons.Filled.Savings, contentDescription = null, modifier = Modifier.padding(end = Spacing.Xs))
                    Text(stringResource(R.string.noipa_add_to_budget))
                }
            }
        }
        state.pdf?.let { pdf ->
            item(key = "pdf-header") { SectionHeader(stringResource(R.string.noipa_pdf_section)) }
            itemsIndexed(List(pdf.pageCount) { it }, key = { _, page -> "pdf-$page" }) { _, page ->
                PdfPage(pdf, page)
            }
        }
        if (payslip.earnings.isNotEmpty()) {
            item(key = "earnings-header") { SectionHeader(stringResource(R.string.noipa_earnings)) }
            items(payslip.earnings, key = { "e-${it.code}-${it.description}" }) { line -> LineRow(line, MovementType.INCOME) }
        }
        if (payslip.deductions.isNotEmpty()) {
            item(key = "deductions-header") { SectionHeader(stringResource(R.string.noipa_deductions)) }
            items(payslip.deductions, key = { "d-${it.code}-${it.description}" }) { line -> LineRow(line, MovementType.EXPENSE) }
        }
    }
}

@Composable
private fun TotalRow(label: String, cents: Long, type: MovementType?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        AmountText(cents = cents, type = type, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun LineRow(line: PayslipLine, type: MovementType) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.M),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(line.description, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(end = Spacing.S))
        AmountText(cents = line.amountCents, type = type, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun PdfPage(pdf: PdfPages, index: Int) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val widthPx = with(density) { maxWidth.roundToPx() }
        val bitmap by produceState<ImageBitmap?>(initialValue = null, pdf, index, widthPx) {
            value = pdf.render(index, widthPx).asImageBitmap()
        }
        val description = stringResource(R.string.noipa_pdf_page, index + 1, pdf.pageCount)
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = description,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun monthLabel(payslip: Payslip): String {
    val month = payslip.referenceMonth
    return month.month.getDisplayName(TextStyle.FULL, Locale.getDefault())
        .replaceFirstChar { it.titlecase() } + " " + month.year
}
