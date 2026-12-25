package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.User
import kotlinx.coroutines.flow.SharedFlow

/** Logs this device in and out of the API. */
interface AuthRepository {
    /** Emits after each successful [login]. */
    val logins: SharedFlow<Unit>

    /**
     * True when this device has a login, or may have one. The server may still reject it, for
     * example once revoked.
     */
    suspend fun isLoggedIn(): Boolean

    /** The user this device is logged in as. */
    suspend fun getUser(): Either<DomainError, User>

    /**
     * Exchanges the credentials for a login labelled with [deviceName] and keeps it. A wrong
     * password gives [DomainError.Unauthorized] and stores nothing.
     */
    suspend fun login(
        username: String,
        password: String,
        deviceName: String,
    ): Either<DomainError, Unit>

    /**
     * Revokes the stored token on the server and always clears it locally, so a failure to reach
     * the server still logs this device out; the error is returned so the caller can say so. A
     * token the server no longer knows (401 or 404) counts as revoked. In a browser only the server
     * can end the login, so after an error [isLoggedIn] is still true.
     */
    suspend fun logout(): Either<DomainError, Unit>
}
