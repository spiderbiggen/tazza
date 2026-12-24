package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.GrindNudge
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.UserGrinder
import kotlin.time.Instant

/** Where a [StartingGrind] comes from, the best first. */
enum class GrindSource {
    LastBrew,
    Reference,
    RecipeRange,
}

/**
 * The [setting] to start with and its [source]. [nudge] tells how it was changed from the last
 * brew, when that was rated.
 */
data class StartingGrind(
    val setting: GrindSetting,
    val source: GrindSource,
    val nudge: GrindNudge? = null,
)

/** The setting to start with on [own], from the best source there is. */
internal fun Home.startingGrind(
    own: OwnGrinder,
    beanId: BeanId,
    methodId: MethodId,
    recipe: Recipe?,
): StartingGrind? =
    fromLastBrew(own, beanId, methodId)
        ?: fromReference(own, beanId, methodId)
        ?: recipe?.middleFor(own)

private fun Home.fromLastBrew(
    own: OwnGrinder,
    beanId: BeanId,
    methodId: MethodId,
): StartingGrind? {
    val (grinder, model) = own
    val ofMethod = brews.filter { it.methodId == methodId }
    return ofMethod
        .firstOrNull { it.beanId == beanId && it.grinderId == grinder.id }
        ?.takeIf { grinder.countsSince(it.brewedAt) }
        ?.let { latest ->
            val nudge = grindNudge(beanId, grinder, model, ofMethod)
            StartingGrind(nudge?.suggested ?: latest.grind, GrindSource.LastBrew, nudge)
        }
}

private fun Home.fromReference(
    own: OwnGrinder,
    beanId: BeanId,
    methodId: MethodId,
): StartingGrind? =
    references[own.grinder.id]
        .orEmpty()
        .find { it.methodId == methodId && own.grinder.countsSince(it.setAt) }
        ?.let {
            val offset = it.beanOffsets[beanId] ?: 0.0
            val setting = it.grind.movedBy(offset, own.model.main, own.model.fine)
            StartingGrind(setting, GrindSource.Reference)
        }

private fun Recipe.middleFor(own: OwnGrinder): StartingGrind? {
    val (main, fine) = own.model.main to own.model.fine
    return grindRanges
        .find { it.grinderId == own.model.id }
        ?.let {
            val setting = GrindSetting(main.middle(it.min, it.max), fine?.middle())
            StartingGrind(setting, GrindSource.RecipeRange)
        }
}

/** Whether a setting from [time] still means the same on this grinder. */
internal fun UserGrinder.countsSince(time: Instant): Boolean = calibratedAt.let {
    it == null || time >= it
}

/** Moves the dial that a nudge would move, inside its range. */
private fun GrindSetting.movedBy(offset: Double, main: DialRange, fine: DialRange?): GrindSetting =
    if (fine == null) copy(main = (this.main + offset).coerceIn(main.min, main.max))
    else copy(fine = this.fine?.let { (it + offset).coerceIn(fine.min, fine.max) })
