package com.nunziotech.koradest.feature.noipa.declarations

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.core.domain.usecase.GetPaymentSelfDeclarationPdfUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.core.model.PaymentSelfDeclaration
import com.nunziotech.koradest.feature.noipa.PdfPages
import com.nunziotech.koradest.feature.noipa.pdf.PdfDocumentView
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class SelfDeclarationState(
    val pdf: PdfDocumentView? = null,
    val loading: Boolean = false,
    val failure: AppError? = null,
)

@HiltViewModel
internal class SelfDeclarationViewModel @Inject constructor(
    private val getPdf: GetPaymentSelfDeclarationPdfUseCase,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val mutableState = MutableStateFlow(SelfDeclarationState())
    val state: StateFlow<SelfDeclarationState> = mutableState.asStateFlow()

    fun load(declaration: PaymentSelfDeclaration) {
        if (mutableState.value.loading || mutableState.value.pdf != null) return
        mutableState.update { it.copy(loading = true, failure = null) }
        viewModelScope.launch {
            when (val outcome = getPdf(declaration)) {
                is Outcome.Success -> {
                    val pages = PdfPages.open(context, outcome.value)
                    val safeId = declaration.id.filter { it.isLetterOrDigit() || it == '-' || it == '_' }.take(24)
                    val document = pages?.let {
                        PdfDocumentView(it, outcome.value, "autodichiarazione-$safeId.pdf")
                    }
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
