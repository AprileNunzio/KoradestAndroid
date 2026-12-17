package com.nunziotech.koradest.feature.noipa

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.calc.PayslipAnalyzer
import com.nunziotech.koradest.core.domain.calc.PayslipPdfAnalysis
import com.nunziotech.koradest.core.domain.usecase.GetPayslipMessagePdfUseCase
import com.nunziotech.koradest.core.domain.usecase.GetPayslipPdfUseCase
import com.nunziotech.koradest.core.domain.usecase.SyncPayslipToBudgetUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.feature.noipa.pdf.PdfDocumentView
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class PayslipDetailState(
    val pdf: PdfDocumentView? = null,
    val pdfAnalysis: PayslipPdfAnalysis? = null,
    val pdfLoading: Boolean = false,
    val loadingMessageId: String? = null,
    val addedToBudget: Boolean = false,
    val failure: AppError? = null,
)

@HiltViewModel
internal class PayslipDetailViewModel @Inject constructor(
    private val getPdf: GetPayslipPdfUseCase,
    private val getMessagePdf: GetPayslipMessagePdfUseCase,
    private val toBudget: SyncPayslipToBudgetUseCase,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val mutableState = MutableStateFlow(PayslipDetailState())
    val state: StateFlow<PayslipDetailState> = mutableState.asStateFlow()

    fun loadPdf(payslip: Payslip) {
        if (mutableState.value.pdfLoading || mutableState.value.loadingMessageId != null || mutableState.value.pdf != null) return
        mutableState.update { it.copy(pdfLoading = true) }
        viewModelScope.launch {
            when (val outcome = getPdf(payslip)) {
                is Outcome.Success -> {
                    val analysis = withContext(Dispatchers.Default) { PayslipAnalyzer.analyzePdf(outcome.value) }
                    val pages = PdfPages.open(context, outcome.value)
                    val document = pages?.let {
                        PdfDocumentView(it, outcome.value, "cedolino-${payslip.referenceMonth}.pdf")
                    }
                    mutableState.update {
                        if (pages == null) it.copy(pdfLoading = false, pdfAnalysis = analysis, failure = AppError.Parsing)
                        else it.copy(pdfLoading = false, pdf = document, pdfAnalysis = analysis)
                    }
                }
                is Outcome.Failure -> mutableState.update { it.copy(pdfLoading = false, failure = outcome.error) }
            }
        }
    }

    fun loadMessagePdf(payslip: Payslip, messageId: String) {
        if (mutableState.value.pdfLoading || mutableState.value.loadingMessageId != null || mutableState.value.pdf != null) return
        mutableState.update { it.copy(loadingMessageId = messageId) }
        viewModelScope.launch {
            when (val outcome = getMessagePdf(payslip, messageId)) {
                is Outcome.Success -> {
                    val pages = PdfPages.open(context, outcome.value)
                    val safeTag = messageId.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(24)
                    val document = pages?.let {
                        PdfDocumentView(it, outcome.value, "messaggio-${payslip.referenceMonth}-$safeTag.pdf")
                    }
                    mutableState.update {
                        if (pages == null) it.copy(loadingMessageId = null, failure = AppError.Parsing)
                        else it.copy(loadingMessageId = null, pdf = document)
                    }
                }
                is Outcome.Failure -> mutableState.update { it.copy(loadingMessageId = null, failure = outcome.error) }
            }
        }
    }

    fun closePdf() {
        val open = mutableState.value.pdf ?: return
        mutableState.update { it.copy(pdf = null) }
        viewModelScope.launch { open.pages.dispose() }
    }

    fun addToBudget(payslip: Payslip, description: String) {
        viewModelScope.launch {
            when (val outcome = toBudget(payslip, description)) {
                is Outcome.Success -> mutableState.update { it.copy(addedToBudget = true) }
                is Outcome.Failure -> mutableState.update { it.copy(failure = outcome.error) }
            }
        }
    }

    fun feedbackShown() {
        mutableState.update { it.copy(failure = null, addedToBudget = false) }
    }

    override fun onCleared() {
        mutableState.value.pdf?.pages?.close()
    }
}
