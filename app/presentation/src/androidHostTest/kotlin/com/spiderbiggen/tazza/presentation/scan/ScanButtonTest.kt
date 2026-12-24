package com.spiderbiggen.tazza.presentation.scan

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.google.mlkit.common.MlKitException
import com.spiderbiggen.tazza.design.TazzaTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class ScanButtonTest {
    private val scanned = mutableListOf<String>()

    private fun ComposeUiTest.show(scanner: BarcodeScanner?) = setContent {
        CompositionLocalProvider(LocalBarcodeScanner provides scanner) {
            TazzaTheme { ScanButton({ scanned += it }) }
        }
    }

    @Test
    fun `given a scanner that does not start when tapped then the user can try again`() =
        runComposeUiTest {
            val results = ArrayDeque(listOf(ScanResult.Failed, ScanResult.Scanned("871")))
            show { results.removeFirst() }

            onNodeWithContentDescription("Scan barcode").performClick()
            onNodeWithText("You can type the barcode instead.").assertExists()
            onNodeWithText("OK").performClick()
            onNodeWithText("You can type the barcode instead.").assertDoesNotExist()
            onNodeWithContentDescription("Scan barcode").performClick()
            waitForIdle()

            assertEquals(listOf("871"), scanned)
        }

    @Test
    fun `given a scan when it is cancelled then nothing happens`() = runComposeUiTest {
        show { ScanResult.Cancelled }

        onNodeWithContentDescription("Scan barcode").performClick()
        waitForIdle()

        onNodeWithText("OK").assertDoesNotExist()
        onNodeWithContentDescription("Scan barcode").assertIsEnabled()
        assertEquals(emptyList(), scanned)
    }

    @Test
    fun `given no scanner when shown then there is no button`() = runComposeUiTest {
        show(null)

        onNodeWithContentDescription("Scan barcode").assertDoesNotExist()
    }

    @Test
    fun `given an error of the scanner when it was closed then that is no failure`() {
        val closed = MlKitException("closed", MlKitException.CODE_SCANNER_CANCELLED)
        val unavailable = MlKitException("none", MlKitException.CODE_SCANNER_UNAVAILABLE)

        assertEquals(ScanResult.Cancelled, closed.toScanResult())
        assertEquals(ScanResult.Failed, unavailable.toScanResult())
        assertEquals(ScanResult.Failed, IllegalStateException().toScanResult())
    }
}
