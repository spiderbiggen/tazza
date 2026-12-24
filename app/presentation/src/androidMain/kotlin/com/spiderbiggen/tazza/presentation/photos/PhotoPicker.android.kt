package com.spiderbiggen.tazza.presentation.photos

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.TakePicture
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File

/** Uses the photo picker and the camera app, which both need no permission. */
@Composable
internal actual fun rememberPhotoPicker(onPicked: (ReadPhoto) -> Unit): PhotoPicker {
    // Reading goes on after the screen is gone, so it must not hold on to the activity.
    val context = LocalContext.current.applicationContext
    val currentOnPicked by rememberUpdatedState(onPicked)
    val chooser =
        rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
            if (uri != null) currentOnPicked { readPhoto(context, uri) }
        }
    val camera =
        rememberLauncherForActivityResult(TakePicture()) { isTaken ->
            if (isTaken) currentOnPicked { readTakenPhoto(context) }
        }
    return remember(chooser, camera, context) {
        val hasCamera = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
        PhotoPicker(
            choose = {
                chooser.launchIfPossible(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
            },
            take = if (hasCamera) ({ camera.launchIfPossible(takenPhotoUri(context)) }) else null,
        )
    }
}

/** A device without an app for it does nothing, like one whose user cancels. */
private fun <T> ActivityResultLauncher<T>.launchIfPossible(input: T) {
    try {
        launch(input)
    } catch (_: ActivityNotFoundException) {
        // Nothing was started, so nothing is picked.
    }
}

private suspend fun readTakenPhoto(context: Context): ByteArray? =
    try {
        readPhoto(context, takenPhotoUri(context))
    } finally {
        takenPhoto(context).delete()
    }

private fun takenPhotoUri(context: Context): Uri {
    val file = takenPhoto(context)
    file.parentFile?.mkdirs()
    return FileProvider.getUriForFile(context, "${context.packageName}.photos", file)
}

/**
 * The file for the camera. It is always the same one, so it is found again after the system ended
 * the app.
 */
private fun takenPhoto(context: Context) = File(File(context.cacheDir, "photos"), "taken.jpg")
