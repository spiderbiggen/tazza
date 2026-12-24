package com.spiderbiggen.tazza.presentation.photos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlin.coroutines.resume
import kotlinx.browser.document
import kotlinx.coroutines.suspendCancellableCoroutine
import org.khronos.webgl.ArrayBuffer
import org.khronos.webgl.Int8Array
import org.khronos.webgl.toByteArray
import org.w3c.dom.HTMLInputElement
import org.w3c.files.File
import org.w3c.files.FileReader
import org.w3c.files.get

/** Uses the file dialog of the browser. The server shrinks the photo. */
@Composable
internal actual fun rememberPhotoPicker(onPicked: (ReadPhoto) -> Unit): PhotoPicker {
    val currentOnPicked by rememberUpdatedState(onPicked)
    return remember {
        PhotoPicker(
            choose = {
                val input = document.createElement("input") as HTMLInputElement
                input.type = "file"
                input.accept = "image/jpeg,image/png,image/webp"
                input.onchange = {
                    input.files?.get(0)?.let { file -> currentOnPicked { file.read() } }
                }
                input.click()
            }
        )
    }
}

private suspend fun File.read(): ByteArray? = suspendCancellableCoroutine { continuation ->
    val reader = FileReader()
    reader.onloadend = {
        val content = reader.result as? ArrayBuffer
        continuation.resume(content?.let { Int8Array(it).toByteArray() })
    }
    reader.readAsArrayBuffer(this)
}
