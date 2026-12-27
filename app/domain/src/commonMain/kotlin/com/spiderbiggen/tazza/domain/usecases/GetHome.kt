package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.raise.either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Home
import com.spiderbiggen.tazza.domain.models.RecentBrew
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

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
