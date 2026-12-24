package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.raise.nullable
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrindNudge
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/**
 * The user's [brews] of a bean, newest first, with the [nudge] for the next espresso on the grinder
 * of the latest one. It is null when there is nothing to base one on. [methodNames] are those that
 * could be loaded.
 */
data class BeanBrews(
    val brews: List<Brew>,
    val nudge: GrindNudge?,
    val methodNames: Map<MethodId, String> = emptyMap(),
)

/**
 * Loads the user's brews of one bean. Only a failure to load the brews themselves is returned; when
 * the rest cannot be loaded there is no nudge or name.
 */
fun interface GetBeanBrews {
    suspend operator fun invoke(beanId: BeanId): Either<DomainError, BeanBrews>
}

/** The [GetBeanBrews] that reads from the repositories. */
class GetBeanBrewsFromRepositories(
    private val brews: BrewRepository,
    private val methods: MethodRepository,
    private val grinders: GrinderRepository,
) : GetBeanBrews {
    override suspend fun invoke(beanId: BeanId): Either<DomainError, BeanBrews> = coroutineScope {
        val builtIn = async { methods.getMethods() }
        val ownMethods = async { methods.getOwnMethods() }
        val models = async { grinders.getModels() }
        val own = async { grinders.getOwnGrinders() }
        brews.getBrews(beanId).map { brews ->
            val all =
                builtIn.await().getOrNull().orEmpty() + ownMethods.await().getOrNull().orEmpty()
            val nudge = nullable {
                espressoNudge(
                    beanId,
                    brews,
                    all,
                    models.await().getOrNull().bind(),
                    own.await().getOrNull().bind(),
                )
            }
            BeanBrews(brews, nudge, all.associate { it.id to it.name })
        }
    }
}

private fun espressoNudge(
    beanId: BeanId,
    brews: List<Brew>,
    methods: List<Method>,
    models: List<GrinderModel>,
    grinders: List<UserGrinder>,
): GrindNudge? = nullable {
    val espressoIds = methods.filter { it.category == MethodCategory.Espresso }.map { it.id }
    val espressos = brews.filter { it.methodId in espressoIds }
    val latest = espressos.firstOrNull().bind()
    val grinder = grinders.find { it.id == latest.grinderId }.bind()
    val model = models.find { it.id == grinder.modelId }.bind()
    grindNudge(beanId, grinder, model, espressos).bind()
}
