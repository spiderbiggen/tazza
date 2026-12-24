package com.spiderbiggen.tazza.presentation.scan

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.spiderbiggen.tazza.design.components.TazzaScanButton
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.ok
import com.spiderbiggen.tazza.presentation.resources.scan_barcode
import com.spiderbiggen.tazza.presentation.resources.scan_failed
import com.spiderbiggen.tazza.presentation.resources.scan_failed_hint
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Button at the end of a field that scans a barcode. It says so when the scanner does not start.
 * There is nothing without a [LocalBarcodeScanner].
 */
@Composable
internal fun ScanButton(onScanned: (String) -> Unit, enabled: Boolean = true) {
    val scanner = LocalBarcodeScanner.current ?: return
    val scope = rememberCoroutineScope()
    val currentOnScanned by rememberUpdatedState(onScanned)
    var isScanning by remember { mutableStateOf(false) }
    var hasFailed by remember { mutableStateOf(false) }
    TazzaScanButton(
        onClick = {
            isScanning = true
            scope.launch {
                val result = scanner.scan()
                isScanning = false
                hasFailed = result == ScanResult.Failed
                if (result is ScanResult.Scanned) currentOnScanned(result.barcode)
            }
        },
        contentDescription = stringResource(Res.string.scan_barcode),
        enabled = enabled && !isScanning,
    )
    if (hasFailed) ScanFailedDialog(onDismiss = { hasFailed = false })
}

@Composable
private fun ScanFailedDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.scan_failed)) },
        text = { Text(stringResource(Res.string.scan_failed_hint)) },
        confirmButton = { TextButton(onDismiss) { Text(stringResource(Res.string.ok)) } },
    )
}
