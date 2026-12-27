package com.spiderbiggen.tazza.domain.usecases

import arrow.core.right
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BeanWithRoaster
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.Gear
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.OwnBrewer
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate

internal object NoRecipes : RecipeRepository {
    override suspend fun getRecipes() = emptyList<Recipe>().right()

    override suspend fun saveRecipe(recipe: Recipe) = Unit.right()

    override suspend fun deleteRecipe(id: RecipeId) = Unit.right()
}

class GetRecipeBookTest {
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

    private val brewing =
        Brewing(
            FakeBags(
                listOf(
                        Bag(BagId("1"), BeanId("open"), weightG = 250.0),
                        Bag(BagId("2"), BeanId("done"), finishedOn = LocalDate(2026, 12, 1)),
                    )
                    .right()
            ),
            object : BrewRepository {
                override suspend fun getBrews(beanId: BeanId?) = emptyList<Brew>().right()

                override suspend fun saveBrew(brew: Brew) = Unit.right()

                override suspend fun deleteBrew(id: BrewId) = Unit.right()
            },
            object : MethodRepository {
                override suspend fun getMethods() = listOf(espresso).right()

                override suspend fun getOwnMethods() = listOf(moka).right()

                override suspend fun saveMethod(method: Method) = Unit.right()

                override suspend fun deleteMethod(id: MethodId) = Unit.right()
            },
            NoRecipes,
        )

    private val brewers =
        object : BrewerRepository {
            override suspend fun getModels() = models.right()

            override suspend fun getOwnBrewers() = listOf(own).right()

            override suspend fun saveBrewer(brewer: UserBrewer) = Unit.right()

            override suspend fun deleteBrewer(id: UserBrewerId) = Unit.right()
        }

    @Test
    fun `given gear and bags when loaded then the choices are those and the one before`() =
        runTest {
            val beans = listOf(bean("open"), bean("done"), bean("never"))
            val gear = Gear(emptyList(), listOf(OwnBrewer(own, models.first())))
            val book =
                assertNotNull(
                    GetRecipeBookFromRepositories(
                            brewing,
                            { beans.map { BeanWithRoaster(it, null) }.right() },
                            { gear.right() },
                            brewers,
                        )()
                        .getOrNull()
                )

            assertEquals(listOf(espresso, moka), book.methods)
            assertEquals(setOf(moka.id), book.ownMethods)
            assertEquals(beans.take(1), book.beanChoices(null))
            assertEquals(beans.take(2), book.beanChoices(BeanId("done")))
            assertEquals(models.take(1), book.brewerChoices(espresso, null))
            assertEquals(models.take(2), book.brewerChoices(espresso, BrewerModelId("other")))
            assertEquals(emptyList(), book.brewerChoices(moka, null))
        }
}
