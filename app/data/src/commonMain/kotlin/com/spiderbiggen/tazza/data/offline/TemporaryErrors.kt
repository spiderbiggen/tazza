package com.spiderbiggen.tazza.data.offline

import com.spiderbiggen.tazza.domain.models.DomainError

/**
 * True when the same request can succeed later, because the server cannot be reached or got too
 * many of them. It says nothing about the request, so an edit must not be dropped for it.
 */
internal val DomainError.isTemporary: Boolean
    get() = this is DomainError.Unavailable || this == DomainError.TooManyRequests

/**
 * True when an edit that got this error has to wait: it can still be sent, perhaps after a login.
 */
internal val DomainError.keepsEdit: Boolean
    get() = isTemporary || this == DomainError.Unauthorized
