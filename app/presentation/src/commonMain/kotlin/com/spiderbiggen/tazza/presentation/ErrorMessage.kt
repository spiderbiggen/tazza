package com.spiderbiggen.tazza.presentation

import com.spiderbiggen.tazza.domain.models.DomainError

/** What a screen tells the user about a failure. It never carries the technical cause. */
internal enum class ErrorMessage {
    Unavailable,
    BeanNotFound,
    LoginExpired,
    WrongCredentials,
    Unknown,
}

/** Maps errors that mean the same on every screen. */
internal fun DomainError.toErrorMessage(): ErrorMessage =
    when (this) {
        is DomainError.Unavailable -> ErrorMessage.Unavailable
        DomainError.Unauthorized,
        DomainError.Forbidden,
        DomainError.NotFound,
        is DomainError.Invalid,
        is DomainError.Unexpected -> ErrorMessage.Unknown
    }

/**
 * Like [toErrorMessage], for requests that need a login: the server no longer accepts the token.
 */
internal fun DomainError.toPersonalErrorMessage(): ErrorMessage =
    if (this == DomainError.Unauthorized) ErrorMessage.LoginExpired else toErrorMessage()
