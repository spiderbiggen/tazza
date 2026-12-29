package com.spiderbiggen.tazza.presentation

import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.presentation.navigation.BagListKey
import com.spiderbiggen.tazza.presentation.navigation.BeanDetailKey
import com.spiderbiggen.tazza.presentation.navigation.GearKey
import com.spiderbiggen.tazza.presentation.navigation.HomeKey
import kotlin.test.Test
import kotlin.test.assertEquals

class MainScreenTest {
    @Test
    fun `given another main screen then the order in the bar gives the side`() {
        assertEquals(1, MainScreen.Bags.sideOf(HomeKey))
        assertEquals(1, MainScreen.Gear.sideOf(HomeKey))
        assertEquals(-1, MainScreen.Home.sideOf(GearKey))
        assertEquals(-1, MainScreen.Bags.sideOf(GearKey))
    }

    @Test
    fun `given a screen that is not in the bar then there is no side`() {
        assertEquals(0, MainScreen.Catalog.sideOf(BeanDetailKey(BeanId("bean"))))
        assertEquals(0, MainScreen.Bags.sideOf(BagListKey))
        assertEquals(0, MainScreen.Home.sideOf(null))
    }
}
