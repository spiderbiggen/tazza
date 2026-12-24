package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.Recipe
import kotlin.math.round

/** This recipe for [doseG] of coffee. Its weights change along, and its times do not. */
fun Recipe.scaledTo(doseG: Double): Recipe {
    val factor = doseG / this.doseG
    return copy(
        doseG = doseG,
        targetG = (targetG * factor).toTenths(),
        steps = steps.map { step -> step.copy(toG = step.toG?.let { (it * factor).toTenths() }) },
    )
}

private fun Double.toTenths(): Double = round(this * TENTHS) / TENTHS

private const val TENTHS = 10
