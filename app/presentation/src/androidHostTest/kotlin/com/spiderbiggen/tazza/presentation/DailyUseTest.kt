package com.spiderbiggen.tazza.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import arrow.core.right
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.presentation.preview.fullBrew
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import com.spiderbiggen.tazza.presentation.preview.sampleHome
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import org.junit.runner.RunWith
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.robolectric.RobolectricTestRunner

/** The app with an open bag and a grinder, as someone uses it who brews every day. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class DailyUseTest {
    private val bag = Bag(BagId("open"), BeanId("0"), weightG = 250.0)
    private val bean = nameOnlyBean.copy(id = bag.beanId, name = "Bean 0")
    private val brews = FakeBrewRepository()
    private val gear = FakeGear()
    private val recipes = FakeRecipeRepository(sampleHome.recipes)

    @OptIn(DelicateCoilApi::class)
    @BeforeTest
    fun setUp() {
        // Other tests may have made one that knows nothing of photos, which the app refuses.
        SingletonImageLoader.reset()
        startKoin {
            modules(
                presentationModule,
                fakeRepositories(
                    FakeBeanRepository(listOf(bean)),
                    brews = brews,
                    gear = gear,
                    bags = FakeBagRepository(listOf(bag).right()),
                    recipes = recipes,
                ),
            )
        }
    }

    @AfterTest fun tearDown() = stopKoin()

    @Test
    fun `given a logged brew when it is opened from the bag then it can be deleted`() =
        runComposeUiTest {
            val brew = fullBrew.copy(beanId = bag.beanId, bagId = bag.id, notes = "Lemon")
            brews.brews = listOf(brew).right()
            setContent { App() }
            onNodeWithText("Bags").performClick()
            onNodeWithText("Bean 0").performClick()
            onNodeWithText("Espresso \u00B7 Grind", substring = true).performClick()
            onNodeWithText("Lemon").assertIsDisplayed()

            onNodeWithContentDescription("Edit brew").performClick()
            onNodeWithText("Delete brew").performScrollTo().performClick()
            onNodeWithText("Delete").performClick()

            onNodeWithText("250 g left of 250 g").assertExists()
            assertEquals(emptyList<Brew>().right(), brews.brews)
        }

    @Test
    fun `given a grinder when its usual setting is changed then it is stored`() = runComposeUiTest {
        setContent { App() }
        onNodeWithText("Gear").performClick()
        onNodeWithText("Grind settings").performClick()
        onNodeWithContentDescription("Set the usual setting for Espresso").performClick()
        onNodeWithContentDescription("Decrease espresso, grind").performClick()
        onNodeWithContentDescription("Lower Espresso setting for Bean 0").performClick()
        onNodeWithText("\u22121").assertExists()
        onNodeWithText("Save").performClick()

        onNodeWithText("My gear").assertIsDisplayed()
        assertEquals(listOf(30.0), gear.references.map { it.grind.main })
        assertEquals(mapOf(bean.id to -1.0), gear.references.single().beanOffsets)
        onNodeWithText("Grind settings").performClick()
        onNodeWithContentDescription("Remove the usual setting for Espresso").performClick()
        onNodeWithText("Save").performClick()
        assertEquals(emptyList(), gear.references)
    }

    @Test
    fun `given a recipe on the screen of a bag when it is brewed then the bag is shown again`() =
        runComposeUiTest {
            setContent { App() }
            onNodeWithText("Bags").performClick()
            onNodeWithText("Bean 0").performClick()

            onNodeWithText("18 g to 36 g", substring = true).performClick()
            onNodeWithText("Start").performClick()
            mainClock.advanceTimeBy(1_000)
            onNodeWithText("Pause").performClick()
            onNodeWithText("Log this brew").performClick()
            onNodeWithContentDescription("Grind").performTextInput("14")
            onNodeWithText("Time").performScrollTo().performTextReplacement("28")
            onNodeWithText("Save").performClick()

            onNodeWithText("232 g left of 250 g").assertExists()
            val brew = brews.saved.single()
            assertEquals("open" to "classic", brew.bagId?.value to brew.recipeId?.value)
        }

    @Test
    fun `given a built-in recipe when it is adapted then Home recommends the copy`() =
        runComposeUiTest {
            setContent { App() }
            onNodeWithContentDescription("Adapt recipe").performScrollTo().performClick()
            onNodeWithText("Dose").performScrollTo().performTextReplacement("20")
            onNodeWithText("Save").performClick()

            onNodeWithContentDescription("Edit recipe").assertExists()
            onNodeWithText("20 g").assertExists()
            onNodeWithText("All recipes").performScrollTo().performClick()
            onNodeWithText("Espresso \u00B7 20 g to 36 g", substring = true).performClick()
            onNodeWithText("Delete recipe").performScrollTo().performClick()
            onNodeWithText("Delete").performClick()

            onNodeWithText("You have no recipes of your own yet.").assertIsDisplayed()
            assertEquals(sampleHome.recipes, recipes.recipes)
        }

    @Test
    fun `given an own method when it is added then Home offers it until it is deleted`() =
        runComposeUiTest {
            setContent { App() }
            onNodeWithText("All recipes").performScrollTo().performClick()
            onNodeWithContentDescription("Add method").performScrollTo().performClick()
            onNodeWithText("Name").performTextInput("Moka pot")
            onNodeWithText("Other").performClick()
            onNodeWithText("Save").performClick()
            onNodeWithContentDescription("Go back").performClick()

            onNodeWithText("Moka pot").performClick()
            onNodeWithText("Add recipe").assertExists()
            onNodeWithText("All recipes").performScrollTo().performClick()
            onNodeWithText("Moka pot").performScrollTo().performClick()
            onNodeWithText("Delete method").performClick()
            onNodeWithText("Delete").performClick()

            onNodeWithText("Moka pot").assertDoesNotExist()
            assertEquals(emptyList<Method>().right(), gear.ownMethods)
        }
}
