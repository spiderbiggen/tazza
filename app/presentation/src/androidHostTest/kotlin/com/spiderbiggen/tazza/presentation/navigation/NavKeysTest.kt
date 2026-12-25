package com.spiderbiggen.tazza.presentation.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import com.spiderbiggen.tazza.presentation.brews.BrewPlan
import com.spiderbiggen.tazza.presentation.catalog.CatalogKind
import com.spiderbiggen.tazza.presentation.gear.GearKind
import com.spiderbiggen.tazza.presentation.preview.sampleSetup
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.builtins.ListSerializer
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class NavKeysTest {
    @Test
    fun `given a back stack with every key when saved and restored then it is the same`() {
        val serializer = ListSerializer(PolymorphicSerializer(NavKey::class))
        val backStack =
            listOf(
                HomeKey,
                CatalogKey,
                BeanDetailKey("bean-1"),
                LogBrewKey("bean-1"),
                LogBrewKey("bean-1", "bag-1"),
                LogBrewKey("bean-1", brewId = "brew-1"),
                BrewDetailKey("bean-1", "brew-1"),
                RecipeListKey,
                MethodFormKey("method-1", isNew = true),
                RecipeFormKey("recipe-1", isNew = true, copyOf = "recipe-2"),
                LogBrewKey("bean-1", "bag-1", BrewPlan("method-1", main = 14.0)),
                TimerKey("bean-1", "bag-1", sampleSetup),
                BagListKey,
                BagDetailKey("bag-1"),
                BagFormKey("bean-1"),
                BagFormKey("bean-1", "bag-1"),
                AddToCatalogKey,
                ShopImportKey,
                BeanFormKey("bean-1"),
                CatalogFormKey(CatalogKind.Grinder, "model-1", isNew = true),
                BeanFormKey(),
                BeanFormKey(name = "Gesha"),
                GearKey,
                AccountKey,
                GearFormKey(GearKind.Grinder, "grinder-1", isNew = true),
                GearFormKey(GearKind.Brewer, "brewer-1", isNew = false),
                GearFormKey(GearKind.Brewer, "brewer-2", isNew = true, modelId = "model-1"),
                GrindSettingsKey("grinder-1"),
                LoginKey(LogBrewKey("bean-1")),
                LoginKey(BeanFormKey()),
                LoginKey(),
            )

        val saved = encodeToSavedState(serializer, backStack, navConfiguration)

        assertEquals(backStack, decodeFromSavedState(serializer, saved, navConfiguration))
    }
}
