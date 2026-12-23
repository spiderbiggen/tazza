package com.spiderbiggen.tazza.presentation.beans

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.RoastLevel
import com.spiderbiggen.tazza.domain.usecases.BeanWithRoaster
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.preview.blendBean
import com.spiderbiggen.tazza.presentation.preview.completeBean
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import com.spiderbiggen.tazza.presentation.preview.sampleBeans
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class BeanListScreenTest {
    private val clicked = mutableListOf<BeanId>()
    private var retries = 0
    private var adds = 0

    /** The only bean; the button to add one can be clicked too. */
    private val row = hasClickAction() and !hasContentDescription("Add bean")

    private fun ComposeUiTest.show(state: BeanListUiState) = setContent {
        TazzaTheme {
            BeanListScreen(
                state,
                onBeanClick = { clicked += it },
                onAddBean = { adds++ },
                onRetry = { retries++ },
            )
        }
    }

    private fun content(bean: Bean, roaster: String? = null) =
        BeanListUiState.Content(persistentListOf(BeanWithRoaster(bean, roaster)))

    @Test
    fun `given a complete bean when shown then its row has every fact`() = runComposeUiTest {
        show(content(completeBean, "Kiln & Co"))

        onNode(row)
            .assertTextEquals("Pink Bourbon", "Kiln & Co \u00B7 Colombia", "Red apple, Caramel")
        onNodeWithContentDescription("Medium-light roast", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun `given a bean with only a name when shown then its row has nothing else`() =
        runComposeUiTest {
            show(content(nameOnlyBean))

            onNode(row).assertTextEquals("Mystery Bag")
            onNode(hasContentDescription("roast", substring = true), useUnmergedTree = true)
                .assertDoesNotExist()
        }

    @Test
    fun `given a blend with a country when shown then its origin is blend`() = runComposeUiTest {
        show(content(blendBean))

        onNode(row).assertTextEquals("House Espresso", "Blend")
    }

    @Test
    fun `given a load when shown then there is a loading indicator`() = runComposeUiTest {
        show(BeanListUiState.Loading)

        onNodeWithContentDescription("Loading").assertIsDisplayed()
    }

    @Test
    fun `given no beans when shown then it says so without a retry`() = runComposeUiTest {
        show(BeanListUiState.Content(persistentListOf()))

        onNodeWithText("No beans yet").assertIsDisplayed()
        onNodeWithText("Retry").assertDoesNotExist()
    }

    @Test
    fun `given a list with or without beans when add is tapped then the callback runs`() {
        runComposeUiTest {
            show(content(nameOnlyBean))
            onNodeWithContentDescription("Add bean").performClick()
        }
        runComposeUiTest {
            show(BeanListUiState.Content(persistentListOf()))
            onNodeWithContentDescription("Add bean").performClick()
            onNodeWithText("Add bean").performClick()
        }

        assertEquals(3, adds)
    }

    @Test
    fun `given an unreachable server when retry is tapped then the callback runs`() =
        runComposeUiTest {
            show(BeanListUiState.Error(ErrorMessage.Unavailable))

            onNodeWithText("Can't reach the server").assertIsDisplayed()
            onNodeWithText("Retry").performClick()

            assertEquals(1, retries)
        }

    @Test
    fun `given several beans when a row is tapped then its id is passed on`() = runComposeUiTest {
        show(BeanListUiState.Content(sampleBeans.toImmutableList()))

        onNode(hasText("House Espresso") and hasClickAction()).performClick()

        assertEquals(listOf(blendBean.id), clicked)
    }

    @Test
    fun `given every roast level when shown then each meter is described by its name`() =
        runComposeUiTest {
            val beans =
                RoastLevel.entries.map { level ->
                    val bean = nameOnlyBean.copy(id = BeanId(level.name), roastLevel = level)
                    BeanWithRoaster(bean, null)
                }
            show(BeanListUiState.Content(beans.toImmutableList()))

            listOf("Light", "Medium-light", "Medium", "Medium-dark", "Dark").forEach {
                onNodeWithContentDescription("$it roast", useUnmergedTree = true).assertExists()
            }
        }

    @Test
    fun `given an unknown error when shown then the message is general`() = runComposeUiTest {
        show(BeanListUiState.Error(ErrorMessage.Unknown))

        onNodeWithText("Something went wrong").assertIsDisplayed()
        onNodeWithText("Retry").assertIsDisplayed()
    }
}
