package com.spiderbiggen.tazza.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.design.RoastShade
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.BeanThumb
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.error_unavailable
import kotlin.test.Test
import org.jetbrains.compose.resources.stringResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class HarnessTest {
    @Test
    fun `given fonts strings and drawables when rendered then the text is shown`() =
        runComposeUiTest {
            setContent {
                TazzaTheme {
                    Column {
                        BeanThumb(RoastShade.Light)
                        Text(stringResource(Res.string.error_unavailable))
                    }
                }
            }
            onNodeWithText("Can't reach the server").assertIsDisplayed()
        }
}
