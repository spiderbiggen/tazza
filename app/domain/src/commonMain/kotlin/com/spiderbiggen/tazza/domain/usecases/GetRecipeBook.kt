package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.raise.either
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/**
 * The recipes with all that they can be for. [ownMethods] are those of [methods] that the user
 * added, and [openBeans] those of [beans] that they have an open bag of. [brewers] are all models.
 */
data class RecipeBook(
    val recipes: List<Recipe>,
    val methods: List<Method>,
    val ownMethods: Set<MethodId>,
    val beans: List<Bean>,
    val openBeans: Set<BeanId>,
    val gear: Gear,
    val brewers: List<BrewerModel>,
) {
    /** The grinder models that the user has. */
    val grinders: List<GrinderModel>
        get() = gear.grinders.map { it.model }.distinctBy { it.id }

    /** The beans to choose from for a recipe, with the one that was [chosen] before. */
    fun beanChoices(chosen: BeanId?): List<Bean> = beans.filter {
        it.id in openBeans || it.id == chosen
    }

    /** The brewers to choose from for a recipe with [method], with the one [chosen] before. */
    fun brewerChoices(method: Method, chosen: BrewerModelId?): List<BrewerModel> {
        val own = gear.brewers.map { it.model.id }.toSet()
        return brewers
            .filter { it.category == method.category }
            .filter { it.id in own || it.id == chosen }
    }
}

/** Loads the [RecipeBook] of the logged-in user. */
fun interface GetRecipeBook {
    suspend operator fun invoke(): Either<DomainError, RecipeBook>
}

/** The [GetRecipeBook] that reads from the repositories. */
class GetRecipeBookFromRepositories(
    private val brewing: GetHomeFromRepositories.Brewing,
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
