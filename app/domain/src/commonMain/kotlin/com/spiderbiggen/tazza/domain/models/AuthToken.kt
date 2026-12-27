package com.spiderbiggen.tazza.domain.models

import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

/** Identifier of a device token on the server, needed to revoke it on logout. */
@JvmInline @Serializable value class TokenId(val value: String)

/** The bearer token issued for this device. [toString] hides the secret so it cannot be logged. */
data class AuthToken(val id: TokenId, val secret: String) {
    override fun toString(): String = "AuthToken(id=${id.value}, secret=<redacted>)"
}
