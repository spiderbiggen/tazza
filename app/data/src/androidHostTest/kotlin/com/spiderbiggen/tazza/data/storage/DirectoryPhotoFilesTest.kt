package com.spiderbiggen.tazza.data.storage

import java.io.File
import java.net.URI
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertNull
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DirectoryPhotoFilesTest {
    private val files = DirectoryPhotoFiles(RuntimeEnvironment.getApplication())
    private val content = byteArrayOf(1, 2)

    @Test
    fun `given a file when saved then it can be read and is at its url`() = runTest {
        files.save("a", content)

        assertContentEquals(content, files.read("a"))
        assertContentEquals(content, File(URI(files.url("a"))).readBytes())
    }

    @Test
    fun `given a file when deleted then it is gone`() = runTest {
        files.save("a", content)
        files.delete("a")

        assertNull(files.read("a"))
    }

    @Test
    fun `given files when the old ones are deleted then the others stay`() = runTest {
        files.deleteBefore(Instant.DISTANT_FUTURE)
        files.save("a", content)

        files.deleteBefore(Clock.System.now() - 1.days)
        assertContentEquals(content, files.read("a"))

        files.deleteBefore(Instant.DISTANT_FUTURE)
        assertNull(files.read("a"))
    }
}
