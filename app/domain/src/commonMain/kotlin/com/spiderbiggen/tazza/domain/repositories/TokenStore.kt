package com.spiderbiggen.tazza.domain.repositories

import com.spiderbiggen.tazza.domain.models.AuthToken

/**
 * Where this device keeps its bearer token. Implementations use platform secure storage and must
 * never log the token. A token that cannot be read back (for example after a restore to another
 * device) is reported as absent.
 */
interface TokenStore {
    suspend fun get(): AuthToken?

    suspend fun save(token: AuthToken)

    suspend fun clear()
}
