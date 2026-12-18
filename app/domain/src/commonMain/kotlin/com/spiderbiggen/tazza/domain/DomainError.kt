package com.spiderbiggen.tazza.domain

/** Why a repository operation failed. Repositories return these on the left of an `Either`. */
sealed interface DomainError {
    /** The request needs a valid login, or the stored token was rejected (HTTP 401). */
    data object Unauthorized : DomainError

    /** The user is logged in but may not do this (HTTP 403). */
    data object Forbidden : DomainError

    /** The requested item does not exist (HTTP 404). */
    data object NotFound : DomainError

    /** The server rejected the request as invalid (other HTTP 4xx); [message] is for developers. */
    data class Invalid(val message: String) : DomainError

    /** The server could not be reached or failed (network error or HTTP 5xx). */
    data object Unavailable : DomainError
}
