package com.nunziotech.koradest.core.data

import android.database.sqlite.SQLiteException
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import java.io.IOException
import java.security.GeneralSecurityException

internal inline fun <T> guardedStorage(block: () -> T): Outcome<T> =
    try {
        Outcome.Success(block())
    } catch (_: SQLiteException) {
        Outcome.Failure(AppError.Storage)
    } catch (_: IllegalStateException) {
        Outcome.Failure(AppError.Storage)
    } catch (_: IOException) {
        Outcome.Failure(AppError.Storage)
    } catch (_: GeneralSecurityException) {
        Outcome.Failure(AppError.Security)
    }
