package com.spiderbiggen.tazza.presentation

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.repositories.CatalogChanges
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
class LargeWindowTest {
    private val changes = CatalogChanges()
    private val beans =
        FakeBeanRepository(
            List(2) {
                nameOnlyBean.copy(id = BeanId("$it"), name = "Bean $it", process = "Process $it")
            },
            changes,
        )

    @OptIn(DelicateCoilApi::class)
    @BeforeTest
    fun setUp() {
        SingletonImageLoader.reset()
        startKoin { modules(presentationModule, fakeRepositories(beans, changes = changes)) }
    }

    @AfterTest fun tearDown() = stopKoin()

    private val catalogItem = hasText("Catalog") and hasClickAction()

    private fun ComposeUiTest.showCatalog() {
        setContent { App() }
        onNode(catalogItem).performClick()
    }

    @Test
    @Config(qualifiers = "w700dp-h900dp")
    fun `given a medium window then a rail is at the side and a bean covers the list`() =
        runComposeUiTest {
            showCatalog()
            val item = onNode(catalogItem).assertIsSelected().getUnclippedBoundsInRoot()
            assertTrue(item.right < 100.dp)
            assertTrue(item.bottom < onRoot().getUnclippedBoundsInRoot().bottom / 2)

            onNodeWithText("Bean 0").performClick()

            onNodeWithText("Process 0").assertIsDisplayed()
            onNodeWithText("Bean 1").assertDoesNotExist()
        }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `given a large window when beans are chosen then each is shown next to the list`() =
        runComposeUiTest {
            showCatalog()
            onNodeWithText("Choose a bean to see it here").assertIsDisplayed()

            onNodeWithText("Bean 0").performClick()
            onNodeWithText("Process 0").assertIsDisplayed()
            onNode(hasText("Bean 0") and hasClickAction()).assertIsSelected()

            onNodeWithText("Bean 1").performClick()
            onNodeWithText("Process 1").assertIsDisplayed()
            onNodeWithText("Process 0").assertDoesNotExist()
            // The catalog was loaded for Home and once for the list.
            assertEquals(2, beans.listLoads)

            onNodeWithContentDescription("Go back").performClick()
            onNodeWithText("Choose a bean to see it here").assertIsDisplayed()
        }

    @Test
    @Config(qualifiers = "w1000dp-h800dp")
    fun `given a chosen bean when a form from the list is closed then both are shown again`() =
        runComposeUiTest {
            showCatalog()
            onNodeWithText("Bean 0").performClick()

            onNodeWithContentDescription("Add to catalog").performClick()
            onNode(hasText("Catalog") and isHeading()).assertDoesNotExist()
            onNodeWithContentDescription("Go back").performClick()

            onNode(hasText("Catalog") and isHeading()).assertIsDisplayed()
            onNodeWithText("Process 0").assertIsDisplayed()
        }
}
