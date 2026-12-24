package com.spiderbiggen.tazza.presentation.recipes

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.preview.sampleBook
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class RecipeScreensTest {
    private val form = RecipeForm(sampleBook, sampleBook.recipes.first().toInput())

    @Test
    fun `given recipes when shown then each tells what it is for and can be opened`() =
        runComposeUiTest {
            val opened = mutableListOf<Recipe>()
            setContent {
                TazzaTheme {
                    RecipeListScreen(
                        RecipeListUiState.Content(sampleBook),
                        RecipeListActions(onOpen = { opened += it }),
                        onRetry = {},
                    )
                }
            }
            val (own) = sampleBook.recipes
            val bean = sampleBook.beans.first { it.id == own.beanId }

            onNodeWithText("For ${bean.name}", substring = true).assertExists()
            onNodeWithText("Kitchen espresso").performClick()

            assertEquals(listOf(own), opened)
        }

    @Test
    fun `given a list that cannot be loaded when shown then it can be tried again`() =
        runComposeUiTest {
            var tries = 0
            setContent {
                TazzaTheme {
                    RecipeListScreen(
                        RecipeListUiState.Error(ErrorMessage.Unavailable),
                        RecipeListActions(),
                        onRetry = { tries++ },
                    )
                }
            }

            onNodeWithText("Retry").performClick()

            assertEquals(1, tries)
        }

    @Test
    fun `given a form when steps are added and removed then Save waits for their start`() =
        runComposeUiTest {
            setContent {
                TazzaTheme {
                    RecipeFormScreen(
                        RecipeFormUiState.Content(form, isNew = false),
                        RecipeFormActions(),
                    )
                }
            }
            onNodeWithText("Add step").performScrollTo().performClick()
            onNodeWithText("Save").assertIsEnabled()
            onNodeWithText("Add step").performScrollTo().performClick()
            onNodeWithText("Save").assertIsNotEnabled()

            onAllNodesWithText("Starts at")[1].performScrollTo().performTextInput("30")
            onNodeWithText("Save").assertIsEnabled()
            onNodeWithContentDescription("Remove step 1").performScrollTo().performClick()

            assertEquals(listOf("30"), form.input.steps.map { it.at })
        }

    @Test
    fun `given a brewer that hides its temperature when any is chosen then it is asked`() =
        runComposeUiTest {
            setContent {
                TazzaTheme {
                    RecipeFormScreen(
                        RecipeFormUiState.Content(form, isNew = false),
                        RecipeFormActions(),
                    )
                }
            }
            onNodeWithText("Temperature").assertDoesNotExist()

            onNodeWithText("Any brewer").performScrollTo().performClick()
            onNodeWithText("Any bean").performScrollTo().performClick()
            onNodeWithText("Share with everyone").performScrollTo().performClick()

            onNodeWithText("Temperature").assertExists()
            val input = form.input
            assertEquals(
                Triple(null, null, true),
                Triple(input.brewerId, input.beanId, input.isPublic),
            )
        }
}
