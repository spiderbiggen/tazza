package com.spiderbiggen.tazza.presentation.scan

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.google.mlkit.common.MlKitException
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

@Composable
internal actual fun rememberBarcodeScanner(): BarcodeScanner? {
    val context = LocalContext.current
    return remember(context) { BarcodeScanner { scanWithPlayServices(context) } }
}

/** Uses the scanner of Google Play services, which needs no permission for the camera. */
private suspend fun scanWithPlayServices(context: Context): ScanResult {
    // The codes that are on products.
    val options =
        GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
            )
            .enableAutoZoom()
            .build()
    return suspendCancellableCoroutine { continuation ->
        GmsBarcodeScanning.getClient(context, options)
            .startScan()
            .addOnSuccessListener { barcode ->
                val value = barcode.rawValue
                continuation.resume(
                    if (value == null) ScanResult.Failed else ScanResult.Scanned(value)
                )
            }
            .addOnCanceledListener { continuation.resume(ScanResult.Cancelled) }
            .addOnFailureListener { continuation.resume(it.toScanResult()) }
    }
}

/** The scanner reports that the user closed it as a failure too. */
internal fun Exception.toScanResult(): ScanResult =
    if (this is MlKitException && errorCode == MlKitException.CODE_SCANNER_CANCELLED) {
        ScanResult.Cancelled
    } else {
        ScanResult.Failed
    }
