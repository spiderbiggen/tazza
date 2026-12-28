package com.spiderbiggen.tazza.presentation.catalog

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTextExactly
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.runComposeUiTest
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BeanWithRoaster
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.FlavorTagId
import com.spiderbiggen.tazza.domain.models.RoastLevel
import com.spiderbiggen.tazza.domain.models.User
import com.spiderbiggen.tazza.domain.models.UserId
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.LoadingIndicatorDelay
import com.spiderbiggen.tazza.presentation.gear.GearKind
import com.spiderbiggen.tazza.presentation.preview.aliasedModel
import com.spiderbiggen.tazza.presentation.preview.bambinoPlus
import com.spiderbiggen.tazza.presentation.preview.blendBean
import com.spiderbiggen.tazza.presentation.preview.completeBean
import com.spiderbiggen.tazza.presentation.preview.kiln
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import com.spiderbiggen.tazza.presentation.preview.sampleCatalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class CatalogScreenTest {
    private val called = mutableListOf<Any>()
    private var selection by mutableStateOf(CatalogSelection())

    private fun ComposeUiTest.show(content: CatalogContent) = setContent {
        // As the mapper does.
        val hasFilter = selection != selection.withoutBeanFilters()
        val shown = (content as? CatalogContent.Loaded)?.copy(hasBeanFilter = hasFilter) ?: content
        TazzaTheme {
            CatalogScreen(
                CatalogUiState(selection, shown),
                TextFieldState(selection.query),
                CatalogActions(
                    onBeanClick = { called += it },
                    onAdd = { called += "new" },
                    onAddBag = { called += "bag" to it },
                    onAddGear = { kind, id -> called += kind to id },
                    onEdit = { kind, id -> called += kind to id },
                    onSelect = { selection = it(selection) },
                    onRetry = { called += "retry" },
                ),
            )
        }
    }

    private fun beans(vararg beans: Pair<Bean, String?>) =
        CatalogContent.Loaded(
            CatalogMatches(
                beans
                    .map { (bean, name) -> CatalogBean(BeanWithRoaster(bean, name)) }
                    .toImmutableList()
            )
        )

    private fun ComposeUiTest.scrollTo(text: String) =
        onNode(hasScrollToIndexAction()).performScrollToNode(hasText(text))

    @Test
    fun `given a complete bean when shown then its row has every fact`() = runComposeUiTest {
        show(beans(completeBean to "Kiln & Co"))

        onNode(hasText("Pink Bourbon"))
            .assertTextEquals("Pink Bourbon", "Kiln & Co \u00B7 Colombia", "Red apple, Caramel")
        onNodeWithContentDescription("Medium-light roast", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun `given a bean with only a name when shown then its row has nothing else`() =
        runComposeUiTest {
            show(beans(nameOnlyBean to null))

            onNode(hasText("Mystery Bag")).assertTextEquals("Mystery Bag")
            onNode(hasContentDescription("roast", substring = true), useUnmergedTree = true)
                .assertDoesNotExist()
        }

    @Test
    fun `given a blend with a country when shown then its origin is blend`() = runComposeUiTest {
        show(beans(blendBean to null))

        onNode(hasText("House Espresso")).assertTextEquals("House Espresso", "Blend")
    }

    @Test
    fun `given every roast level when shown then each meter is described by its name`() =
        runComposeUiTest {
            val levels =
                RoastLevel.entries.map {
                    nameOnlyBean.copy(id = BeanId(it.name), roastLevel = it) to null
                }
            show(beans(*levels.toTypedArray()))

            listOf("Light", "Medium-light", "Medium", "Medium-dark", "Dark").forEach {
                onNodeWithContentDescription("$it roast", useUnmergedTree = true).assertExists()
            }
        }

    @Test
    fun `given everything when shown then each kind has a heading and its facts`() =
        runComposeUiTest {
            show(sampleCatalog)

            listOf("Beans", "Roasters", "Grinders", "Brewers").forEach {
                onNode(hasScrollToIndexAction()).performScrollToNode(hasText(it) and isHeading())
                onNode(hasText(it) and isHeading()).assertIsDisplayed()
            }
            scrollTo("Sage the Bambino Plus")
            onNodeWithText("Espresso \u00B7 temperature not known").assertIsDisplayed()
        }

    @Test
    fun `given one kind when chosen then there is no heading`() = runComposeUiTest {
        show(sampleCatalog)
        onNode(hasText("All") and hasClickAction()).assertIsSelected()

        onNode(hasText("Beans") and hasClickAction()).performClick()

        onNode(hasText("Beans") and hasClickAction()).assertIsSelected()
        onNode(hasText("Beans") and isHeading()).assertDoesNotExist()
    }

    @Test
    fun `given rows when tapped then each leads to its own form or screen`() = runComposeUiTest {
        show(sampleCatalog)
        onNodeWithText("Pink Bourbon").performClick()
        onNodeWithContentDescription("Add bag: Pink Bourbon").performClick()
        onNodeWithText("In bags").assertExists()
        onNodeWithContentDescription("Add bag: House Espresso").assertDoesNotExist()
        scrollTo("Sage the Smart Grinder Pro")
        onNodeWithContentDescription("Add: Sage the Smart Grinder Pro").performClick()
        scrollTo("Sage the Bambino Plus")
        onNodeWithContentDescription("Add: Sage the Bambino Plus").performClick()

        val expected =
            listOf<Any>(
                completeBean.id,
                "bag" to completeBean.id,
                GearKind.Grinder to aliasedModel.id.value,
                GearKind.Brewer to bambinoPlus.id.value,
            )
        assertEquals(expected, called)
    }

    @Test
    fun `given a roaster when tapped then its beans are searched`() = runComposeUiTest {
        selection = CatalogSelection("ki", CatalogType.Roasters, roast = RoastGroup.Dark)
        show(sampleCatalog)
        onNode(hasText("Netherlands")).performClick()

        assertEquals(CatalogSelection("Kiln & Co", CatalogType.Beans), selection)
    }

    @Test
    fun `given rows of the user and of others when shown then only the own ones can be edited`() =
        runComposeUiTest {
            val me = User(UserId("me"), "barista")
            val matches =
                CatalogMatches(
                    roasters = persistentListOf(kiln.copy(createdBy = me.id)),
                    grinders = persistentListOf(aliasedModel.copy(createdBy = me.id)),
                    brewers = persistentListOf(bambinoPlus),
                )
            show(CatalogContent.Loaded(matches, user = me))

            onNodeWithContentDescription("Edit Kiln & Co").performClick()
            onNodeWithContentDescription("Edit Sage the Smart Grinder Pro").performClick()
            onNodeWithContentDescription("Edit Sage the Bambino Plus").assertDoesNotExist()

            val expected =
                listOf<Any>(
                    CatalogKind.Roaster to kiln.id.value,
                    CatalogKind.Grinder to aliasedModel.id.value,
                )
            assertEquals(expected, called)
        }

    @Test
    fun `given an admin when shown then a built-in model can be edited`() = runComposeUiTest {
        val admin = User(UserId("me"), "barista", isAdmin = true)
        show(
            CatalogContent.Loaded(
                CatalogMatches(brewers = persistentListOf(bambinoPlus)),
                user = admin,
            )
        )

        onNodeWithContentDescription("Edit Sage the Bambino Plus").performClick()

        assertEquals(listOf<Any>(CatalogKind.Brewer to bambinoPlus.id.value), called)
    }

    private val options =
        BeanFilterOptions(
            persistentListOf(BeanOrigin("Ethiopia"), BeanOrigin(null)),
            persistentListOf("Washed"),
            persistentListOf(
                FlavorTag(FlavorTagId("a"), "Fruity"),
                FlavorTag(FlavorTagId("b"), "Floral"),
            ),
        )

    private fun ComposeUiTest.showFilters(hasBags: Boolean = true) {
        selection = CatalogSelection(type = CatalogType.Beans)
        show(sampleCatalog.copy(options = options, hasBags = hasBags))
    }

    private fun ComposeUiTest.choose(filter: String, value: String) {
        onNodeWithText(filter).performScrollTo().performClick()
        onNode(hasTextExactly(value) and hasClickAction()).performClick()
        waitForIdle()
    }

    @Test
    fun `given each filter when a value is chosen then its chip shows it until cleared`() =
        runComposeUiTest {
            showFilters()
            onNodeWithText("Clear").assertDoesNotExist()
            choose("Roast", "Light")
            onNodeWithText("Roast: Light").assertIsSelected()
            choose("Origin", "Blend")
            onNodeWithText("Origin: Blend").assertIsSelected()
            choose("Process", "Washed")
            onNodeWithText("Process: Washed").assertIsSelected()
            onNodeWithText("In my bags").performScrollTo().performClick()

            val expected =
                CatalogSelection(
                    type = CatalogType.Beans,
                    roast = RoastGroup.Light,
                    origin = BeanOrigin(null),
                    process = "Washed",
                    isInBags = true,
                )
            assertEquals(expected, selection)

            onNodeWithText("Clear").performScrollTo().performClick()
            assertEquals(CatalogSelection(type = CatalogType.Beans), selection)
            onNodeWithText("Roast").assertIsNotSelected()
        }

    @Test
    fun `given a focused search when a filter is opened then it loses the focus`() =
        runComposeUiTest {
            showFilters()
            val search = onNodeWithText("Search beans, roasters, gear")
            search.performClick()
            search.assertIsFocused()

            choose("Roast", "Light")

            search.assertIsNotFocused()
        }

    @Test
    fun `given a value when any is chosen then the filter is off`() = runComposeUiTest {
        showFilters()
        choose("Roast", "Dark")
        choose("Roast: Dark", "Any")

        assertEquals(CatalogSelection(type = CatalogType.Beans), selection)
    }

    @Test
    fun `given flavours when several are chosen then the sheet closes with its button`() =
        runComposeUiTest {
            showFilters()
            onNodeWithText("Flavour").performScrollTo().performClick()
            onNode(hasText("Fruity") and hasClickAction()).performClick()
            onNodeWithText("Flavour: Fruity").assertExists()
            onNode(hasText("Floral") and hasClickAction()).performClick()
            assertEquals(setOf(FlavorTagId("a"), FlavorTagId("b")), selection.flavorTags)
            onNodeWithText("Flavour: Fruity +1").assertExists()
            onNode(hasText("Fruity") and hasClickAction()).performClick()
            onNodeWithText("Show 3 beans").performClick()
            waitForIdle()

            onNodeWithText("Show 3 beans").assertDoesNotExist()
            assertEquals(setOf(FlavorTagId("b")), selection.flavorTags)
        }

    @Test
    fun `given no known bags when beans are filtered then there is no filter for them`() =
        runComposeUiTest {
            showFilters(hasBags = false)

            onNodeWithText("In my bags").assertDoesNotExist()
        }

    @Test
    fun `given nothing found when shown then it says why and offers to add something`() =
        runComposeUiTest {
            val nothing = CatalogContent.Loaded(CatalogMatches(isEmpty = true))
            selection = CatalogSelection("tea")
            show(nothing)
            onNodeWithText("No match for \u201Ctea\u201D").assertIsDisplayed()
            onNodeWithText("Add to catalog").performClick()
            assertEquals(listOf<Any>("new"), called)

            selection = CatalogSelection(type = CatalogType.Beans)
            onNodeWithText("No beans yet").assertIsDisplayed()
            onNodeWithText("New bean").assertIsDisplayed()
            selection = CatalogSelection(type = CatalogType.Beans, roast = RoastGroup.Dark)
            onNodeWithText("No beans match these filters").assertIsDisplayed()
            selection = CatalogSelection(type = CatalogType.Grinders)
            onNodeWithText("Nothing here yet").assertIsDisplayed()
            onNodeWithText("New grinder").assertIsDisplayed()
        }

    @Test
    fun `given a missing part when shown then it says so with a retry`() = runComposeUiTest {
        show(sampleCatalog.copy(isIncomplete = true))

        onNodeWithText("A part of the catalog could not be loaded.").assertIsDisplayed()
        onNodeWithText("Pink Bourbon").assertIsDisplayed()
        onNodeWithText("Retry").performClick()

        assertEquals(listOf<Any>("retry"), called)
    }

    @Test
    fun `given a load when shown then there is a loading indicator`() = runComposeUiTest {
        show(CatalogContent.Loading)

        mainClock.advanceTimeBy(LoadingIndicatorDelay.inWholeMilliseconds)
        onNodeWithContentDescription("Loading").assertIsDisplayed()
    }

    @Test
    fun `given an unreachable server when retry is tapped then the callback runs`() =
        runComposeUiTest {
            show(CatalogContent.Failed(ErrorMessage.Unavailable))

            onNodeWithText("Can't reach the server").assertIsDisplayed()
            onNodeWithText("Retry").performClick()
            onNodeWithContentDescription("Add to catalog").performClick()

            assertEquals(listOf<Any>("retry", "new"), called)
        }
}
