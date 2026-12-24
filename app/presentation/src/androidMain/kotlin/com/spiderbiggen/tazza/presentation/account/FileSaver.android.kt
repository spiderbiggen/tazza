package com.spiderbiggen.tazza.presentation.account

import android.content.ActivityNotFoundException
import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.spiderbiggen.tazza.domain.repositories.ExportKind
import java.io.IOException
import java.io.OutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Uses the file dialog of the system, which gives access to only the chosen file. */
@Composable
internal actual fun rememberFileSaver(onChosen: (ExportKind, SavedFile) -> Unit): FileSaver {
    val content = LocalContext.current.applicationContext.contentResolver
    val currentOnChosen by rememberUpdatedState(onChosen)
    // The kinds never change, so neither does the order of these.
    val launchers =
        ExportKind.entries.associateWith { kind ->
            rememberLauncherForActivityResult(CreateDocument(kind.mimeType)) { uri ->
                if (uri != null) currentOnChosen(kind, Document(content, uri))
            }
        }
    return { kind, name ->
        try {
            launchers.getValue(kind).launch(name)
        } catch (_: ActivityNotFoundException) {
            // A device without a file dialog does nothing, like one whose user cancels.
        }
    }
}

/** The file at [uri]. It is opened at the first part, so until then an older one stays whole. */
internal class Document(private val content: ContentResolver, private val uri: Uri) : SavedFile {
    private var stream: OutputStream? = null

    override suspend fun write(part: ByteArray) =
        withContext(Dispatchers.IO) { (stream ?: open().also { stream = it }).write(part) }

    private fun open(): OutputStream =
        content.openOutputStream(uri, "wt") ?: throw IOException("the file cannot be opened")

    override suspend fun close(isComplete: Boolean) =
        withContext(Dispatchers.IO) {
            try {
                stream?.close()
            } catch (e: IOException) {
                // The last part may be missing.
                delete()
                throw e
            }
            if (!isComplete && (stream != null || isEmpty())) delete()
        }

    private fun isEmpty(): Boolean =
        try {
            content.openInputStream(uri)?.use { it.read() < 0 } ?: false
        } catch (_: IOException) {
            false
        }

    private fun delete() {
        try {
            DocumentsContract.deleteDocument(content, uri)
        } catch (_: IOException) {
            // It is gone already.
        } catch (_: UnsupportedOperationException) {
            // This storage does not let apps delete.
        }
    }
}
