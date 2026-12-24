package com.spiderbiggen.tazza.data.storage

import android.content.Context
import android.net.Uri
import com.spiderbiggen.tazza.data.offline.PhotoFiles
import java.io.File
import kotlin.time.Instant
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** [PhotoFiles] in a directory of the app, `waiting_photos`. The backup rules leave it out. */
class DirectoryPhotoFiles(
    context: Context,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : PhotoFiles {
    private val directory = File(context.applicationContext.filesDir, "waiting_photos")

    override suspend fun save(name: String, content: ByteArray) =
        withContext(dispatcher) {
            directory.mkdirs()
            file(name).writeBytes(content)
        }

    override suspend fun read(name: String): ByteArray? =
        withContext(dispatcher) { file(name).takeIf { it.isFile }?.readBytes() }

    override suspend fun delete(name: String) {
        withContext(dispatcher) { file(name).delete() }
    }

    override suspend fun deleteBefore(time: Instant) =
        withContext(dispatcher) {
            directory
                .listFiles()
                .orEmpty()
                .filter { it.lastModified() < time.toEpochMilliseconds() }
                .forEach { it.delete() }
        }

    override fun url(name: String): String = Uri.fromFile(file(name)).toString()

    private fun file(name: String) = File(directory, name)
}
