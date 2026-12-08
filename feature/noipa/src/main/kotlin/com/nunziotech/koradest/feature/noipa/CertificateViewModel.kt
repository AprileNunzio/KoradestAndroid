package com.nunziotech.koradest.feature.noipa

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.usecase.GetCertificatePdfUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.TaxCertificate
import com.nunziotech.koradest.feature.noipa.pdf.PdfDocumentView
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class CertificateState(
    val pdf: PdfDocumentView? = null,
    val loading: Boolean = false,
    val failure: AppError? = null,
)

@HiltViewModel
internal class CertificateViewModel @Inject constructor(
    private val getPdf: GetCertificatePdfUseCase,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val mutableState = MutableStateFlow(CertificateState())
    val state: StateFlow<CertificateState> = mutableState.asStateFlow()

    fun load(certificate: TaxCertificate) {
        if (mutableState.value.loading || mutableState.value.pdf != null) return
        mutableState.update { it.copy(loading = true, failure = null) }
        viewModelScope.launch {
            when (val outcome = getPdf(certificate)) {
                is Outcome.Success -> {
                    val pages = PdfPages.open(context, outcome.value)
                    val document = pages?.let { PdfDocumentView(it, outcome.value, "cu-${certificate.taxYear}.pdf") }
                    mutableState.update {
                        it.copy(loading = false, pdf = document, failure = if (document == null) AppError.Parsing else null)
                    }
                }
                is Outcome.Failure -> mutableState.update { it.copy(loading = false, failure = outcome.error) }
            }
        }
    }

    override fun onCleared() {
        mutableState.value.pdf?.pages?.close()
    }
}
