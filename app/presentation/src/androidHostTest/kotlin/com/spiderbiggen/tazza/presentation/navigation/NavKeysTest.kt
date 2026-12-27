package com.spiderbiggen.tazza.presentation.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.UserGrinderId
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
                BeanDetailKey(BeanId("bean-1")),
                LogBrewKey(BeanId("bean-1")),
                LogBrewKey(BeanId("bean-1"), BagId("bag-1")),
                LogBrewKey(BeanId("bean-1"), brewId = BrewId("brew-1")),
                BrewDetailKey(BeanId("bean-1"), BrewId("brew-1")),
                RecipeListKey,
                MethodFormKey(MethodId("method-1"), isNew = true),
                RecipeFormKey(RecipeId("recipe-1"), isNew = true, copyOf = RecipeId("recipe-2")),
                LogBrewKey(
                    BeanId("bean-1"),
                    BagId("bag-1"),
                    BrewPlan(MethodId("method-1"), main = 14.0),
                ),
                TimerKey(BeanId("bean-1"), BagId("bag-1"), sampleSetup),
                BagListKey,
                BagDetailKey(BagId("bag-1")),
                BagFormKey(BeanId("bean-1")),
                BagFormKey(BeanId("bean-1"), BagId("bag-1")),
                AddToCatalogKey,
                ShopImportKey,
                BeanFormKey(BeanId("bean-1")),
                CatalogFormKey(CatalogKind.Grinder, "model-1", isNew = true),
                BeanFormKey(),
                BeanFormKey(name = "Gesha"),
                GearKey,
                AccountKey,
                GearFormKey(GearKind.Grinder, "grinder-1", isNew = true),
                GearFormKey(GearKind.Brewer, "brewer-1", isNew = false),
                GearFormKey(GearKind.Brewer, "brewer-2", isNew = true, modelId = "model-1"),
                GrindSettingsKey(UserGrinderId("grinder-1")),
                LoginKey(LogBrewKey(BeanId("bean-1"))),
                LoginKey(BeanFormKey()),
                LoginKey(),
            )

        val saved = encodeToSavedState(serializer, backStack, navConfiguration)

        assertEquals(backStack, decodeFromSavedState(serializer, saved, navConfiguration))
    }
}
