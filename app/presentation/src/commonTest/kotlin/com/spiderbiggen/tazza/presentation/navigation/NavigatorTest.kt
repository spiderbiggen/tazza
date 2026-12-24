package com.spiderbiggen.tazza.presentation.navigation

import androidx.navigation3.runtime.NavKey
import kotlin.test.Test
import kotlin.test.assertEquals

class NavigatorTest {
    private val backStack = mutableListOf<NavKey>(BeanListKey)
    private val navigator = Navigator(backStack)
    private val bean = BeanDetailKey("bean")

    @Test
    fun `given the first screen when going back then it stays`() {
        navigator.goBack()

        assertEquals(listOf<NavKey>(BeanListKey), backStack)
    }

    @Test
    fun `given a screen that is no longer shown when it acts then nothing happens`() {
        navigator.open(BeanListKey, bean)

        navigator.open(BeanListKey, bean)
        navigator.close(AddBeanKey)
        navigator.replace(AddBeanKey, BagListKey)

        assertEquals(listOf(BeanListKey, bean), backStack)
    }

    @Test
    fun `given a form when it is replaced then going back skips it`() {
        navigator.open(BeanListKey, AddBeanKey)
        navigator.replace(AddBeanKey, bean)

        assertEquals(listOf(BeanListKey, bean), backStack)
        navigator.close(bean)
        assertEquals(listOf<NavKey>(BeanListKey), backStack)
    }

    @Test
    fun `given any screen when a main one is shown then only the first is below it`() {
        navigator.open(BeanListKey, bean)

        navigator.showMain(BagListKey)
        assertEquals(listOf(BeanListKey, BagListKey), backStack)

        navigator.open(BagListKey, BagFormKey("bean"))
        navigator.showMain(BagListKey)
        assertEquals(listOf(BeanListKey, BagListKey), backStack)

        navigator.showMain(BeanListKey)
        assertEquals(listOf<NavKey>(BeanListKey), backStack)
    }
}
