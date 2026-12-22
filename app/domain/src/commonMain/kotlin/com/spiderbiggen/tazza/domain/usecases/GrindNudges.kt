package com.spiderbiggen.tazza.domain.usecases

import arrow.core.raise.nullable
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewRating
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.GrindNudge
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.UserGrinder

/**
 * The nudge from the latest of the [brews] with this bean and [grinder]. The brews are of one
 * method, newest first. An older rating is never used instead, because it may belong to another
 * setting. There is no nudge when the latest brew is not rated or is from before the last
 * calibration.
 */
internal fun grindNudge(
    beanId: BeanId,
    grinder: UserGrinder,
    model: GrinderModel,
    brews: List<Brew>,
): GrindNudge? = nullable {
    val latest = brews.firstOrNull { it.beanId == beanId && it.grinderId == grinder.id }.bind()
    val rating = latest.rating.bind()
    ensure(grinder.calibratedAt == null || latest.brewedAt >= grinder.calibratedAt)
    GrindNudge(latest.grind, rating, latest.grind.nudged(rating, model))
}

/** Moves the fine dial when the grinder has one, and the main dial otherwise. */
private fun GrindSetting.nudged(rating: BrewRating, model: GrinderModel): GrindSetting {
    val fineRange = model.fine
    return if (fineRange == null) {
        copy(main = nudged(main, model.main, rating, model.finerIs))
    } else {
        copy(fine = fine?.let { nudged(it, fineRange, rating, model.finerIs) })
    }
}

/** Sour means that too little was extracted, which a finer grind makes up for. */
private fun nudged(
    value: Double,
    range: DialRange,
    rating: BrewRating,
    finerIs: FinerIs,
): Double =
    when (rating) {
        BrewRating.Balanced -> value
        BrewRating.Sour ->
            if (finerIs == FinerIs.Lower) range.stepDown(value) else range.stepUp(value)
        BrewRating.Bitter ->
            if (finerIs == FinerIs.Lower) range.stepUp(value) else range.stepDown(value)
    }
