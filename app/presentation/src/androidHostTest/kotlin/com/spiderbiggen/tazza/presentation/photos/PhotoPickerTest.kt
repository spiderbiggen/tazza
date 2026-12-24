package com.spiderbiggen.tazza.presentation.photos

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.core.app.ActivityOptionsCompat
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class PhotoPickerTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val gallery = File(context.cacheDir, "gallery.png")
    private val taken = File(context.cacheDir, "photos/taken.jpg")
    private var hasApps = true
    private val picked = mutableListOf<ReadPhoto>()

    /** Stands in for the gallery and the camera app. */
    private val apps =
        object : ActivityResultRegistryOwner {
            override val activityResultRegistry =
                object : ActivityResultRegistry() {
                    override fun <I, O> onLaunch(
                        requestCode: Int,
                        contract: ActivityResultContract<I, O>,
                        input: I,
                        options: ActivityOptionsCompat?,
                    ) {
                        if (!hasApps) throw ActivityNotFoundException()
                        if (contract is TakePicture) {
                            photo(2000, 3000, taken, Bitmap.CompressFormat.JPEG)
                            dispatchResult(requestCode, true)
                        } else {
                            dispatchResult(requestCode, Uri.fromFile(gallery))
                        }
                    }
                }
        }

    private fun photo(
        width: Int,
        height: Int,
        file: File,
        format: Bitmap.CompressFormat = Bitmap.CompressFormat.PNG,
    ) {
        val photo = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        file.outputStream().use { photo.compress(format, 90, it) }
    }

    private fun ComposeUiTest.picker(hasCamera: Boolean = true): PhotoPicker {
        shadowOf(context.packageManager)
            .setSystemFeature(PackageManager.FEATURE_CAMERA_ANY, hasCamera)
        var picker: PhotoPicker? = null
        setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides apps) {
                picker = rememberPhotoPicker { picked += it }
            }
        }
        waitForIdle()
        return assertNotNull(picker)
    }

    /** Robolectric cannot decode images there, and FileProvider does not know its paths. */
    private fun skipOnWindows() = assumeTrue(File.separatorChar == '/')

    /** Width and height of the file that is uploaded. */
    private fun sizeOf(read: ReadPhoto): Pair<Int, Int> = runBlocking {
        val file = assertNotNull(read())
        assertEquals("WEBP", file.decodeToString(8, 12))
        BitmapFactory.decodeByteArray(file, 0, file.size).let { it.width to it.height }
    }

    @Test
    fun `given a large photo when read then it is made to fit 1024 pixels`() {
        skipOnWindows()
        photo(3000, 1500, gallery)

        assertEquals(1024 to 512, sizeOf { readPhoto(context, Uri.fromFile(gallery)) })
    }

    @Test
    fun `given a small photo when read then it is not enlarged`() {
        skipOnWindows()
        photo(300, 200, gallery)

        assertEquals(300 to 200, sizeOf { readPhoto(context, Uri.fromFile(gallery)) })
    }

    @Test
    fun `given a camera when a photo is taken then its file is not left behind`() =
        runComposeUiTest {
            skipOnWindows()
            val picker = picker()

            runOnUiThread { assertNotNull(picker.take)() }

            val (width, height) = sizeOf(picked.single())
            assertEquals(1024, height)
            assertEquals(683, width, "about two thirds")
            assertFalse(taken.exists())
        }

    @Test
    fun `given a file that is no photo when chosen then there is nothing to upload`() =
        runComposeUiTest {
            gallery.writeText("text")
            val picker = picker()

            runOnUiThread { picker.choose() }

            assertNull(runBlocking { picked.single()() })
        }

    @Test
    fun `given no camera or gallery when asked then nothing happens`() = runComposeUiTest {
        hasApps = false
        val picker = picker(hasCamera = false)

        assertNull(picker.take)
        runOnUiThread { picker.choose() }

        assertEquals(0, picked.size)
    }
}
