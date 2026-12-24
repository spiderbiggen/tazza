package com.spiderbiggen.tazza.data.offline

import com.spiderbiggen.tazza.domain.models.DomainError

/**
 * True when the same request can succeed later, because the server cannot be reached or got too
 * many of them. It says nothing about the request, so an edit must not be dropped for it.
 */
internal val DomainError.isTemporary: Boolean
    get() = this is DomainError.Unavailable || this == DomainError.TooManyRequests
