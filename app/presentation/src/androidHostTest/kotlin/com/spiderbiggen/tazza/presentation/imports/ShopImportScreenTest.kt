package com.spiderbiggen.tazza.presentation.imports

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.models.ShopImport
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.preview.completeBean
import com.spiderbiggen.tazza.presentation.preview.sampleShop
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.collections.immutable.persistentSetOf
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class ShopImportScreenTest {
    private val calls = mutableListOf<Any>()

    private fun state(
        shop: ShopImport? = sampleShop,
        selection: ShopSelection = ShopSelection(),
        request: ImportRequest = ImportRequest.Idle,
    ) =
        MapShopImportUiState()(
            shop,
            selection,
            FilledFields(hasAddress = true, hasRoasterName = shop != null),
            request,
        )

    private fun ComposeUiTest.show(state: ShopImportUiState, name: String = "Kiln & Co") =
        setContent {
            TazzaTheme {
                ShopImportScreen(
                    state,
                    TextFieldState("kiln.example"),
                    TextFieldState(name),
                    ShopImportActions(
                        onRead = { calls += "read" },
                        onToggle = { calls += it },
                        onToggleAll = { calls += "all" },
                        onToggleOther = { calls += "other" },
                        onAdd = { calls += "add" },
                        onLogin = { calls += "login" },
                    ),
                )
            }
        }

    private fun ComposeUiTest.scrollTo(text: String) =
        onNode(hasScrollToIndexAction()).performScrollToNode(hasText(text))

    @Test
    fun `given a shop when shown then its coffees can be chosen`() = runComposeUiTest {
        show(state(selection = ShopSelection(persistentSetOf(completeBean.id))))

        onNodeWithText("This roaster is in the catalog. The beans are added to it.").assertExists()
        onNodeWithText("Choose all").performClick()
        onNodeWithText("Add 1 bean").performClick()
        scrollTo("Pink Bourbon")
        onNodeWithText("Pink Bourbon").assertIsOn().performClick()
        scrollTo("Morning Blend")
        onNodeWithText("Morning Blend").assertIsOff()
        scrollTo("House Espresso")
        onNodeWithText("House Espresso").assertIsNotEnabled()
        onNodeWithText("In catalog", useUnmergedTree = true).assertExists()
        scrollTo("Show 1 other product")
        onNodeWithText("Show 1 other product").performClick()

        assertEquals(listOf("all", "add", completeBean.id, "other"), calls)
    }

    @Test
    fun `given nothing chosen when shown then it cannot be added`() = runComposeUiTest {
        show(state(), name = "Other")

        onNodeWithText("Choose beans to add").assertIsNotEnabled()
        onNodeWithText("This roaster is in the catalog. The beans are added to it.")
            .assertDoesNotExist()
    }

    @Test
    fun `given all chosen and others shown when shown then both can be undone`() =
        runComposeUiTest {
            show(state(selection = ShopSelection(state().all, showsOther = true)))

            onNodeWithText("Choose none").assertExists()
            onNodeWithText("Add 2 beans").assertExists()
            scrollTo("Hide other products")
        }

    @Test
    fun `given an expired login when reading then a login is offered`() = runComposeUiTest {
        show(state(null, request = ImportRequest.ReadFailed(ErrorMessage.LoginExpired)))

        onNodeWithText("Log in").performClick()
        onNodeWithText("Read shop").performClick()

        assertEquals(listOf<Any>("login", "read"), calls)
    }

    @Test
    fun `given a shop without coffee when shown then it says so`() = runComposeUiTest {
        val others = sampleShop.products.filter { !it.isCoffee }
        show(state(sampleShop.copy(products = others)))

        onNodeWithText("Nothing here looks like coffee.").assertExists()
        onNodeWithText("Choose all").assertDoesNotExist()
    }
}
