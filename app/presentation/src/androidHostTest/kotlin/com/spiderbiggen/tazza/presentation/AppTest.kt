package com.spiderbiggen.tazza.presentation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import arrow.core.left
import arrow.core.right
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.repositories.CatalogChanges
import com.spiderbiggen.tazza.presentation.preview.aliasedModel
import com.spiderbiggen.tazza.presentation.preview.minimalBrew
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import com.spiderbiggen.tazza.presentation.preview.sampleHome
import com.spiderbiggen.tazza.presentation.scan.LocalBarcodeScanner
import com.spiderbiggen.tazza.presentation.scan.ScanResult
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
    private val changes = CatalogChanges()
    private val beans =
        FakeBeanRepository(
            List(LAST + 1) {
                nameOnlyBean.copy(id = BeanId("$it"), name = "Bean $it", process = "Process $it")
            },
            changes,
        )

    private val auth = FakeAuthRepository()
    private val brews = FakeBrewRepository()
    private val gear = FakeGear()
    private val roasters = FakeRoasterRepository(changes = changes)
    private val bags = FakeBagRepository()
    private var recipes = emptyList<Recipe>()

    @OptIn(DelicateCoilApi::class)
    @BeforeTest
    fun setUp() {
        // Other tests may have made one that knows nothing of photos, which the app refuses.
        SingletonImageLoader.reset()
        startKoin {
            modules(
                presentationModule,
                fakeRepositories(
                    beans,
                    auth,
                    brews,
                    gear,
                    roasters,
                    bags = bags,
                    changes = changes,
                    imports = FakeShopImportRepository(beans = beans),
                    recipes = { recipes },
                ),
            )
        }
    }

    @AfterTest fun tearDown() = stopKoin()

    @Test
    fun `given a login when logged out then Home asks for one`() = runComposeUiTest {
        setContent { App() }
        onNodeWithContentDescription("Account").performClick()
        onNodeWithText("Logged in as barista").assertIsDisplayed()

        onNodeWithText("Log out").performScrollTo().performClick()
        onNode(hasText("Log out") and hasAnyAncestor(isDialog())).performClick()

        onNodeWithText("Log in").assertIsDisplayed()
        onNodeWithContentDescription("Account").assertDoesNotExist()
    }

    @Test
    fun `given a scrolled list when a bean is opened and closed then the list is as it was`() =
        runComposeUiTest {
            showCatalog()
            onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Bean $LAST"))

            onNodeWithText("Bean $LAST").performClick()
            onNodeWithText("Process $LAST").assertIsDisplayed()
            onNode(hasText("Catalog") and isHeading()).assertDoesNotExist()

            onNodeWithContentDescription("Go back").performClick()
            onNodeWithText("Bean $LAST").assertIsDisplayed()
            onNodeWithText("Bean 0").assertDoesNotExist()
            // Home loaded them too.
            assertEquals(2, beans.listLoads)
        }

    @Test
    fun `given two beans when opened in turn then each shows its own facts`() = runComposeUiTest {
        showCatalog()

        onNodeWithText("Bean 0").performClick()
        onNodeWithText("Process 0").assertIsDisplayed()
        onNodeWithContentDescription("Go back").performClick()
        onNodeWithText("Bean 1").performClick()

        onNodeWithText("Process 1").assertIsDisplayed()
    }

    private var barcode = "871"

    private fun ComposeUiTest.showCatalog() {
        setContent {
            CompositionLocalProvider(LocalBarcodeScanner provides { ScanResult.Scanned(barcode) }) {
                App()
            }
        }
        onNodeWithText("Catalog").performClick()
    }

    private fun ComposeUiTest.openLogForm() {
        showCatalog()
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
            onNodeWithText("How was it?").assertIsDisplayed()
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
            showCatalog()
            onNodeWithContentDescription("Add to catalog").performClick()
            onNodeWithText("Bean").performClick()

            addBean()
            onNodeWithText("Honey").assertIsDisplayed()
            onNodeWithContentDescription("Fornace").assertIsDisplayed()

            onNodeWithContentDescription("Go back").performClick()
            onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Gesha"))
            onNode(hasText("Gesha") and hasText("Fornace")).assertIsDisplayed()
            // Home, the catalog, and again after the roaster and after the bean were stored.
            assertEquals(4, beans.listLoads)
        }

    @Test
    fun `given a logged-out user when a bean is added then the form opens after the login`() =
        runComposeUiTest {
            auth.isLoggedIn = false
            showCatalog()
            onNodeWithContentDescription("Add to catalog").performClick()

            logIn()
            onNodeWithText("Bean").performClick()
            onNodeWithText("New bean").assertIsDisplayed()

            onNodeWithContentDescription("Go back").performClick()
            onNodeWithText("Add to catalog").assertIsDisplayed()
            onNodeWithContentDescription("Go back").performClick()
            onNode(hasText("Catalog") and isHeading()).assertIsDisplayed()
        }

    @Test
    fun `given a revoked token when a bean is saved after a login then its values were kept`() =
        runComposeUiTest {
            showCatalog()
            onNodeWithContentDescription("Add to catalog").performClick()
            onNodeWithText("Bean").performClick()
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
            onNodeWithText("How was it?").assertIsDisplayed()
            onNodeWithContentDescription("Grind").performTextInput("14")
            onNodeWithText("Save").performClick()

            onNodeWithText("Process 0").assertIsDisplayed()
            val brew = brews.saved.single()
            assertEquals(gear.own.single().id to 18.0, brew.grinderId to brew.doseG)
        }

    private fun ComposeUiTest.addBag() {
        onNodeWithText("Bean 0").performClick()
        onNodeWithText("Add bag").performClick()
    }

    @Test
    fun `given a search when a bean is opened and closed then the search is kept`() =
        runComposeUiTest {
            showCatalog()
            onNodeWithText("Search beans, roasters, gear").performTextInput("Bean 7")
            onNodeWithText("Bean 0").assertDoesNotExist()
            onNode(hasText("Bean 7") and !hasSetTextAction()).performClick()
            onNodeWithText("Process 7").assertIsDisplayed()

            onNodeWithContentDescription("Go back").performClick()

            onNode(hasText("Bean 7") and hasSetTextAction()).assertIsDisplayed()
            onNodeWithText("Bean 0").assertDoesNotExist()
            onNodeWithContentDescription("Clear the search").performClick()
            onNodeWithText("Bean 0").assertIsDisplayed()
        }

    @Test
    fun `given a bean when a bag is added from its row then the row says so`() = runComposeUiTest {
        showCatalog()
        onNodeWithContentDescription("Add bag: Bean 1").performClick()
        onNodeWithText("Bean 1").assertIsDisplayed()
        onNodeWithText("Save").performClick()
        onNodeWithText("My bags").assertIsDisplayed()

        onNodeWithText("Catalog").performClick()

        onNodeWithText("In bags").assertIsDisplayed()
        onNodeWithContentDescription("Add bag: Bean 1").assertDoesNotExist()
        assertEquals("1", bags.saved.single().beanId.value)
    }

    @Test
    fun `given a logged-out user when they add a grinder then its model is chosen`() =
        runComposeUiTest {
            auth.isLoggedIn = false
            gear.own = emptyList()
            showCatalog()
            onNode(hasText("Grinders") and hasClickAction()).performScrollTo().performClick()
            onNodeWithContentDescription("Add: Sage the Smart Grinder Pro").performClick()

            logIn()
            onNodeWithText("Save").performClick()

            onNodeWithText("Sage the Smart Grinder Pro").assertIsDisplayed()
            assertEquals(aliasedModel.id, gear.own.single().modelId)
        }

    @Test
    fun `given a user when they add and correct a roaster then the catalog follows`() =
        runComposeUiTest {
            showCatalog()
            onNodeWithContentDescription("Add to catalog").performClick()
            onNodeWithText("Roaster").performClick()
            onNodeWithText("Name").performTextInput("Nordlys")
            onNodeWithText("Save").performClick()

            onNode(hasText("Roasters") and hasClickAction()).performClick()
            onNodeWithText("Nordlys").assertIsDisplayed()
            roasters.roasters =
                roasters.roasters.map { all -> all.map { it.copy(createdBy = auth.user.id) } }
            onNodeWithText("Home").performClick()
            onNodeWithText("Catalog").performClick()
            onNode(hasText("Roasters") and hasClickAction()).performClick()
            onNodeWithContentDescription("Edit Nordlys").performClick()
            onNodeWithText("Name").performTextReplacement("Fjord")
            onNodeWithText("Save").performClick()
            onNodeWithText("Fjord").assertIsDisplayed()

            onNodeWithText("Nordlys").assertDoesNotExist()
            assertEquals(1, roasters.attempts.map { it.id }.toSet().size)
        }

    @Test
    fun `given an own roaster when it is deleted then it leaves the catalog`() = runComposeUiTest {
        roasters.roasters =
            listOf(Roaster(RoasterId("r"), "Nordlys", null, null, auth.user.id)).right()
        showCatalog()
        onNode(hasText("Roasters") and hasClickAction()).performClick()
        onNodeWithContentDescription("Edit Nordlys").performClick()
        onNodeWithText("Delete roaster").performScrollTo().performClick()
        onNode(hasText("Delete") and hasClickAction()).performClick()

        onNode(hasText("Catalog") and isHeading()).assertIsDisplayed()
        onNodeWithText("Nordlys").assertDoesNotExist()
        assertEquals(emptyList(), roasters.roasters.getOrNull())
    }

    @Test
    fun `given an own bean when it is corrected and deleted then the detail and catalog follow`() =
        runComposeUiTest {
            showCatalog()
            onNodeWithContentDescription("Add to catalog").performClick()
            onNodeWithText("Bean").performClick()
            addBean()

            onNodeWithContentDescription("Edit bean").performClick()
            onNodeWithText("Process").performScrollTo().performTextReplacement("Washed")
            onNodeWithText("Save").performClick()
            onNodeWithText("Washed").assertIsDisplayed()

            onNodeWithContentDescription("Edit bean").performClick()
            onNodeWithText("Delete bean").performScrollTo().performClick()
            onNodeWithText("Delete").performClick()
            onNode(hasText("Catalog") and isHeading()).assertIsDisplayed()
            onNodeWithText("Gesha").assertDoesNotExist()
        }

    @Test
    fun `given a grinder that is not listed when its model is added then it can be chosen`() =
        runComposeUiTest {
            showCatalog()
            onNodeWithText("Gear").performClick()
            onNodeWithText("Add grinder").performClick()
            onNodeWithText("Nickname").performTextInput("Kitchen")
            onNodeWithText("Not listed? Add the model").performClick()
            onNodeWithText("Brand").performTextInput("Two")
            onNodeWithText("Model").performTextInput("Clicks")
            onNodeWithText("Highest").performScrollTo().performTextInput("40")
            onNodeWithText("Save").performClick()

            onNodeWithText("Two Clicks").performScrollTo().performClick()
            onNodeWithText("Kitchen").assertExists()
            onNodeWithText("Save").performClick()

            onNodeWithText("Kitchen").assertIsDisplayed()
            assertEquals(gear.models.getOrNull()?.last()?.id, gear.own.last().modelId)
        }

    @Test
    fun `given a user when a bag is added and brewed then what is left of it is shown`() =
        runComposeUiTest {
            showCatalog()
            addBag()
            onNodeWithText("250 g").performScrollTo().performClick()
            onNodeWithText("Save").performClick()

            onNodeWithText("My bags").assertIsDisplayed()
            onNodeWithText("Bags").assertIsSelected()
            onNodeWithText("250 g left").assertIsDisplayed()
            onNodeWithText("Bean 0").performClick()
            onNodeWithText("Bags").assertDoesNotExist()
            onNodeWithText("Brew this bag").performClick()
            onNodeWithContentDescription("Grind").performTextInput("14")
            onNodeWithText("Dose").performTextInput("18")
            onNodeWithText("Save").performClick()

            onNodeWithText("232 g left of 250 g").assertIsDisplayed()
            onNodeWithText("about 12 brews").assertIsDisplayed()
            onNodeWithContentDescription("Go back").performClick()
            onNodeWithText("232 g left").assertIsDisplayed()
            assertEquals(bags.saved.single().id, brews.saved.single().bagId)
        }

    @Test
    fun `given a logged-out user when a bag is added then the form opens after the login`() =
        runComposeUiTest {
            auth.isLoggedIn = false
            showCatalog()
            addBag()

            logIn()

            onNodeWithText("Bag size").assertIsDisplayed()
            onNodeWithText("Bean 0").assertIsDisplayed()
        }

    @Test
    fun `given a logged-out user when they log in from the bags then the bags are shown`() =
        runComposeUiTest {
            auth.isLoggedIn = false
            showCatalog()
            onNodeWithText("Bags").performClick()
            onNodeWithText("Log in to see your bags").assertIsDisplayed()

            onNodeWithText("Log in").performClick()
            logIn()

            onNodeWithText("You have no open bags. Choose a bean to add one.").assertIsDisplayed()
        }

    @Test
    fun `given a chosen method when another main screen is closed then it is still chosen`() =
        runComposeUiTest {
            bags.bags = listOf(Bag(BagId("open"), BeanId("0"))).right()
            setContent { App() }
            onNodeWithText("Home").assertIsSelected()
            onNode(hasText("Espresso") and hasClickAction()).assertIsSelected()
            onNodeWithText("Pour-over").performClick()

            onNodeWithText("Bags").performClick()
            onNodeWithText("My bags").assertIsDisplayed()
            onNodeWithText("Home").performClick()

            onNode(hasText("Pour-over") and hasClickAction()).assertIsSelected()
        }

    @Test
    fun `given an open bag when an espresso is logged from home then home shows it`() =
        runComposeUiTest {
            bags.bags = listOf(Bag(BagId("open"), BeanId("0"))).right()
            setContent { App() }
            onNodeWithText("Log brew").performScrollTo().performClick()
            onNodeWithContentDescription("Grind").performTextInput("14")
            onNodeWithText("Dose").performTextInput("18")
            onNodeWithText("Save").performClick()

            onNodeWithText("Same as the last brew").assertExists()
            onNodeWithText("Recent brews").assertExists()
            assertEquals(BagId("open"), brews.saved.single().bagId)
        }

    @Test
    fun `given a pour-over when logged from home then the bean shows it`() = runComposeUiTest {
        bags.bags = listOf(Bag(BagId("open"), BeanId("0"))).right()
        setContent { App() }
        onNodeWithText("Pour-over").performClick()
        onNodeWithText("Log brew").performScrollTo().performClick()
        onNodeWithContentDescription("Grind").performTextInput("40")
        onNodeWithText("Dose").performScrollTo().performTextInput("15")
        onNodeWithText("Water").performScrollTo().performTextInput("250")
        onNodeWithText("Temperature").performScrollTo().performTextInput("94")
        onNodeWithText("Time").performScrollTo().performTextInput("165")
        onNodeWithText("Save").performClick()

        onNodeWithText("Recent brews").performScrollTo()
        onNode(hasText("Pour-over", substring = true) and hasText("Bean 0"))
            .performScrollTo()
            .performClick()
        onNodeWithText(
                "Pour-over \u00B7 Grind 40 \u00B7 15 g in \u00B7 250 g water \u00B7 94 \u00B0C \u00B7 2:45"
            )
            .assertExists()
    }

    @Test
    fun `given a timed brew when it is logged then home is shown again`() = runComposeUiTest {
        bags.bags = listOf(Bag(BagId("open"), BeanId("0"))).right()
        setContent { App() }
        onNodeWithText("Start brew").performScrollTo().performClick()
        onNodeWithText("Home").assertDoesNotExist()
        onNodeWithText("Start").performClick()
        mainClock.advanceTimeBy(1_000)
        onNodeWithText("Pause").performClick()
        onNodeWithText("Log this brew").performClick()
        onNodeWithText("How was it?").assertIsDisplayed()

        onNodeWithContentDescription("Go back").performClick()
        onNodeWithText("Resume").assertIsDisplayed()
        onNodeWithText("Log this brew").performClick()
        onNodeWithContentDescription("Grind").performTextInput("14")
        onNodeWithText("Dose").performScrollTo().performTextInput("18")
        onNodeWithText("Time").performScrollTo().performTextReplacement("28")
        onNodeWithText("Save").performClick()

        onNodeWithText("Home").assertIsSelected()
        assertEquals(28.0, brews.saved.single().timeS)
    }

    @Test
    fun `given a grinder when its usual setting is changed then it is stored`() = runComposeUiTest {
        setContent { App() }
        onNodeWithText("Gear").performClick()
        onNodeWithText("Grind settings").performClick()
        onNodeWithContentDescription("Set the usual setting for Espresso").performClick()
        onNodeWithContentDescription("Decrease espresso, grind").performClick()
        onNodeWithText("Save").performClick()

        onNodeWithText("My gear").assertIsDisplayed()
        assertEquals(listOf(30.0), gear.references.map { it.grind.main })
        onNodeWithText("Grind settings").performClick()
        onNodeWithContentDescription("Remove the usual setting for Espresso").performClick()
        onNodeWithText("Save").performClick()
        assertEquals(emptyList(), gear.references)
    }

    @Test
    fun `given a recipe on the screen of a bag when it is brewed then the bag is shown again`() =
        runComposeUiTest {
            bags.bags = listOf(Bag(BagId("open"), BeanId("0"), weightG = 250.0)).right()
            recipes = sampleHome.recipes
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
    fun `given a logged-out user when they log in on home then home is shown`() = runComposeUiTest {
        auth.isLoggedIn = false
        setContent { App() }
        onNodeWithText("Log in").performClick()
        logIn()

        onNodeWithText("Choose a bean").performClick()

        onNode(hasText("Catalog") and isHeading()).assertIsDisplayed()
    }

    @Test
    fun `given a bag when it is finished and bought again then it is with the finished bags`() =
        runComposeUiTest {
            bags.bags = listOf(Bag(BagId("old"), BeanId("0"))).right()
            showCatalog()
            onNodeWithText("Bags").performClick()
            onNodeWithText("Bean 0").performClick()
            onNodeWithText("Finish").performClick()
            onNodeWithText("Brew this bag").assertDoesNotExist()
            onNodeWithContentDescription("Go back").performClick()

            onNodeWithText("Finished \u00B7 1").performClick()
            onNodeWithText("Bean 0").performClick()
            onNodeWithText("Buy again").performClick()
            onNodeWithText("Save").performClick()

            onNodeWithText("Open \u00B7 1").assertIsDisplayed()
            assertEquals(listOf("0", "0"), bags.bags.getOrNull()?.map { it.beanId.value })
        }

    @Test
    fun `given a bag when it is deleted then the bags are shown without it`() = runComposeUiTest {
        bags.bags = listOf(Bag(BagId("old"), BeanId("0"))).right()
        showCatalog()
        onNodeWithText("Bags").performClick()
        onNodeWithText("Bean 0").performClick()

        onNodeWithText("Delete").performClick()
        onNode(hasText("Delete") and hasAnyAncestor(isDialog())).performClick()

        onNodeWithText("Open \u00B7 0").assertIsDisplayed()
        assertEquals(listOf(BagId("old")), bags.deleted)
    }

    @Test
    fun `given a grinder when its burrs were moved then a brew starts without its old setting`() =
        runComposeUiTest {
            val own = gear.own.single()
            brews.brews = listOf(minimalBrew.copy(beanId = BeanId("0"), grinderId = own.id)).right()
            showCatalog()
            onNodeWithText("Gear").performClick()
            onNodeWithText("Gear").assertIsSelected()
            onNodeWithText("Sage the Smart Grinder Pro").performClick()
            onNodeWithText("Gear").assertDoesNotExist()
            onNodeWithText("Nickname").performTextInput("Kitchen")
            onNodeWithText("I moved the burrs").performScrollTo().performClick()
            onNodeWithText("Save").performClick()
            onNodeWithText("Kitchen").assertIsDisplayed()

            onNodeWithText("Catalog").performClick()
            onNodeWithText("Bean 0").performClick()
            onNodeWithText("Log brew").performClick()

            onNodeWithText("Kitchen").assertIsDisplayed()
            onNodeWithContentDescription("Grind").assertTextEquals("")
            onNodeWithText("18").assertExists()
        }

    @Test
    fun `given a logged-out user when they add a brewer after a login then it can be deleted`() =
        runComposeUiTest {
            auth.isLoggedIn = false
            showCatalog()
            onNodeWithText("Gear").performClick()
            onNodeWithText("Log in").performClick()
            logIn()
            onNodeWithText("Add brewer").performClick()
            onNodeWithText("Sage the Bambino Plus").performClick()
            onNodeWithText("Save").performClick()

            onNodeWithText("Sage the Bambino Plus").performClick()
            onNodeWithText("Delete brewer").performScrollTo().performClick()
            onNodeWithText("Delete").performClick()

            onNodeWithText("You have no brewers yet").assertIsDisplayed()
        }

    @Test
    fun `given a known bag when it is scanned then the form for it opens after a login`() =
        runComposeUiTest {
            auth.isLoggedIn = false
            addBarcodes("0871")
            showCatalog()

            onNodeWithContentDescription("Scan barcode").performClick()
            logIn()

            onNodeWithText("Bean 0").assertIsDisplayed()
            onNodeWithText("Save").performClick()
            waitForIdle()
            assertEquals(listOf(BeanId("0")), bags.saved.map { it.beanId })
        }

    @Test
    fun `given two beans with one barcode when scanned then the catalog shows those`() =
        runComposeUiTest {
            addBarcodes("871", "0871")
            barcode = "0871"
            showCatalog()

            onNodeWithContentDescription("Scan barcode").performClick()

            onNodeWithText("Bean 0").assertIsDisplayed()
            onNodeWithText("Bean 1").assertIsDisplayed()
            onNodeWithText("Bean 2").assertDoesNotExist()
        }

    @Test
    fun `given an unknown bag when its bean is added then the form for the bag follows`() =
        runComposeUiTest {
            showCatalog()

            onNodeWithContentDescription("Scan barcode").performClick()
            onNodeWithText("Name").performTextInput("Gesha")
            onNodeWithText("Save").performClick()
            waitForIdle()
            assertEquals("871", beans.attempts.single().barcode)
            onNodeWithText("Bag size").assertExists()

            onNodeWithContentDescription("Go back").performClick()
            onNodeWithText("Log brew").assertIsDisplayed()
        }

    @Test
    fun `given a shop when its beans are added then the catalog shows them`() = runComposeUiTest {
        showCatalog()
        onNodeWithContentDescription("Add to catalog").performClick()
        onNodeWithText("From a shop").performScrollTo().performClick()
        onNodeWithText("Address of the shop").performTextInput("kiln.example")
        onNodeWithText("Read shop").performClick()
        onNodeWithText("Choose all").performClick()
        onNodeWithText("Add 2 beans").performClick()

        onNode(hasText("Catalog") and isHeading()).assertIsDisplayed()
        onNodeWithText("Search beans, roasters, gear").performTextInput("Morning")
        onNodeWithText("Morning Blend").assertIsDisplayed()
    }

    /** Gives the first beans these [barcodes]. */
    private fun addBarcodes(vararg barcodes: String) = barcodes.forEachIndexed { index, code ->
        beans.beans[index] = beans.beans[index].copy(barcode = code)
    }

    private companion object {
        const val LAST = 40
    }
}
