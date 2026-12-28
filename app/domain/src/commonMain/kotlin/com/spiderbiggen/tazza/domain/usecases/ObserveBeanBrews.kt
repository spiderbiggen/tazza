package com.spiderbiggen.tazza.domain.usecases

import arrow.core.raise.nullable
import com.spiderbiggen.tazza.domain.models.BeanBrews
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.GrindNudge
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * The user's brews of one bean, which are complete without what the rest needs: while that is not
 * there, there is no nudge or name.
 */
fun interface ObserveBeanBrews {
    operator fun invoke(beanId: BeanId): Flow<Stored<BeanBrews>>

    companion object {
        /** What to refresh for it. */
        val parts =
            setOf(
                DataPart.Brews,
                DataPart.Methods,
                DataPart.OwnGrinders,
                DataPart.GrinderModels,
            )
    }
}

/** The [ObserveBeanBrews] that reads from the repositories. */
class ObserveBeanBrewsInRepositories(
    private val brews: BrewRepository,
    private val methods: MethodRepository,
    private val grinders: GrinderRepository,
) : ObserveBeanBrews {
    override fun invoke(beanId: BeanId): Flow<Stored<BeanBrews>> =
        combine(
            brews.brews(beanId),
            methods.methods(),
            grinders.models(),
            grinders.ownGrinders(),
        ) { stored, methods, models, own ->
            stored.map { brews ->
                BeanBrews(
                    brews,
                    espressoNudge(beanId, brews, methods.value, models.value, own.value),
                    methods.value.associate { it.id to it.name },
                )
            }
        }
}

internal fun espressoNudge(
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
