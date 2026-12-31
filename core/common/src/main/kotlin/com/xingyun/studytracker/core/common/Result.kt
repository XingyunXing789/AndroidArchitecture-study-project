package com.xingyun.studytracker.core.common

import com.xingyun.studytracker.core.model.AppError

/**
 * Explicit result of an operation that can fail without throwing.
 *
 * Invariant: an instance is exactly one of [Success] or [Error].
 *
 * [Error] carries an [AppError] value, not a Throwable: the reason a write
 * failed is a domain fact (blank title, missing topic, storage), and the UI
 * layer translates that fact into a localized message.
 */
sealed interface Result<out T> {
    data class Success<out T>(val data: T) : Result<T>
    data class Error(val error: AppError) : Result<Nothing>
}

/** Returns the data on success, or null on error. */
fun <T> Result<T>.getOrNull(): T? = when (this) {
    is Result.Success -> data
    is Result.Error -> null
}

/** Transforms the success data; an error passes through unchanged. */
inline fun <T, R> Result<T>.map(transform: (T) -> R): Result<R> = when (this) {
    is Result.Success -> Result.Success(transform(data))
    is Result.Error -> this
}

/** Runs [action] only when this is a success. Returns the same result. */
inline fun <T> Result<T>.onSuccess(action: (T) -> Unit): Result<T> {
    if (this is Result.Success) action(data)
    return this
}
