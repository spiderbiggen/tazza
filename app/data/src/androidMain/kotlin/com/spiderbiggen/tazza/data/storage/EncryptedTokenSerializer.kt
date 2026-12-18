package com.spiderbiggen.tazza.data.storage

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import com.google.crypto.tink.Aead
import com.spiderbiggen.tazza.domain.models.AuthToken
import com.spiderbiggen.tazza.domain.models.TokenId
import java.io.InputStream
import java.io.OutputStream
import java.security.GeneralSecurityException
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * DataStore serializer that keeps the token encrypted on disk with [aead]. An empty file is no
 * token. A file that cannot be decrypted or parsed (the Keystore key is gone, the file is damaged)
 * raises [CorruptionException], which the store's corruption handler turns into "no token".
 */
internal class EncryptedTokenSerializer(private val aead: Aead) : Serializer<AuthToken?> {
    override val defaultValue: AuthToken? = null

    override suspend fun readFrom(input: InputStream): AuthToken? {
        val bytes = input.readBytes()
        if (bytes.isEmpty()) return null
        return try {
            val plain = aead.decrypt(bytes, ASSOCIATED_DATA)
            val stored = Json.decodeFromString<StoredToken>(plain.decodeToString())
            AuthToken(TokenId(stored.id), stored.secret)
        } catch (e: GeneralSecurityException) {
            throw CorruptionException(UNREADABLE, e)
        } catch (@Suppress("SwallowedException") e: SerializationException) {
            // The decode error can quote the plaintext, so it is not passed on.
            throw CorruptionException(UNREADABLE)
        }
    }

    override suspend fun writeTo(t: AuthToken?, output: OutputStream) {
        if (t == null) return
        val plain = Json.encodeToString(StoredToken(t.id.value, t.secret)).encodeToByteArray()
        output.write(aead.encrypt(plain, ASSOCIATED_DATA))
    }

    @Serializable private class StoredToken(val id: String, val secret: String)

    private companion object {
        val ASSOCIATED_DATA = "tazza.auth-token.v1".encodeToByteArray()
        const val UNREADABLE = "The stored token could not be read"
    }
}
