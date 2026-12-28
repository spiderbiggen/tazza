package com.spiderbiggen.tazza.presentation.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.design.TazzaTheme
import kotlin.test.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class LoadingIndicatorTest {
    @Test
    fun `given a load when it takes long then the indicator appears only after a while`() =
        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent { TazzaTheme { LoadingState() } }

            mainClock.advanceTimeBy(LoadingIndicatorDelay.inWholeMilliseconds / 2)
            onNodeWithContentDescription("Loading").assertDoesNotExist()

            mainClock.advanceTimeBy(LoadingIndicatorDelay.inWholeMilliseconds)
            onNodeWithContentDescription("Loading").assertIsDisplayed()
        }
}
