package com.spiderbiggen.tazza.presentation

import com.spiderbiggen.tazza.domain.models.DomainError

/** What a screen tells the user about a failure. It never carries the technical cause. */
internal enum class ErrorMessage {
    Unavailable,
    BeanNotFound,
    BagNotFound,
    GearNotFound,
    LoginExpired,
    WrongCredentials,
    Unknown,
}

/**
 * Maps an error to what the user is told. Pass [notFound] when a missing row has a message of its
 * own.
 */
internal fun DomainError.toErrorMessage(
    notFound: ErrorMessage = ErrorMessage.Unknown
): ErrorMessage =
    when (this) {
        is DomainError.Unavailable -> ErrorMessage.Unavailable
        DomainError.NotFound -> notFound
        DomainError.Unauthorized,
        DomainError.Forbidden,
        is DomainError.Invalid,
        is DomainError.Unexpected -> ErrorMessage.Unknown
    }

/**
 * Like [toErrorMessage], for requests that need a login: the server no longer accepts the token.
 */
internal fun DomainError.toPersonalErrorMessage(
    notFound: ErrorMessage = ErrorMessage.Unknown
): ErrorMessage =
    if (this == DomainError.Unauthorized) ErrorMessage.LoginExpired else toErrorMessage(notFound)
