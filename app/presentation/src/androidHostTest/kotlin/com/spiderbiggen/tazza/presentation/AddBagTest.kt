package com.spiderbiggen.tazza.presentation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import coil3.SingletonImageLoader
import coil3.annotation.DelicateCoilApi
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.repositories.CatalogChanges
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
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
class AddBagTest {
    private val changes = CatalogChanges()
    private val beans =
        FakeBeanRepository(
            List(10) { nameOnlyBean.copy(id = BeanId("$it"), name = "Bean $it") },
            changes,
        )
    private val bags = FakeBagRepository()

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
                    FakeAuthRepository(),
                    FakeBrewRepository(),
                    FakeGear(),
                    FakeRoasterRepository(changes = changes),
                    bags = bags,
                    changes = changes,
                    imports = FakeShopImportRepository(beans = beans),
                ),
            )
        }
    }

    @AfterTest fun tearDown() = stopKoin()

    private fun ComposeUiTest.show() = setContent {
        CompositionLocalProvider(LocalBarcodeScanner provides { ScanResult.Scanned("871") }) {
            App()
        }
    }

    @Test
    fun `given no bags when one is added from home then the user chooses its bean`() =
        runComposeUiTest {
            show()
            onNodeWithText("Add bag").performClick()
            onNode(hasText("Choose a bean") and isHeading()).assertIsDisplayed()

            onNodeWithText("Search beans or roasters").performTextInput("Bean 7")
            onNode(hasText("Bean 7") and !hasSetTextAction()).performClick()
            onNodeWithText("Save").performClick()

            onNodeWithText("Open \u00B7 1").assertIsDisplayed()
            assertEquals("7", bags.saved.single().beanId.value)
            onNodeWithText("Home").performClick()
            onNodeWithText("Add bag").assertDoesNotExist()
        }

    @Test
    fun `given a bean that is not there when a bag is added then it can be added on the way`() =
        runComposeUiTest {
            show()
            onNodeWithText("Bags").performClick()
            onNodeWithContentDescription("Add bag").performClick()
            onNodeWithText("Search beans or roasters").performTextInput("Gesha")
            onNodeWithText("New bean").performClick()
            onNodeWithText("Name").performTextInput("Gesha")
            onNodeWithText("Save").performClick()

            onNodeWithText("Bag size").assertIsDisplayed()
            onNodeWithText("Gesha").assertIsDisplayed()
            onNodeWithContentDescription("Go back").performClick()

            onNode(hasText("Gesha") and !hasSetTextAction()).assertIsDisplayed()
            onNodeWithContentDescription("Go back").performClick()
            onNodeWithText("My bags").assertIsDisplayed()
        }

    @Test
    fun `given a barcode when it is scanned to add a bag then its bean is chosen`() =
        runComposeUiTest {
            beans.beans[3] = beans.beans[3].copy(barcode = "871")
            show()
            onNodeWithText("Bags").performClick()
            onNodeWithContentDescription("Add bag").performClick()
            onNodeWithContentDescription("Scan barcode").performClick()

            onNodeWithText("Bag size").assertIsDisplayed()
            onNodeWithText("Bean 3").assertIsDisplayed()
        }
}
