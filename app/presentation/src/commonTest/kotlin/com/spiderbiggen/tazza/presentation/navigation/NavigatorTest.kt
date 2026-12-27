package com.spiderbiggen.tazza.presentation.navigation

import androidx.navigation3.runtime.NavKey
import com.spiderbiggen.tazza.domain.models.BeanId
import kotlin.test.Test
import kotlin.test.assertEquals

class NavigatorTest {
    private val backStack = mutableListOf<NavKey>(CatalogKey)
    private val navigator = Navigator(backStack)
    private val bean = BeanDetailKey(BeanId("bean"))

    @Test
    fun `given the first screen when going back then it stays`() {
        navigator.goBack()

        assertEquals(listOf<NavKey>(CatalogKey), backStack)
    }

    @Test
    fun `given a screen that is no longer shown when it acts then nothing happens`() {
        navigator.open(CatalogKey, bean)

        navigator.open(CatalogKey, bean)
        navigator.close(BeanFormKey())
        navigator.replace(BeanFormKey(), BagListKey)

        assertEquals(listOf(CatalogKey, bean), backStack)
    }

    @Test
    fun `given a form when it is replaced then going back skips it`() {
        navigator.open(CatalogKey, BeanFormKey())
        navigator.replace(BeanFormKey(), bean)

        assertEquals(listOf(CatalogKey, bean), backStack)
        navigator.close(bean)
        assertEquals(listOf<NavKey>(CatalogKey), backStack)
    }

    @Test
    fun `given any screen when a main one is shown then only the first is below it`() {
        navigator.open(CatalogKey, bean)

        navigator.showMain(BagListKey)
        assertEquals(listOf(CatalogKey, BagListKey), backStack)

        navigator.open(BagListKey, BagFormKey(BeanId("bean")))
        navigator.showMain(BagListKey)
        assertEquals(listOf(CatalogKey, BagListKey), backStack)

        navigator.showMain(CatalogKey)
        assertEquals(listOf<NavKey>(CatalogKey), backStack)
    }

    @Test
    fun `given two panes when another bean is chosen then it takes the place of the first`() {
        navigator.hasTwoPanes = true
        navigator.open(CatalogKey, bean)

        navigator.open(CatalogKey, BeanDetailKey(BeanId("other")))

        assertEquals(listOf(CatalogKey, BeanDetailKey(BeanId("other"))), backStack)
    }

    @Test
    fun `given two panes when a form is opened from the list then it covers both`() {
        navigator.hasTwoPanes = true
        navigator.open(CatalogKey, bean)

        navigator.open(CatalogKey, AddToCatalogKey)
        // The list is covered now.
        navigator.open(CatalogKey, bean)

        assertEquals(listOf(CatalogKey, bean, AddToCatalogKey), backStack)
    }

    @Test
    fun `given two panes when the screen below is not the list then it cannot act`() {
        navigator.hasTwoPanes = true
        val form = LogBrewKey(BeanId("bean"))
        navigator.open(CatalogKey, bean)
        navigator.open(bean, form)

        navigator.open(bean, form)

        assertEquals(listOf(CatalogKey, bean, form), backStack)
    }
}
