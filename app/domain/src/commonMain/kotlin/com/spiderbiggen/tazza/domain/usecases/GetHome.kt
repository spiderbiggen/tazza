package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.raise.either
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** A [brew] with the names to show for it. The method's is null when it was deleted. */
data class RecentBrew(val brew: Brew, val beanName: String, val methodName: String?)

/**
 * All that is needed to say what to brew and how, see [recommend]. [bags] are the open ones,
 * [methods] the built-in ones and then the user's own, and [brews] all of the user's, newest first.
 */
data class Home(
    val bags: List<BagOverview>,
    val methods: List<Method>,
    val gear: Gear,
    val recent: List<RecentBrew> = emptyList(),
    val brews: List<Brew> = emptyList(),
    val recipes: List<Recipe> = emptyList(),
    val references: Map<UserGrinderId, List<GrindReference>> = emptyMap(),
)

/** Loads the [Home] of the logged-in user. */
fun interface GetHome {
    suspend operator fun invoke(): Either<DomainError, Home>
}

/** The [GetHome] that reads from the repositories. */
class GetHomeFromRepositories(
    private val brewing: Brewing,
    private val grinders: GrinderRepository,
    private val getBeans: GetBeans,
    private val getGear: GetGear,
) : GetHome {
    /** The repositories with what the user brews. */
    class Brewing(
        val bags: BagRepository,
        val brews: BrewRepository,
        val methods: MethodRepository,
        val recipes: RecipeRepository,
    )

    override suspend fun invoke(): Either<DomainError, Home> = coroutineScope {
        val bags = async { brewing.bags.getBags() }
        val brews = async { brewing.brews.getBrews() }
        val builtIn = async { brewing.methods.getMethods() }
        val own = async { brewing.methods.getOwnMethods() }
        val recipes = async { brewing.recipes.getRecipes() }
        val beans = async { getBeans() }
        val gear = async { getGear() }
        either {
            val allBrews = brews.await().bind()
            val beansById = beans.await().bind().associateBy { it.bean.id }
            val methods = builtIn.await().bind() + own.await().bind()
            val methodNames = methods.associate { it.id to it.name }
            val ownGear = gear.await().bind()
            val references =
                ownGear.grinders
                    .map { it.grinder.id }
                    .map { async { it to grinders.getReferences(it) } }
                    .awaitAll()
            Home(
                bags =
                    overviews(bags.await().bind(), allBrews, beansById).filterNot {
                        it.bag.isFinished
                    },
                methods = methods,
                gear = ownGear,
                recent =
                    allBrews.take(RECENT).mapNotNull { brew ->
                        beansById[brew.beanId]?.let {
                            RecentBrew(brew, it.bean.name, methodNames[brew.methodId])
                        }
                    },
                brews = allBrews,
                recipes = recipes.await().bind(),
                references = references.associate { (id, loaded) -> id to loaded.bind() },
            )
        }
    }

    private companion object {
        const val RECENT = 3
    }
}
