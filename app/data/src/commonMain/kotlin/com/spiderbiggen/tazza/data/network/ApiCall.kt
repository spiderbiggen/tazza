package com.spiderbiggen.tazza.data.network

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.data.api.infrastructure.HttpResponse
import com.spiderbiggen.tazza.domain.models.DomainError
import io.ktor.serialization.ContentConvertException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.SerializationException

private const val HTTP_UNAUTHORIZED = 401
private const val HTTP_FORBIDDEN = 403
private const val HTTP_NOT_FOUND = 404
private const val HTTP_CLIENT_ERROR = 400
private const val HTTP_SERVER_ERROR = 500

/**
 * Runs a generated client [call] and maps the outcome to the domain: a 2xx body is mapped with
 * [transform], other statuses and transport failures become a [DomainError]. Only cancellation
 * escapes as an exception.
 */
internal suspend fun <A : Any, B> apiCall(
    call: suspend () -> HttpResponse<A>,
    transform: (A) -> B,
): Either<DomainError, B> =
    try {
        val response = call()
        if (response.success) transform(response.body()).right()
        else response.status.toError().left()
    } catch (e: CancellationException) {
        throw e
    } catch (e: ContentConvertException) {
        DomainError.Unexpected(e).left()
    } catch (e: SerializationException) {
        DomainError.Unexpected(e).left()
    } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
        DomainError.Unavailable(e).left()
    }

internal fun Int.toError(): DomainError =
    when (this) {
        HTTP_UNAUTHORIZED -> DomainError.Unauthorized
        HTTP_FORBIDDEN -> DomainError.Forbidden
        HTTP_NOT_FOUND -> DomainError.NotFound
        in HTTP_CLIENT_ERROR until HTTP_SERVER_ERROR -> DomainError.Invalid("HTTP $this")
        else -> DomainError.Unavailable()
    }
