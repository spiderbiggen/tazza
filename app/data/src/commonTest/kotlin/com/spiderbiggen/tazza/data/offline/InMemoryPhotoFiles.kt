package com.spiderbiggen.tazza.data.offline

import kotlin.time.Instant

/** Keeps files in memory, for tests. */
internal class InMemoryPhotoFiles(private val now: () -> Instant) : PhotoFiles {
    val files = mutableMapOf<String, Pair<Instant, ByteArray>>()

    override suspend fun save(name: String, content: ByteArray) {
        files[name] = now() to content
    }

    override suspend fun read(name: String) = files[name]?.second

    override suspend fun delete(name: String) {
        files.remove(name)
    }

    override suspend fun deleteBefore(time: Instant) {
        files.values.removeAll { (saved, _) -> saved < time }
    }

    override fun url(name: String) = "file:///$name"
}
