package com.spiderbiggen.tazza.presentation.photos

import androidx.compose.runtime.Composable

/** Lets the user [choose] a photo or [take] one. [take] is null when that is not possible. */
internal class PhotoPicker(val choose: () -> Unit = {}, val take: (() -> Unit)? = null)

/** The [PhotoPicker] of the platform. [onPicked] gets what the user picked, if anything. */
@Composable internal expect fun rememberPhotoPicker(onPicked: (ReadPhoto) -> Unit): PhotoPicker
