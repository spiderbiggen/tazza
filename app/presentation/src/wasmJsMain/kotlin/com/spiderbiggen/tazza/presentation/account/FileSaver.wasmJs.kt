@file:OptIn(ExperimentalWasmJsInterop::class)

package com.spiderbiggen.tazza.presentation.account

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import com.spiderbiggen.tazza.domain.repositories.ExportKind
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.toJsArray
import kotlinx.browser.document
import org.khronos.webgl.toInt8Array
import org.w3c.dom.HTMLAnchorElement
import org.w3c.dom.url.URL
import org.w3c.files.Blob
import org.w3c.files.BlobPropertyBag

/** Downloads the file, so the browser decides where it goes. */
@Composable
internal actual fun rememberFileSaver(onChosen: (ExportKind, SavedFile) -> Unit): FileSaver {
    val currentOnChosen by rememberUpdatedState(onChosen)
    return remember { { kind, name -> currentOnChosen(kind, Download(name, kind.mimeType)) } }
}

/** Keeps the parts in memory until the file is complete. */
private class Download(private val name: String, private val type: String) : SavedFile {
    private val parts = mutableListOf<ByteArray>()

    override suspend fun write(part: ByteArray) {
        parts += part
    }

    override suspend fun close(isComplete: Boolean) {
        if (!isComplete) return
        val content = parts.map<ByteArray, JsAny?> { it.toInt8Array() }.toJsArray()
        val url = URL.createObjectURL(Blob(content, BlobPropertyBag(type = type)))
        val link = document.createElement("a") as HTMLAnchorElement
        link.href = url
        link.download = name
        link.click()
        URL.revokeObjectURL(url)
    }
}
