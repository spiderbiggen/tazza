package com.spiderbiggen.tazza.presentation.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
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
                BeanListKey,
                BeanDetailKey("bean-1"),
                LogBrewKey("bean-1"),
                LogBrewKey("bean-1", "bag-1"),
                BagListKey,
                BagDetailKey("bag-1"),
                BagFormKey("bean-1"),
                BagFormKey("bean-1", "bag-1"),
                AddBeanKey,
                AddGrinderKey("grinder-1"),
                LoginKey(LogBrewKey("bean-1")),
                LoginKey(AddBeanKey),
                LoginKey(),
            )

        val saved = encodeToSavedState(serializer, backStack, navConfiguration)

        assertEquals(backStack, decodeFromSavedState(serializer, saved, navConfiguration))
    }
}
