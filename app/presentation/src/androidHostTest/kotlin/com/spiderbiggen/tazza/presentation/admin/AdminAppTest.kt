package com.spiderbiggen.tazza.presentation.admin

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.User
import com.spiderbiggen.tazza.domain.models.UserId
import com.spiderbiggen.tazza.domain.repositories.CatalogChanges
import com.spiderbiggen.tazza.presentation.FakeAuthRepository
import com.spiderbiggen.tazza.presentation.FakeBeanRepository
import com.spiderbiggen.tazza.presentation.fakeRepositories
import com.spiderbiggen.tazza.presentation.presentationModule
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class AdminAppTest {
    private val changes = CatalogChanges()
    private val beans =
        FakeBeanRepository(
            listOf(
                nameOnlyBean.copy(name = "Yirgacheffe", createdBy = UserId("someone else")),
                nameOnlyBean.copy(id = BeanId("sidamo"), name = "Sidamo"),
            ),
            changes,
        )
    private val auth = FakeAuthRepository(isLoggedIn = false)

    @OptIn(DelicateCoilApi::class)
    @BeforeTest
    fun setUp() {
        SingletonImageLoader.reset()
        startKoin { modules(presentationModule, fakeRepositories(beans, auth, changes = changes)) }
    }

    @AfterTest fun tearDown() = stopKoin()

    private fun ComposeUiTest.logIn(isAdmin: Boolean) {
        auth.user = User(UserId("me"), "barista", isAdmin)
        onNodeWithText("Username").performTextInput("barista")
        onNodeWithText("Password").performTextInput("pw")
        onNode(hasText("Log in") and hasClickAction()).performClick()
    }

    @Test
    fun `given an admin when logged in then the catalog can be corrected`() = runComposeUiTest {
        setContent { AdminApp() }
        onNodeWithText("Yirgacheffe").assertDoesNotExist()
        onNodeWithContentDescription("Go back").assertDoesNotExist()

        logIn(isAdmin = true)
        onNodeWithText("Yirgacheffe").performClick()
        onNode(hasText("Yirgacheffe") and hasSetTextAction()).performTextReplacement("Yirga")
        onNodeWithText("Save").performClick()

        onNode(hasText("Catalog") and isHeading()).assertIsDisplayed()
        onNodeWithText("Yirga").assertIsDisplayed()
    }

    @Test
    fun `given an admin when the catalog is shown then nothing personal is offered`() =
        runComposeUiTest {
            setContent { AdminApp() }

            logIn(isAdmin = true)

            onNodeWithText("Yirgacheffe").assertIsDisplayed()
            onNodeWithText("Add bag").assertDoesNotExist()
            onNodeWithText("Bags").assertDoesNotExist()
        }

    @Test
    fun `given another user when logged in then they are refused and can log out`() =
        runComposeUiTest {
            setContent { AdminApp() }

            logIn(isAdmin = false)
            onNodeWithText("This is only for admins", substring = true).assertIsDisplayed()
            onNodeWithText("Yirgacheffe").assertDoesNotExist()
            onNodeWithText("Log out").performClick()

            // A form of its own, without what was typed before.
            logIn(isAdmin = true)
            onNodeWithText("Yirgacheffe").assertIsDisplayed()
        }

    @Test
    fun `given an admin when logged out then a login is needed again`() = runComposeUiTest {
        setContent { AdminApp() }
        logIn(isAdmin = true)

        onNodeWithContentDescription("Account").performClick()
        onNodeWithText("Log out").performScrollTo().performClick()
        onNode(hasText("Log out") and hasAnyAncestor(isDialog())).performClick()

        onNodeWithText("Password").assertIsDisplayed()
        onNodeWithText("Yirgacheffe").assertDoesNotExist()
    }

    private fun ComposeUiTest.boundsOf(text: String) =
        onNodeWithText(text).getUnclippedBoundsInRoot()

    @Test
    @Config(qualifiers = "w1920dp-h1000dp")
    fun `given a wide window when the catalog is shown then its rows are in columns`() =
        runComposeUiTest {
            setContent { AdminApp() }

            logIn(isAdmin = true)

            assertEquals(boundsOf("Yirgacheffe").top, boundsOf("Sidamo").top)
        }

    @Test
    @Config(qualifiers = "w400dp-h800dp")
    fun `given a narrow window when the catalog is shown then its rows are below each other`() =
        runComposeUiTest {
            setContent { AdminApp() }

            logIn(isAdmin = true)

            val (first, second) =
                listOf(boundsOf("Yirgacheffe"), boundsOf("Sidamo")).sortedBy { it.top }
            assertEquals(first.left, second.left)
            assertTrue(second.top >= first.bottom)
        }
}
