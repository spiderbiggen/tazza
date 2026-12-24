package com.spiderbiggen.tazza.presentation.scan

import androidx.compose.runtime.Composable

/** A browser has no scanner that works everywhere. */
@Composable internal actual fun rememberBarcodeScanner(): BarcodeScanner? = null
