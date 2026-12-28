package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

class ObserveRecipeBookTest {
    private val espresso = Method(MethodId("espresso"), "Espresso", MethodCategory.Espresso)
    private val moka = Method(MethodId("moka"), "Moka pot", MethodCategory.Other)
    private val models =
        listOf("mine", "other", "third").map {
            BrewerModel(
                BrewerModelId(it),
                "Sage",
                it,
                MethodCategory.Espresso,
                TempControl.None,
            )
        }
    private val own = UserBrewer(UserBrewerId("u"), models.first().id)
    private val beans = listOf(bean("open"), bean("done"), bean("never"))
    private val data = FakeData()

    init {
        val open = Bag(BagId("1"), BeanId("open"), weightG = 250.0)
        val done = Bag(BagId("2"), BeanId("done"), finishedOn = LocalDate(2026, 12, 1))
        data.bags.rows.value = Stored(listOf(open, done), isComplete = true)
        data.methods.builtIn.value = Stored(listOf(espresso), isComplete = true)
        data.methods.own.value = Stored(listOf(moka), isComplete = true)
        data.brewers.models.value = Stored(models, isComplete = true)
        data.brewers.own.value = Stored(listOf(own), isComplete = true)
        data.beans.rows.value = Stored(beans, isComplete = true)
    }

    @Test
    fun `given gear and bags when observed then the choices are those and the one before`() =
        runTest {
            val book = data.observeBook().first().value

            assertEquals(listOf(espresso, moka), book.methods)
            assertEquals(setOf(moka.id), book.ownMethods)
            assertEquals(beans.take(1), book.beanChoices(null))
            assertEquals(beans.take(2), book.beanChoices(BeanId("done")))
            assertEquals(models.take(1), book.brewerChoices(espresso, null))
            assertEquals(models.take(2), book.brewerChoices(espresso, BrewerModelId("other")))
            assertEquals(emptyList(), book.brewerChoices(moka, null))
        }

    @Test
    fun `given only the user's own rows when observed then it is complete`() = runTest {
        data.beans.rows.forget()
        data.brewers.models.forget()
        assertEquals(true, data.observeBook().first().isComplete)

        data.recipes.rows.forget()
        assertEquals(false, data.observeBook().first().isComplete)
    }
}
