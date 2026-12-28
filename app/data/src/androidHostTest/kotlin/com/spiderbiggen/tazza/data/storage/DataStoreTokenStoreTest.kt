package com.spiderbiggen.tazza.data.storage

import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.spiderbiggen.tazza.domain.models.AuthToken
import com.spiderbiggen.tazza.domain.models.TokenId
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assume.assumeFalse

class DataStoreTokenStoreTest {
    private lateinit var dir: File
    private lateinit var scope: CoroutineScope
    private val token = AuthToken(TokenId("t1"), "s3cret-token")

    @BeforeTest
    fun setUp() {
        AeadConfig.register()
        dir = File.createTempFile("tazza-token", "").also { it.delete() }.apply { mkdirs() }
        scope = CoroutineScope(Job() + Dispatchers.IO)
    }

    @AfterTest
    fun tearDown() {
        scope.cancel()
        dir.deleteRecursively()
    }

    private fun newAead(): Aead =
        KeysetHandle.generateNew(KeyTemplates.get("AES256_GCM"))
            .getPrimitive(RegistryConfiguration.get(), Aead::class.java)

    // DataStore replaces its file with File.renameTo, which fails on Windows once the file exists.
    private fun assumeFileReplacementWorks() =
        assumeFalse(
            "DataStore cannot replace files on Windows",
            System.getProperty("os.name").startsWith("Windows"),
        )

    private fun store(file: File, aead: Aead, scope: CoroutineScope = this.scope) =
        DataStoreTokenStore(createEncryptedTokenDataStore(file, aead, scope))

    @Test
    fun `given a saved token when read back then it is returned`() = runTest {
        val store = store(File(dir, "token"), newAead())

        store.save(token)

        assertEquals(token, store.get())
    }

    @Test
    fun `given no file when reading then there is no token`() = runTest {
        assertNull(store(File(dir, "token"), newAead()).get())
    }

    @Test
    fun `given a saved token when clearing then it is gone`() = runTest {
        assumeFileReplacementWorks()
        val store = store(File(dir, "token"), newAead())
        store.save(token)

        store.clear()

        assertNull(store.get())
    }

    @Test
    fun `given a saved token when the file is read then the secret is not in plain text`() =
        runTest {
            val file = File(dir, "token")
            store(file, newAead()).save(token)

            val bytes = file.readBytes()

            assertTrue(bytes.isNotEmpty())
            assertFalse(bytes.decodeToString().contains("s3cret-token"))
        }

    @Test
    fun `given the key is lost when reading then it is logged out and a new token can be saved`() =
        runTest {
            assumeFileReplacementWorks()
            val file = File(dir, "token")
            val first = CoroutineScope(Job() + Dispatchers.IO)
            store(file, newAead(), first).save(token)
            // DataStore only lets go of the file once the scope has completed.
            first.coroutineContext.job.cancelAndJoin()

            val withOtherKey = store(file, newAead())
            assertNull(withOtherKey.get())

            withOtherKey.save(token)
            assertEquals(token, withOtherKey.get())
        }

    @Test
    fun `given an observer when a token is saved then it sees that`() = runTest {
        val store = store(File(dir, "token"), newAead())
        val seen = Channel<AuthToken?>(Channel.UNLIMITED)
        val observing = launch { store.tokens.collect(seen::send) }
        assertNull(seen.receive())

        store.save(token)

        assertEquals(token, seen.receive())
        observing.cancel()
    }

    @Test
    fun `given a file that cannot be read when observed then there is no token`() = runTest {
        // A directory gives an IOException, which is not the same as a damaged file.
        val file = File(dir, "token").apply { mkdirs() }

        assertNull(store(file, newAead()).tokens.first())
    }

    @Test
    fun `given a damaged file when reading then there is no token`() = runTest {
        val file = File(dir, "token").apply { writeBytes(byteArrayOf(1, 2, 3, 4, 5)) }

        assertNull(store(file, newAead()).get())
    }
}
