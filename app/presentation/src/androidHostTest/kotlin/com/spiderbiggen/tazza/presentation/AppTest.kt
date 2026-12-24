package com.spiderbiggen.tazza.presentation

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class AppTest {
    private val beans =
        FakeBeanRepository(
            List(LAST + 1) {
                nameOnlyBean.copy(id = BeanId("$it"), name = "Bean $it", process = "Process $it")
            }
        )

    private val auth = FakeAuthRepository()
    private val brews = FakeBrewRepository()
    private val gear = FakeGear()
    private val roasters = FakeRoasterRepository()

    @BeforeTest
    fun setUp() {
        startKoin {
            modules(presentationModule, fakeRepositories(beans, auth, brews, gear, roasters))
        }
    }

    @AfterTest fun tearDown() = stopKoin()

    @Test
    fun `given a scrolled list when a bean is opened and closed then the list is as it was`() =
        runComposeUiTest {
            setContent { App() }
            onNode(hasScrollToIndexAction()).performScrollToIndex(LAST)

            onNodeWithText("Bean $LAST").performClick()
            onNodeWithText("Process $LAST").assertIsDisplayed()
            onNodeWithText("Beans").assertDoesNotExist()

            onNodeWithContentDescription("Go back").performClick()
            onNodeWithText("Bean $LAST").assertIsDisplayed()
            onNodeWithText("Bean 0").assertDoesNotExist()
            assertEquals(1, beans.listLoads)
        }

    @Test
    fun `given two beans when opened in turn then each shows its own facts`() = runComposeUiTest {
        setContent { App() }

        onNodeWithText("Bean 0").performClick()
        onNodeWithText("Process 0").assertIsDisplayed()
        onNodeWithContentDescription("Go back").performClick()
        onNodeWithText("Bean 1").performClick()

        onNodeWithText("Process 1").assertIsDisplayed()
    }

    private fun ComposeUiTest.openLogForm() {
        setContent { App() }
        onNodeWithText("Bean 0").performClick()
        onNodeWithText("Log brew").performClick()
    }

    private fun ComposeUiTest.logIn() {
        onNodeWithText("Username").performTextInput("barista")
        onNodeWithText("Password").performTextInput("pw")
        onNode(hasText("Log in") and hasClickAction()).performClick()
    }

    @Test
    fun `given a logged-out user when a brew is logged then the form opens after the login`() =
        runComposeUiTest {
            auth.isLoggedIn = false
            openLogForm()

            logIn()
            onNodeWithText("Log espresso").assertIsDisplayed()
            onNodeWithText("Bean 0").assertIsDisplayed()

            onNodeWithContentDescription("Go back").performClick()
            onNodeWithText("Process 0").assertIsDisplayed()
        }

    @Test
    fun `given a logged-out user when the login is abandoned then the bean is shown again`() =
        runComposeUiTest {
            auth.isLoggedIn = false
            openLogForm()

            onNodeWithContentDescription("Go back").performClick()

            onNodeWithText("Process 0").assertIsDisplayed()
            onNodeWithText("Brews").assertDoesNotExist()
        }

    @Test
    fun `given a revoked token when saving and logging in again then the form has its values`() =
        runComposeUiTest {
            openLogForm()
            onNodeWithContentDescription("Grind").performTextInput("14")
            onNodeWithText("Dose").performTextInput("18")
            brews.saveResult = DomainError.Unauthorized.left()
            onNodeWithText("Save").performClick()

            onNodeWithText("Log in").performClick()
            logIn()

            onNodeWithContentDescription("Grind").assertTextEquals("14")
            brews.saveResult = Unit.right()
            onNodeWithText("Save").performClick()
            onNodeWithText("Process 0").assertIsDisplayed()
            onNodeWithText("Grind 14", substring = true).assertExists()
            assertEquals(brews.saved.first(), brews.saved.last())
        }

    @Test
    fun `given a revoked token when the new login is abandoned then the form still says so`() =
        runComposeUiTest {
            openLogForm()
            onNodeWithContentDescription("Grind").performTextInput("14")
            onNodeWithText("Dose").performTextInput("18")
            brews.saveResult = DomainError.Unauthorized.left()
            onNodeWithText("Save").performClick()
            onNodeWithText("Log in").performClick()

            onNodeWithContentDescription("Go back").performClick()

            onNodeWithText("Your login is no longer valid").assertIsDisplayed()
            onNodeWithText("Your brew is not saved yet.").assertIsDisplayed()
            onNodeWithText("Log in").assertIsDisplayed()
            onNodeWithContentDescription("Grind").assertTextEquals("14")
        }

    private fun ComposeUiTest.addBean() {
        onNodeWithText("Name").performTextInput("Gesha")
        onNodeWithText("Roaster").performTextInput("Fornace")
        onNodeWithText("Add \u201CFornace\u201D").performScrollTo().performClick()
        onNodeWithText("Process").performScrollTo().performTextInput("Honey")
        onNodeWithText("Save").performClick()
    }

    @Test
    fun `given a user when a bean is added then it is shown and back leads to the list with it`() =
        runComposeUiTest {
            setContent { App() }
            onNodeWithContentDescription("Add bean").performClick()

            addBean()
            onNodeWithText("Honey").assertIsDisplayed()
            onNodeWithContentDescription("Fornace").assertIsDisplayed()

            onNodeWithContentDescription("Go back").performClick()
            onNode(hasScrollToIndexAction()).performScrollToIndex(LAST + 1)
            onNode(hasText("Gesha") and hasText("Fornace")).assertIsDisplayed()
            assertEquals(2, beans.listLoads)
        }

    @Test
    fun `given a logged-out user when a bean is added then the form opens after the login`() =
        runComposeUiTest {
            auth.isLoggedIn = false
            setContent { App() }
            onNodeWithContentDescription("Add bean").performClick()

            logIn()
            onNodeWithText("New bean").assertIsDisplayed()

            onNodeWithContentDescription("Go back").performClick()
            onNodeWithText("Beans").assertIsDisplayed()
        }

    @Test
    fun `given a revoked token when a bean is saved after a login then its values were kept`() =
        runComposeUiTest {
            setContent { App() }
            onNodeWithContentDescription("Add bean").performClick()
            beans.saveResult = DomainError.Unauthorized.left()
            addBean()

            onNodeWithText("Log in").performClick()
            logIn()
            beans.saveResult = Unit.right()
            onNodeWithText("Save").performClick()

            onNodeWithText("Honey").assertIsDisplayed()
            assertEquals(1, beans.attempts.toSet().size)
            assertEquals(1, roasters.attempts.toSet().size)
        }

    @Test
    fun `given no grinder when one is added from the log form then a brew can be saved`() =
        runComposeUiTest {
            gear.own = emptyList()
            openLogForm()
            onNodeWithText("Dose").performScrollTo().performTextInput("18")
            onNodeWithText("Add grinder").performScrollTo().performClick()

            onNodeWithText("Sage the Smart Grinder Pro").performClick()
            onNodeWithText("Save").performClick()
            onNodeWithText("Log espresso").assertIsDisplayed()
            onNodeWithContentDescription("Grind").performTextInput("14")
            onNodeWithText("Save").performClick()

            onNodeWithText("Process 0").assertIsDisplayed()
            val brew = brews.saved.single()
            assertEquals(gear.own.single().id to 18.0, brew.grinderId to brew.doseG)
        }

    private companion object {
        const val LAST = 40
    }
}
