package com.nunziotech.koradest.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.nunziotech.koradest.core.designsystem.R
import com.nunziotech.koradest.core.model.AppError

@Composable
fun AppError.message(): String = stringResource(
    when (this) {
        AppError.Network -> R.string.ds_err_network
        AppError.Unauthorized -> R.string.ds_err_unauthorized
        AppError.Parsing -> R.string.ds_err_parsing
        AppError.Unavailable -> R.string.ds_err_unavailable
        AppError.Storage -> R.string.ds_err_storage
        AppError.Security -> R.string.ds_err_security
        AppError.ConsentMissing -> R.string.ds_err_consent
        is AppError.Validation -> R.string.ds_err_validation
        is AppError.Server -> R.string.ds_err_server
    },
)
