package com.spiderbiggen.tazza.presentation.home

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.models.BrewRating
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.usecases.Gear
import com.spiderbiggen.tazza.domain.usecases.GrindSource
import com.spiderbiggen.tazza.domain.usecases.Home
import com.spiderbiggen.tazza.domain.usecases.Recommendation
import com.spiderbiggen.tazza.domain.usecases.StartingGrind
import com.spiderbiggen.tazza.domain.usecases.recommend
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.preview.finerNudge
import com.spiderbiggen.tazza.presentation.preview.pourOverMethod
import com.spiderbiggen.tazza.presentation.preview.sampleGear
import com.spiderbiggen.tazza.presentation.preview.sampleHome
import com.spiderbiggen.tazza.presentation.preview.sampleToday
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class HomeScreenTest {
    private val calls = mutableListOf<String>()

    private fun ComposeUiTest.show(state: HomeUiState) = setContent {
        val actions =
            HomeActions(
                onChooseBag = { calls += "bag ${it.value}" },
                onChooseMethod = { calls += "method ${it.value}" },
                onChooseGrinder = { calls += "grinder ${it.value}" },
                onChooseBrewer = { calls += "brewer ${it.value}" },
                onChooseDose = { calls += "dose $it" },
                onRetry = { calls += "retry" },
                onStartBrew = { calls += "start ${it.recipe?.name}" },
                onLogBrew = { calls += "log ${it.bag.bag.id.value} ${it.recipe?.name}" },
                onOpenBrew = { calls += "brew ${it.beanId.value}" },
                onAddBag = { calls += "add bag" },
                onAddGrinder = { calls += "add grinder" },
                onLogin = { calls += "login" },
            )
        TazzaTheme { HomeScreen(state, actions) }
    }

    private fun content(home: Home = sampleHome, found: Recommendation? = home.recommend()) =
        HomeUiState.Content(home, found, sampleToday)

    @Test
    fun `given an espresso when shown then its recipe and nudged setting are there`() =
        runComposeUiTest {
            show(content())
            onNodeWithText("Classic espresso").assertIsDisplayed()
            onNodeWithText("Dose").assertExists()
            onNodeWithText("18 g").assertExists()
            onNode(hasText("36 g") and hasText("yield")).assertExists()
            onNode(hasText("0:28") and hasText("time")).assertExists()
            onNodeWithText("Just off the boil").assertDoesNotExist()
            // The only brewer does not tell its temperature.
            onNodeWithText("temp").assertDoesNotExist()
            onNode(
                    hasText("Grind on Kitchen") and
                        hasText("13") and
                        hasText("Finer, because the last brew was sour")
                )
                .assertExists()
            onNodeWithText("In peak window").assertIsDisplayed()
            onNode(hasText("Espresso") and hasClickAction()).assertIsSelected()
        }

    @Test
    fun `given a pour-over when shown then its water and temperature are there`() =
        runComposeUiTest {
            show(content(found = sampleHome.recommend(methodId = pourOverMethod.id)))
            onNode(hasText("250 g") and hasText("water")).assertExists()
            onNode(hasText("94\u00B0") and hasText("temp")).assertExists()
            onNodeWithText("2:45").assertExists()
            onNodeWithText("42").assertExists()
            onNodeWithText("Starting point from the recipe").assertExists()
            // This recipe wants a longer rest than usual.
            onNodeWithText("Resting \u00B7 ready in 7 d").assertIsDisplayed()
            onNodeWithText("Log brew").assertExists()
        }

    @Test
    fun `given a recipe when more or less coffee is asked then it is a gram`() = runComposeUiTest {
        show(content())
        onNodeWithContentDescription("More coffee").performScrollTo().performClick()
        onNodeWithContentDescription("Less coffee").performClick()

        assertEquals(listOf("dose 19.0", "dose 17.0"), calls)
    }

    @Test
    fun `given a recipe with words when shown then they are there`() = runComposeUiTest {
        val recipes =
            sampleHome.recipes.map {
                it.copy(tempNote = "Just off the boil", notes = "Rinse the paper")
            }
        show(content(sampleHome.copy(recipes = recipes)))

        onNodeWithText("Just off the boil").assertExists()
        onNodeWithText("Rinse the paper").assertExists()
    }

    @Test
    fun `given a method without a recipe when shown then that is said`() = runComposeUiTest {
        show(content(found = sampleHome.recommend(methodId = MethodId("moka"))))

        onNodeWithText("There is no recipe for this method yet.").assertExists()
        onNodeWithText("No setting known yet").assertExists()
    }

    @Test
    fun `given two brewers for a method when one is tapped then it is chosen`() = runComposeUiTest {
        val bambino = sampleGear.brewers.first()
        val spare =
            bambino.copy(brewer = bambino.brewer.copy(UserBrewerId("spare"), nickname = "Spare"))
        show(content(sampleHome.copy(gear = Gear(emptyList(), listOf(bambino, spare)))))
        onNode(hasText(bambino.name) and hasClickAction()).assertIsSelected()

        onNodeWithText("Spare").performScrollTo().performClick()

        assertEquals(listOf("brewer spare"), calls)
    }

    @Test
    fun `given each reason when shown then it is told`() = runComposeUiTest {
        val setting = finerNudge.suggested
        fun last(rating: BrewRating, atEnd: Boolean = false) =
            StartingGrind(
                setting,
                GrindSource.LastBrew,
                finerNudge.copy(
                    rating = rating,
                    suggested = if (atEnd) finerNudge.last else setting,
                ),
            )
        val reasons =
            mapOf(
                StartingGrind(setting, GrindSource.LastBrew) to "Same as the last brew",
                last(BrewRating.Balanced) to "Same as the last brew",
                last(BrewRating.Bitter) to "Coarser, because the last brew was bitter",
                last(BrewRating.Sour, atEnd = true) to
                    "Same as the last brew, your grinder cannot go further",
                StartingGrind(setting, GrindSource.Reference) to "Your usual setting",
            )
        val state = mutableStateOf(content())
        setContent { TazzaTheme { HomeScreen(state.value, HomeActions()) } }
        reasons.forEach { (grind, text) ->
            state.value = content(found = sampleHome.recommend()?.copy(grind = grind))
            onNodeWithText(text).assertExists()
        }
    }

    @Test
    fun `given everything when tapped then the callbacks run`() = runComposeUiTest {
        show(content())

        onNode(hasText("House Espresso") and hasClickAction()).performClick()
        onNodeWithText("Pour-over").performClick()
        onNode(hasText("Two Dials") and hasClickAction()).performScrollTo().performClick()
        onNodeWithText("Start brew").performScrollTo().performClick()
        onNodeWithText("Log brew").performScrollTo().performClick()
        onNode(hasText("22 Dec 2026", substring = true)).performScrollTo().performClick()

        assertEquals(
            listOf(
                "bag resting",
                "method pour",
                "grinder two",
                "start Classic espresso",
                "log open Classic espresso",
                "brew complete",
            ),
            calls,
        )
    }

    @Test
    fun `given no bags or no grinder when shown then they can be added`() = runComposeUiTest {
        val state = mutableStateOf(content(sampleHome.copy(bags = emptyList())))
        setContent {
            val actions =
                HomeActions(
                    onAddBag = { calls += "add bag" },
                    onAddGrinder = { calls += "add grinder" },
                )
            TazzaTheme { HomeScreen(state.value, actions) }
        }
        onNodeWithText("Recent brews").assertIsDisplayed()
        onNodeWithText("Add bag").performClick()

        state.value = content(sampleHome.copy(gear = Gear(emptyList(), emptyList())))
        onNodeWithText("Add grinder").performScrollTo().performClick()

        assertEquals(listOf("add bag", "add grinder"), calls)
    }

    @Test
    fun `given a logged-out user when log in is tapped then the callback runs`() =
        runComposeUiTest {
            show(HomeUiState.LoggedOut)

            onNodeWithText("Log in").performClick()

            assertEquals(listOf("login"), calls)
        }

    @Test
    fun `given a failure when retry is tapped then the callback runs`() = runComposeUiTest {
        show(HomeUiState.Error(ErrorMessage.Unavailable))

        onNodeWithText("Retry").performClick()

        assertEquals(listOf("retry"), calls)
    }
}
