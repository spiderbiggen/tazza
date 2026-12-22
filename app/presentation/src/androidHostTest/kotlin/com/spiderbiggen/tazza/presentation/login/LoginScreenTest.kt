package com.spiderbiggen.tazza.presentation.login

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.presentation.ErrorMessage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class LoginScreenTest {
    private var state by mutableStateOf(LoginUiState())
    private val username = TextFieldState()
    private val password = TextFieldState()
    private var submits = 0
    private var backs = 0

    private fun ComposeUiTest.show(shown: LoginUiState, name: String = "", secret: String = "") {
        state = shown
        username.setTextAndPlaceCursorAtEnd(name)
        password.setTextAndPlaceCursorAtEnd(secret)
        setContent {
            TazzaTheme {
                LoginScreen(
                    state = state,
                    username = username,
                    password = password,
                    onSubmit = { submits++ },
                    onBack = { backs++ },
                )
            }
        }
    }

    private val button = hasText("Log in") and hasClickAction()

    @Test
    fun `given a password when shown then its text is hidden`() = runComposeUiTest {
        show(LoginUiState(isFilledIn = true), "barista", "s3cret")

        onNodeWithText("barista").assertIsDisplayed()
        val field = onNode(hasText("Password") and hasSetTextAction()).fetchSemanticsNode().config
        val layouts = mutableListOf<TextLayoutResult>()
        field[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        val drawn = layouts.single().layoutInput.text.text
        assertFalse("s3cret".any(drawn::contains))
        assertEquals("s3cret".length, drawn.length)
        assertTrue(SemanticsProperties.Password in field)
    }

    @Test
    fun `given the login when shown then a password manager can fill in both fields`() =
        runComposeUiTest {
            show(LoginUiState())

            mapOf("Username" to ContentType.Username, "Password" to ContentType.Password).forEach {
                (label, type) ->
                onNode(hasText(label) and hasSetTextAction())
                    .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentType, type))
            }
        }

    @Test
    fun `given empty fields when typed in then they hold the text`() = runComposeUiTest {
        show(LoginUiState())

        onNode(button).assertIsNotEnabled()
        onNodeWithText("Username").performTextInput("barista")
        onNodeWithText("Password").performTextInput("pw")

        assertEquals("barista" to "pw", username.text.toString() to password.text.toString())
    }

    @Test
    fun `given both fields when submitted by button or keyboard then the callback runs`() =
        runComposeUiTest {
            show(LoginUiState(isFilledIn = true), "barista", "pw")

            onNode(button).assertIsEnabled().performClick()
            onNode(hasText("Password") and hasSetTextAction()).performImeAction()

            assertEquals(2, submits)
        }

    @Test
    fun `given a running login when shown then there is progress and no second submit`() =
        runComposeUiTest {
            show(LoginUiState(isFilledIn = true, isSubmitting = true), "barista", "pw")

            onNodeWithContentDescription("Loading", useUnmergedTree = true).assertExists()
            onNode(
                    hasClickAction() and
                        isNotEnabled() and
                        (hasContentDescription("Loading") or
                            hasAnyDescendant(hasContentDescription("Loading")))
                )
                .assertExists()
        }

    @Test
    fun `given each error when shown then its message is there`() {
        val expected =
            mapOf(
                ErrorMessage.WrongCredentials to "Wrong username or password",
                ErrorMessage.Unavailable to "Can't reach the server",
                ErrorMessage.Unknown to "Something went wrong",
            )
        expected.forEach { (error, text) ->
            runComposeUiTest {
                show(LoginUiState(error = error), "barista")
                onNodeWithText(text).assertIsDisplayed()
            }
        }
    }

    @Test
    fun `given the login when back is tapped then the callback runs`() = runComposeUiTest {
        show(LoginUiState())

        onNodeWithContentDescription("Go back").performClick()

        assertEquals(1, backs)
    }
}
