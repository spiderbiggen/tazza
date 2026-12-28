package com.spiderbiggen.tazza.domain.repositories

import com.spiderbiggen.tazza.domain.models.AuthToken
import kotlinx.coroutines.flow.Flow

/**
 * Where this device keeps its bearer token. Implementations use platform secure storage and must
 * never log the token. A token that cannot be read back (for example after a restore to another
 * device) is reported as absent.
 */
interface TokenStore {
    /** The token that is there now, and each time it changes. */
    val tokens: Flow<AuthToken?>

    suspend fun get(): AuthToken?

    suspend fun save(token: AuthToken)

    suspend fun clear()
}
