package com.spiderbiggen.tazza.data.storage

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import com.google.crypto.tink.Aead
import com.spiderbiggen.tazza.domain.models.AuthToken
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first

/** [TokenStore] on a [DataStore] whose file is encrypted, see [createEncryptedTokenDataStore]. */
internal class DataStoreTokenStore(private val dataStore: DataStore<AuthToken?>) : TokenStore {
    // A file that cannot be read at all counts as no token.
    override val tokens: Flow<AuthToken?> =
        dataStore.data.catch { e -> if (e is IOException) emit(null) else throw e }

    override suspend fun get(): AuthToken? = tokens.first()

    override suspend fun save(token: AuthToken) {
        dataStore.updateData { token }
    }

    override suspend fun clear() {
        dataStore.updateData { null }
    }
}

/**
 * Creates the DataStore for the token in [file], encrypted with [aead]. A file that cannot be
 * decrypted is replaced by an empty one, so the user is logged out instead of the app failing.
 * There must be only one instance per file.
 */
internal fun createEncryptedTokenDataStore(
    file: File,
    aead: Aead,
    scope: CoroutineScope,
): DataStore<AuthToken?> =
    DataStoreFactory.create(
        serializer = EncryptedTokenSerializer(aead),
        corruptionHandler = ReplaceFileCorruptionHandler { null },
        scope = scope,
        produceFile = { file },
    )
