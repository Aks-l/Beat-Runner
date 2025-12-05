package com.bpmrun.core.common.result

/**
 * A sealed interface representing the result of an operation that can succeed, fail, or be loading.
 *
 * Use this to wrap operations that may fail (network, database, sensors) to provide
 * consistent error handling across the app.
 *
 * @param T The type of data contained in a successful result.
 *
 * @see Success Represents a successful operation with data.
 * @see Error Represents a failed operation with an exception.
 * @see Loading Represents an operation in progress.
 */
sealed interface Result<out T> {
    /**
     * Represents a successful result containing [data].
     *
     * @param T The type of the successful data.
     * @property data The result data from the successful operation.
     */
    data class Success<T>(val data: T) : Result<T>

    /**
     * Represents a failed result containing an [exception].
     *
     * @property exception The throwable that caused the failure.
     */
    data class Error(val exception: Throwable) : Result<Nothing>

    /**
     * Represents an operation that is currently in progress.
     */
    object Loading : Result<Nothing>
}

/**
 * Executes [action] if this result is [Result.Success].
 *
 * @param action The action to execute with the success data.
 * @return This result for chaining.
 */
inline fun <T> Result<T>.onSuccess(action: (T) -> Unit): Result<T> {
    if (this is Result.Success) action(data)
    return this
}

/**
 * Executes [action] if this result is [Result.Error].
 *
 * @param action The action to execute with the exception.
 * @return This result for chaining.
 */
inline fun <T> Result<T>.onError(action: (Throwable) -> Unit): Result<T> {
    if (this is Result.Error) action(exception)
    return this
}

/**
 * Executes [action] if this result is [Result.Loading].
 *
 * @param action The action to execute while loading.
 * @return This result for chaining.
 */
inline fun <T> Result<T>.onLoading(action: () -> Unit): Result<T> {
    if (this is Result.Loading) action()
    return this
}
