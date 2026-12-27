package pion.tech.composebase.data.remote

import kotlinx.coroutines.CancellationException
import pion.tech.composebase.domain.model.AppError
import pion.tech.composebase.domain.model.AppException
import retrofit2.HttpException
import java.io.IOException

/**
 * Runs one Retrofit call and maps its failures to [AppException].
 * A response body that does not match the DTO becomes [AppError.Unknown].
 * Every repository calls the API through this function, so the layers above never see Retrofit types.
 */
internal suspend fun <T> apiCall(block: suspend () -> T): T =
    try {
        block()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (http: HttpException) {
        throw AppException(AppError.Server(http.code()), http)
    } catch (io: IOException) {
        throw AppException(AppError.Network, io)
    } catch (other: Exception) {
        throw AppException(AppError.Unknown, other)
    }
