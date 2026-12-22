package com.spiderbiggen.tazza.presentation.login

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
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
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.presentation.ErrorMessage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class LoginScreenTest {
    private var state by mutableStateOf(LoginUiState())
    private var submits = 0
    private var backs = 0

    private fun ComposeUiTest.show(shown: LoginUiState) {
        state = shown
        setContent {
            TazzaTheme {
                LoginScreen(
                    state = state,
                    onUsernameChange = { state = state.copy(username = it) },
                    onPasswordChange = { state = state.copy(password = it) },
                    onSubmit = { submits++ },
                    onBack = { backs++ },
                )
            }
        }
    }

    private val button = hasText("Log in") and hasClickAction()

    @Test
    fun `given a password when shown then its text is hidden`() = runComposeUiTest {
        show(LoginUiState("barista", "s3cret"))

        onNodeWithText("barista").assertIsDisplayed()
        val field = onNode(hasText("Password") and hasSetTextAction()).fetchSemanticsNode()
        val shown = field.config.getOrNull(SemanticsProperties.EditableText)?.text.orEmpty()
        assertFalse("s3cret" in shown)
        assertEquals("s3cret".length, shown.length)
    }

    @Test
    fun `given empty fields when typed in then the callbacks run`() = runComposeUiTest {
        show(LoginUiState())

        onNode(button).assertIsNotEnabled()
        onNodeWithText("Username").performTextInput("barista")
        onNodeWithText("Password").performTextInput("pw")

        assertEquals("barista" to "pw", state.username to state.password)
    }

    @Test
    fun `given both fields when submitted by button or keyboard then the callback runs`() =
        runComposeUiTest {
            show(LoginUiState("barista", "pw"))

            onNode(button).assertIsEnabled().performClick()
            onNode(hasText("Password") and hasSetTextAction()).performImeAction()

            assertEquals(2, submits)
        }

    @Test
    fun `given a running login when shown then there is progress and no second submit`() =
        runComposeUiTest {
            show(LoginUiState("barista", "pw", isSubmitting = true))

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
                show(LoginUiState("barista", error = error))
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
