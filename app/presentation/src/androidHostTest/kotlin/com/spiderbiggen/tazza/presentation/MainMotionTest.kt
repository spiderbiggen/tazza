package com.spiderbiggen.tazza.presentation

import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.DpRect
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import com.spiderbiggen.tazza.domain.models.BeanId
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

private const val HALFWAY_MS = 100L

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class MainMotionTest {
    private val beans =
        FakeBeanRepository(
            List(40) {
                nameOnlyBean.copy(id = BeanId("$it"), name = "Bean $it", process = "Process $it")
            }
        )

    @OptIn(DelicateCoilApi::class)
    @BeforeTest
    fun setUp() {
        SingletonImageLoader.reset()
        startKoin { modules(presentationModule, fakeRepositories(beans)) }
    }

    @AfterTest fun tearDown() = stopKoin()

    private fun item(name: String) = hasText(name) and hasClickAction()

    private fun ComposeUiTest.heading(name: String): DpRect =
        onNode(hasText(name) and isHeading()).getUnclippedBoundsInRoot()

    /** Does [move] and stops the clock while the screens are on their way. */
    private fun ComposeUiTest.halfway(move: () -> Unit) {
        waitForIdle()
        mainClock.autoAdvance = false
        move()
        mainClock.advanceTimeBy(HALFWAY_MS)
    }

    private fun ComposeUiTest.finish() {
        mainClock.autoAdvance = true
        waitForIdle()
    }

    /** The [name] in the bars of both screens is chosen and still at [place]. */
    private fun ComposeUiTest.assertBarStays(name: String, place: DpRect) {
        val items = onAllNodes(item(name)).assertCountEquals(2)
        repeat(2) {
            items[it].assertIsSelected()
            assertEquals(place, items[it].getUnclippedBoundsInRoot())
        }
    }

    @Test
    fun `given the bar when a later and an earlier screen are chosen then they move sideways`() =
        runComposeUiTest {
            setContent { App() }
            val catalogItem = onNode(item("Catalog")).getUnclippedBoundsInRoot()
            onNode(item("Gear")).click()
            val gear = heading("My gear")

            halfway { onNode(item("Catalog")).click() }
            val catalog = heading("Catalog")
            assertTrue(heading("My gear").left > gear.left)
            assertEquals(gear.top, heading("My gear").top)
            assertBarStays("Catalog", catalogItem)

            finish()
            onNode(hasText("My gear") and isHeading()).assertDoesNotExist()
            assertTrue(catalog.left < heading("Catalog").left)

            val place = heading("Catalog")
            halfway { onNode(item("Gear")).click() }
            assertTrue(heading("Catalog").left < place.left)
            assertTrue(heading("My gear").left > gear.left)
            finish()
            assertEquals(gear, heading("My gear"))
        }

    @Test
    @Config(qualifiers = "w700dp-h900dp")
    fun `given the rail when a later screen is chosen then they move up`() = runComposeUiTest {
        setContent { App() }
        val gearItem = onNode(item("Gear")).getUnclippedBoundsInRoot()
        onNode(item("Catalog")).click()
        val catalog = heading("Catalog")

        halfway { onNode(item("Gear")).click() }

        assertTrue(heading("Catalog").top < catalog.top)
        assertEquals(catalog.left, heading("Catalog").left)
        assertTrue(heading("My gear").top > catalog.top)
        assertBarStays("Gear", gearItem)
    }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `given a bean beside the list when another screen is chosen then both move`() =
        runComposeUiTest {
            setContent { App() }
            onNode(item("Catalog")).click()
            onNodeWithText("Bean 0").click()
            val catalog = heading("Catalog")
            val process = onNodeWithText("Process 0").getUnclippedBoundsInRoot()

            halfway { onNode(item("Home")).click() }

            val moved = heading("Catalog").top - catalog.top
            assertTrue(moved.value > 0)
            assertEquals(
                moved.value,
                (onNodeWithText("Process 0").getUnclippedBoundsInRoot().top - process.top).value,
                absoluteTolerance = 1f,
            )
        }

    @Test
    fun `given a scrolled list when a bean opens and closes above it then it is as it was`() =
        runComposeUiTest {
            setContent { App() }
            onNode(item("Catalog")).click()
            onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Bean 39"))
            val bean = onNodeWithText("Bean 39").getUnclippedBoundsInRoot()

            halfway { onNodeWithText("Bean 39").click() }
            // The bean comes from the right, and the list with its bar moves a little to the left.
            val back = onNodeWithContentDescription("Go back").getUnclippedBoundsInRoot()
            assertTrue(back.left > bean.left)
            assertTrue(
                onNode(hasText("Catalog") and isHeading()).getUnclippedBoundsInRoot().left <
                    bean.left
            )
            finish()
            onNodeWithContentDescription("Go back").click()

            onNodeWithText("Bean 39").assertIsDisplayed()
            assertEquals(bean, onNodeWithText("Bean 39").getUnclippedBoundsInRoot())
        }

    private val finger = DirectNavigationEventInput()

    private fun ComposeUiTest.showCatalogWithGesture() {
        setContent {
            val dispatcher = LocalNavigationEventDispatcherOwner.current!!.navigationEventDispatcher
            DisposableEffect(dispatcher) {
                dispatcher.addInput(finger)
                onDispose { dispatcher.removeInput(finger) }
            }
            App()
        }
        onNode(item("Catalog")).click()
    }

    private fun ComposeUiTest.moveFinger(progress: Float) = runOnIdle {
        if (progress == 0f) finger.backStarted(NavigationEvent())
        else finger.backProgressed(NavigationEvent(progress = progress))
    }

    @Test
    fun `given the back gesture on the catalog when it goes on then the catalog follows it`() =
        runComposeUiTest {
            showCatalogWithGesture()
            val catalog = heading("Catalog")
            val width = onRoot().getUnclippedBoundsInRoot().right

            moveFinger(0f)
            moveFinger(.5f)
            assertEquals(width.value / 2, (heading("Catalog").left - catalog.left).value, 1f)
            assertEquals(
                -width.value / 2,
                (heading("What are we brewing?").left - catalog.left).value,
                1f,
            )

            runOnIdle { finger.backCancelled() }
            assertEquals(catalog, heading("Catalog"))
            onNode(hasText("What are we brewing?")).assertDoesNotExist()

            moveFinger(0f)
            moveFinger(.5f)
            runOnIdle { finger.backCompleted() }
            onNode(hasText("Catalog") and isHeading()).assertDoesNotExist()
            assertEquals(catalog.left, heading("What are we brewing?").left)
        }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `given a bean beside the list when the back gesture closes it then the list stays`() =
        runComposeUiTest {
            showCatalogWithGesture()
            onNodeWithText("Bean 0").click()
            val catalog = heading("Catalog")

            moveFinger(0f)
            moveFinger(.5f)
            assertEquals(catalog, heading("Catalog"))

            runOnIdle { finger.backCompleted() }
            assertEquals(catalog, heading("Catalog"))
            onNodeWithText("Process 0").assertDoesNotExist()
        }
}
