package com.spiderbiggen.tazza.data.network

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.data.api.infrastructure.HttpResponse
import com.spiderbiggen.tazza.domain.models.DomainError
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.ContentConvertException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException

private const val HTTP_UNAUTHORIZED = 401
private const val HTTP_FORBIDDEN = 403
private const val HTTP_NOT_FOUND = 404
private const val HTTP_CONFLICT = 409
private const val HTTP_TOO_MANY_REQUESTS = 429
private const val HTTP_CLIENT_ERROR = 400
private const val HTTP_SERVER_ERROR = 500

/**
 * Runs a generated client [call] and maps the outcome to the domain: a 2xx body is mapped with
 * [transform], other statuses and transport failures become a [DomainError]. Only cancellation
 * escapes as an exception.
 *
 * With [redactDecodeErrors] a response that cannot be decoded yields an [DomainError.Unexpected]
 * whose cause carries no response text, for calls whose response holds a secret (the login token).
 */
internal suspend fun <A : Any, B> apiCall(
    call: suspend () -> HttpResponse<A>,
    redactDecodeErrors: Boolean = false,
    transform: (A) -> B,
): Either<DomainError, B> =
    catchFailures(redactDecodeErrors) {
        val response = call()
        if (response.success)
            withContext(Dispatchers.Default) { transform(response.body()) }.right()
        else response.toError().left()
    }

/** Turns what a request in [block] throws into a [DomainError], except cancellation. */
internal suspend fun <T> catchFailures(
    redactDecodeErrors: Boolean = false,
    block: suspend () -> Either<DomainError, T>,
): Either<DomainError, T> =
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: ContentConvertException) {
        decodeFailure(e, redactDecodeErrors).left()
    } catch (e: SerializationException) {
        decodeFailure(e, redactDecodeErrors).left()
    } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
        DomainError.Unavailable(e).left()
    } catch (@Suppress("TooGenericExceptionCaught") e: Error) {
        // Ktor's Js engine reports a failed fetch (server down, CORS) as a plain Error. Subclasses,
        // such as running out of memory, are not network failures.
        if (e::class != Error::class) throw e
        DomainError.Unavailable(e).left()
    }

/**
 * The API always explains a refusal in JSON. One without that is from something in front of it,
 * such as the firewall of a proxy, so the API never got the request.
 */
private fun HttpResponse<*>.toError(): DomainError {
    val isFromApi = response.contentType()?.match(ContentType.Application.Json) == true
    return if (status == HTTP_FORBIDDEN && !isFromApi) DomainError.Unavailable()
    else status.toError()
}

internal fun Int.toError(): DomainError =
    when (this) {
        HTTP_UNAUTHORIZED -> DomainError.Unauthorized
        HTTP_FORBIDDEN -> DomainError.Forbidden
        HTTP_NOT_FOUND -> DomainError.NotFound
        HTTP_CONFLICT -> DomainError.InUse
        HTTP_TOO_MANY_REQUESTS -> DomainError.TooManyRequests
        in HTTP_CLIENT_ERROR until HTTP_SERVER_ERROR -> DomainError.Invalid("HTTP $this")
        else -> DomainError.Unavailable()
    }

private fun decodeFailure(cause: Exception, redact: Boolean): DomainError =
    DomainError.Unexpected(if (redact) IllegalStateException(REDACTED_DECODE_ERROR) else cause)

private const val REDACTED_DECODE_ERROR = "The response could not be decoded; its content is hidden"
