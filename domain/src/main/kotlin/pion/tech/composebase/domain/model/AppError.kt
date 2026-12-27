package pion.tech.composebase.domain.model

/** Every failure the UI can explain to the user. */
sealed interface AppError {
    /** No connection, timeout or a dropped connection. */
    data object Network : AppError

    /** The server answered with a non-2xx status. */
    data class Server(val code: Int) : AppError

    data object Unknown : AppError
}

/** The only exception type repositories throw on an expected failure. */
class AppException(val error: AppError, cause: Throwable? = null) : Exception(error.toString(), cause)

fun Throwable.toAppError(): AppError = (this as? AppException)?.error ?: AppError.Unknown
