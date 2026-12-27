package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.raise.either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.RecipeBook
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** Loads the [RecipeBook] of the logged-in user. */
fun interface GetRecipeBook {
    suspend operator fun invoke(): Either<DomainError, RecipeBook>
}

/** The [GetRecipeBook] that reads from the repositories. */
class GetRecipeBookFromRepositories(
    private val brewing: Brewing,
    private val getBeans: GetBeans,
    private val getGear: GetGear,
    private val brewers: BrewerRepository,
) : GetRecipeBook {
    override suspend fun invoke(): Either<DomainError, RecipeBook> = coroutineScope {
        val recipes = async { brewing.recipes.getRecipes() }
        val builtIn = async { brewing.methods.getMethods() }
        val own = async { brewing.methods.getOwnMethods() }
        val bags = async { brewing.bags.getBags() }
        val beans = async { getBeans() }
        val gear = async { getGear() }
        val models = async { brewers.getModels() }
        either {
            val ownMethods = own.await().bind()
            RecipeBook(
                recipes = recipes.await().bind(),
                methods = builtIn.await().bind() + ownMethods,
                ownMethods = ownMethods.map { it.id }.toSet(),
                beans = beans.await().bind().map { it.bean },
                openBeans =
                    bags.await().bind().filterNot { it.isFinished }.map { it.beanId }.toSet(),
                gear = gear.await().bind(),
                brewers = models.await().bind(),
            )
        }
    }
}
