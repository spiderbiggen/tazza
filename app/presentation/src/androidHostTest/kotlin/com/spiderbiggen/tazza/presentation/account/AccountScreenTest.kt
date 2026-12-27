package com.spiderbiggen.tazza.presentation.account

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.repositories.ExportKind
import com.spiderbiggen.tazza.presentation.ErrorMessage
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class AccountScreenTest {
    private val calls = mutableListOf<String>()

    private fun ComposeUiTest.show(state: AccountUiState) = setContent {
        val actions =
            AccountActions(
                onExport = { calls += "export $it" },
                onLogin = { calls += "login" },
                onLogout = { calls += "logout" },
                onLoggedOut = { calls += "logged out" },
            )
        TazzaTheme { AccountScreen(state, actions) }
    }

    @Test
    fun `given a user when shown then each export can be chosen`() = runComposeUiTest {
        show(AccountUiState("barista"))
        onNodeWithText("Logged in as barista").assertIsDisplayed()

        listOf("Everything", "Brew log", "Photos").forEach {
            onNodeWithText(it).performScrollTo().performClick()
        }

        assertEquals(ExportKind.entries.map { "export $it" }, calls)
    }

    @Test
    fun `given a running export when another is chosen then nothing happens`() = runComposeUiTest {
        show(AccountUiState("barista", exporting = ExportKind.Photos, isIdle = false))

        onNodeWithContentDescription("Saving the file").assertExists()
        onNodeWithText("Brew log").performClick()
        onNodeWithText("Log out").performScrollTo().performClick()

        onNodeWithText("Log out?").assertDoesNotExist()
        assertEquals(emptyList(), calls)
    }

    @Test
    fun `given an expired login when an export fails then a login is offered`() = runComposeUiTest {
        show(AccountUiState("barista", exportError = ErrorMessage.LoginExpired))

        onNodeWithText("Log in").performScrollTo().performClick()

        assertEquals(listOf("login"), calls)
    }

    @Test
    fun `given unsent changes when logging out then the question names them`() = runComposeUiTest {
        show(AccountUiState("barista", unsent = 2))

        onNodeWithText("Log out").performScrollTo().performClick()
        onNodeWithText("2 changes were not sent yet", substring = true).assertIsDisplayed()
        onNodeWithText("Cancel").performClick()
        assertEquals(emptyList(), calls)

        onNodeWithText("Log out").performClick()
        onNode(hasText("Log out") and hasAnyAncestor(isDialog())).performClick()
        assertEquals(listOf("logout"), calls)
    }

    @Test
    fun `given a server that was away when logged out then the user is told`() = runComposeUiTest {
        show(AccountUiState(logout = Logout.OnlyHere, isIdle = false))

        onNodeWithText("The server could not be reached", substring = true).assertIsDisplayed()
        onNodeWithText("OK").performClick()

        assertEquals(listOf("logged out"), calls)
    }

    @Test
    fun `given a logout that failed then the user is told and can try again`() = runComposeUiTest {
        show(AccountUiState(logout = Logout.Failed))

        onNodeWithText("You are still logged in", substring = true)
            .performScrollTo()
            .assertIsDisplayed()
        onNodeWithText("Log out").assertIsEnabled()
    }
}
