package com.nunziotech.koradest.core.model

sealed interface AppError {
    data object Network : AppError
    data object Unauthorized : AppError
    data object Parsing : AppError
    data object Storage : AppError
    data object Security : AppError
    data object Unavailable : AppError
    data object ConsentMissing : AppError
    data class Validation(val field: String) : AppError
    data class Server(val statusCode: Int) : AppError
}

sealed interface Outcome<out T> {
    data class Success<out T>(val value: T) : Outcome<T>
    data class Failure(val error: AppError) : Outcome<Nothing>
}

inline fun <T, R> Outcome<T>.map(transform: (T) -> R): Outcome<R> = when (this) {
    is Outcome.Success -> Outcome.Success(transform(value))
    is Outcome.Failure -> this
}

inline fun <T> Outcome<T>.onFailure(action: (AppError) -> Unit): Outcome<T> {
    if (this is Outcome.Failure) action(error)
    return this
}

fun <T> Outcome<T>.getOrNull(): T? = (this as? Outcome.Success)?.value
