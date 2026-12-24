package com.spiderbiggen.tazza.presentation.scan

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/** How a scan ended. */
internal sealed interface ScanResult {
    data class Scanned(val barcode: String) : ScanResult

    data object Cancelled : ScanResult

    data object Failed : ScanResult
}

/** Scans the barcode of a bag, on a screen of its own. */
internal fun interface BarcodeScanner {
    suspend fun scan(): ScanResult
}

/** The scanner of the device. Without one there are no buttons to scan. */
internal val LocalBarcodeScanner = staticCompositionLocalOf<BarcodeScanner?> { null }

/** The [BarcodeScanner] of the platform, or null when it has none. */
@Composable internal expect fun rememberBarcodeScanner(): BarcodeScanner?
