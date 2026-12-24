package com.spiderbiggen.tazza.domain.models

/** Why a repository operation failed. Repositories return these on the left of an `Either`. */
sealed interface DomainError {
    /** The request needs a valid login, or the stored token was rejected (HTTP 401). */
    data object Unauthorized : DomainError

    /** The user is logged in but may not do this (HTTP 403). */
    data object Forbidden : DomainError

    /** The requested item does not exist (HTTP 404). */
    data object NotFound : DomainError

    /** Something else still depends on what the request would remove (HTTP 409). */
    data object InUse : DomainError

    /** The server got too many of these requests and wants the user to wait (HTTP 429). */
    data object TooManyRequests : DomainError

    /** The server rejected the request as invalid (other HTTP 4xx); [message] is for developers. */
    data class Invalid(val message: String) : DomainError

    /**
     * The server could not be reached or failed (HTTP 5xx, or a network error). [cause] is the
     * underlying exception when there is one, for logging; it is null for a plain 5xx.
     */
    data class Unavailable(val cause: Throwable? = null) : DomainError

    /**
     * The server answered, but the response could not be understood (for example a body that does
     * not match the API contract). This is a bug in the app or the API, not something to retry.
     */
    data class Unexpected(val cause: Throwable) : DomainError
}
