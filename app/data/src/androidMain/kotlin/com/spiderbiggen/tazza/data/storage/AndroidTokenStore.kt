package com.spiderbiggen.tazza.data.storage

import android.content.Context
import androidx.datastore.dataStoreFile
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Name of the DataStore file, relative to `filesDir/datastore`. Excluded from backups. */
const val TOKEN_FILE_NAME = "tazza_auth_token"

/**
 * Name of the shared preferences file that holds the wrapped Tink keyset. Excluded from backups.
 */
const val TOKEN_KEYSET_PREFS = "tazza_auth_token_keyset"

private const val KEYSET_NAME = "tazza_auth_token_keyset"
private const val MASTER_KEY_URI = "android-keystore://tazza_auth_token_master_key"

/**
 * Creates the [TokenStore] for Android: the token lives in a DataStore file encrypted with AES-256
 * GCM through Tink, whose keyset is wrapped by a key that never leaves the Android Keystore. Call
 * it once, for example from a Koin `single`. If the Keystore key is gone while the files are still
 * there (a restore onto a new device, a wiped lock screen), the old files are deleted and the user
 * is simply logged out. The `androidApp` backup rules exclude both files.
 */
fun createAndroidTokenStore(context: Context): TokenStore {
    val appContext = context.applicationContext
    val file = appContext.dataStoreFile(TOKEN_FILE_NAME)
    val aead =
        try {
            keystoreAead(appContext)
        } catch (@Suppress("SwallowedException") e: GeneralSecurityException) {
            resetStorage(appContext, file)
            keystoreAead(appContext)
        } catch (@Suppress("SwallowedException") e: IOException) {
            resetStorage(appContext, file)
            keystoreAead(appContext)
        }
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    return DataStoreTokenStore(createEncryptedTokenDataStore(file, aead, scope))
}

private fun keystoreAead(context: Context): Aead {
    AeadConfig.register()
    val handle =
        AndroidKeysetManager.Builder()
            .withSharedPref(context, KEYSET_NAME, TOKEN_KEYSET_PREFS)
            .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
            .withMasterKeyUri(MASTER_KEY_URI)
            .build()
            .keysetHandle
    return handle.getPrimitive(RegistryConfiguration.get(), Aead::class.java)
}

private fun resetStorage(context: Context, file: File) {
    context.getSharedPreferences(TOKEN_KEYSET_PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    // If the file cannot be deleted, empty it: an empty file reads as no token.
    if (!file.delete() && file.exists()) file.writeBytes(ByteArray(0))
}
