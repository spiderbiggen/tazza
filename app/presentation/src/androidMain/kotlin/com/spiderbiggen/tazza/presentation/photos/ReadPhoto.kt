package com.spiderbiggen.tazza.presentation.photos

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Precision
import coil3.size.Scale
import coil3.toBitmap
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads the photo at [uri], upright and small enough for the server. Null when it is not a photo
 * that the phone can read.
 */
internal suspend fun readPhoto(context: Context, uri: Uri): ByteArray? {
    val request =
        ImageRequest.Builder(context)
            .data(uri)
            .size(MAX_SIDE)
            .scale(Scale.FIT)
            // Never enlarges a small photo.
            .precision(Precision.INEXACT)
            // The pixels of a hardware bitmap cannot be read.
            .allowHardware(false)
            // Another photo can have the same address later.
            .memoryCachePolicy(CachePolicy.DISABLED)
            .build()
    val result = SingletonImageLoader.get(context).execute(request)
    return (result as? SuccessResult)?.let { encode(it.image.toBitmap()) }
}

private suspend fun encode(photo: Bitmap): ByteArray =
    withContext(Dispatchers.Default) {
        ByteArrayOutputStream().also { photo.compress(webp(), QUALITY, it) }.toByteArray()
    }

/** Keeps transparency, unlike JPEG. */
private fun webp(): Bitmap.CompressFormat =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY
    else @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP

/** The largest size the server keeps. */
private const val MAX_SIDE = 1024

/** High, because the server compresses it again. */
private const val QUALITY = 95
