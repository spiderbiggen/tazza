package com.spiderbiggen.tazza.presentation.brews

import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.domain.usecases.BrewStart
import com.spiderbiggen.tazza.domain.usecases.MethodStart
import com.spiderbiggen.tazza.domain.usecases.OwnBrewer

/** Whether a yield is logged and not the water. */
internal val MethodStart.isEspresso: Boolean
    get() = method.category == MethodCategory.Espresso

/** The chosen method, or the probable one when it is no longer there. */
internal fun LogBrewForm.method(start: BrewStart): MethodStart =
    start.methods.find { it.method.id.value == methodId }
        ?: start.methods.first { it.method.id == start.selectedMethod }

/** The chosen brewer, or null when none is chosen or it does not go with the method. */
internal fun LogBrewForm.brewer(method: MethodStart): OwnBrewer? =
    method.brewers.find { it.brewer.id.value == brewerId }

/** Whether there is a temperature to log. */
internal fun LogBrewForm.hasTemperature(method: MethodStart): Boolean =
    when (brewer(method)?.model?.tempControl) {
        null -> !method.isEspresso
        TempControl.None -> false
        TempControl.Fixed,
        TempControl.Adjustable -> true
    }

/**
 * Chooses [method] with the values of its last brew. The grinder stays, but its setting is that for
 * the method. A dose the user typed is kept, and what belongs to the old method goes.
 */
internal fun LogBrewForm.withMethod(method: MethodStart, start: BrewStart): LogBrewForm {
    val previous = method(start)
    if (method.method.id == previous.method.id) return this
    val old = grinder(start)
    val new = method.grinders.find { it.id == (old?.id ?: method.selectedGrinder) }
    val isDoseUntouched = dose == old?.doseG.toText()
    return copy(
            methodId = method.method.id.value,
            brewerId = method.selectedBrewer?.value,
            grinderId = new?.id?.value,
            dose = if (isDoseUntouched) new?.doseG.toText() else dose,
            water = "",
            temperature = "",
            recipeId = null,
            recipeName = null,
        )
        .withGrind(new?.grind)
}

/** Fills in what the user was going to brew. The yield is a result, so it stays empty. */
internal fun LogBrewForm.withPlan(plan: BrewPlan, start: BrewStart): LogBrewForm {
    val planned = copy(methodId = plan.methodId)
    val method = planned.method(start)
    val grinder = method.grinders.find { it.id.value == plan.grinderId }
    val brewer = method.brewers.find { it.brewer.id.value == plan.brewerId }?.brewer?.id
    return planned.copy(
        brewerId = (brewer ?: method.selectedBrewer)?.value,
        grinderId = grinder?.id?.value,
        main = plan.main.takeIf { grinder != null }.toText(),
        fine = plan.fine.takeIf { grinder != null }.toText(),
        dose = (plan.doseG ?: grinder?.doseG).toText(),
        water = plan.targetG.takeUnless { method.isEspresso }.toText(),
        temperature = plan.waterTempC.toText(),
        time = plan.timeS.toText(),
        recipeId = plan.recipeId,
        recipeName = plan.recipeName,
    )
}

/** The number as it is typed, or nothing. */
internal fun Double?.toText(): String = this?.let(::formatNumber).orEmpty()
