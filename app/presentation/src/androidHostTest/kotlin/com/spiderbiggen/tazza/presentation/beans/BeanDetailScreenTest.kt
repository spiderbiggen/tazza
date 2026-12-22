package com.spiderbiggen.tazza.presentation.beans

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.usecases.BeanDetail
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.preview.blendBean
import com.spiderbiggen.tazza.presentation.preview.completeDetail
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class BeanDetailScreenTest {
    private var backs = 0
    private var retries = 0

    private fun ComposeUiTest.show(state: BeanDetailUiState) = setContent {
        TazzaTheme { BeanDetailScreen(state, onBack = { backs++ }, onRetry = { retries++ }) }
    }

    @Test
    fun `given a complete bean when shown then every fact is there`() = runComposeUiTest {
        show(BeanDetailUiState.Content(completeDetail))

        onNodeWithContentDescription("Kiln & Co").assertIsDisplayed()
        onNodeWithText("Pink Bourbon").assertIsDisplayed()
        onNodeWithText("Colombia").assertIsDisplayed()
        onNodeWithContentDescription("Medium-light roast").assertIsDisplayed()
        onNodeWithText("Red apple").assertIsDisplayed().assertHasNoClickAction()
        onNodeWithText("Caramel").assertIsDisplayed()
        onNodeWithText("Process").assertTextEquals("Process", "Washed")
        onNodeWithText("Variety").assertTextEquals("Variety", "Bourbon")
        onNodeWithText("Flavour").assertTextEquals("Flavour", "Fruity, Sweet")
    }

    @Test
    fun `given a bean with only a name when shown then no other text or meter is there`() =
        runComposeUiTest {
            show(BeanDetailUiState.Content(BeanDetail(nameOnlyBean, null, emptyList())))

            onNodeWithText("Mystery Bag").assertIsDisplayed()
            onAllNodesWithText("", substring = true).assertCountEquals(1)
            onNode(hasContentDescription("roast", substring = true)).assertDoesNotExist()
        }

    @Test
    fun `given a blend with a country when shown then its origin is blend`() = runComposeUiTest {
        show(BeanDetailUiState.Content(BeanDetail(blendBean, null, emptyList())))

        onNodeWithText("Blend").assertIsDisplayed()
        onNode(hasText("Brazil")).assertDoesNotExist()
    }

    @Test
    fun `given a bean that is gone when shown then the only action goes back`() = runComposeUiTest {
        show(BeanDetailUiState.Error(ErrorMessage.BeanNotFound))

        onNodeWithText("This bean no longer exists").assertIsDisplayed()
        onNodeWithText("Retry").assertDoesNotExist()
        onNodeWithText("Go back").performClick()

        assertEquals(1, backs)
    }

    @Test
    fun `given an unreachable server when retry is tapped then the callback runs`() =
        runComposeUiTest {
            show(BeanDetailUiState.Error(ErrorMessage.Unavailable))

            onNodeWithText("Can't reach the server").assertIsDisplayed()
            onNodeWithText("Retry").performClick()

            assertEquals(1, retries)
        }

    @Test
    fun `given any state when the back button is tapped then the callback runs`() =
        runComposeUiTest {
            show(BeanDetailUiState.Loading)

            onNodeWithContentDescription("Loading").assertIsDisplayed()
            onNodeWithContentDescription("Go back").performClick()

            assertEquals(1, backs)
        }
}
