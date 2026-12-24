package com.spiderbiggen.tazza.data.offline

import kotlin.time.Instant

/** The files of photos that wait to be uploaded. An entry point binds it. */
interface PhotoFiles {
    suspend fun save(name: String, content: ByteArray)

    /** The content, or null when there is no such file. */
    suspend fun read(name: String): ByteArray?

    suspend fun delete(name: String)

    /** Deletes the files that were saved before [time]. */
    suspend fun deleteBefore(time: Instant)

    /** Where the image loader finds the file. */
    fun url(name: String): String
}

/** Sees to it that the edits that wait are sent when the app may be closed. */
fun interface SendLater {
    fun schedule()
}
