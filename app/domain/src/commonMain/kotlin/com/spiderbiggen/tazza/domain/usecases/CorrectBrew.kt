package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinderId

/**
 * What a brew refers to that the user no longer has. Only its id is known, so the [BrewStart] has a
 * nameless one in its place, which the brew can keep.
 */
data class DeletedReferences(
    val grinder: UserGrinderId? = null,
    val bag: BagId? = null,
    val brewer: UserBrewerId? = null,
    val method: MethodId? = null,
)

/**
 * What correcting [brew] starts from. All that it refers to can be chosen, even a bag that is
 * finished or something that was deleted. There is no suggestion, because that is for the next
 * brew.
 */
fun BrewStart.toCorrect(brew: Brew): BrewStart {
    val finishedBag = finishedBags.find { it.id == brew.bagId }
    val deleted =
        DeletedReferences(
            grinder =
                brew.grinderId.takeIf { id ->
                    methods.none { method -> method.grinders.any { it.id == id } }
                },
            bag = brew.bagId.takeIf { id -> finishedBag == null && bags.none { it.id == id } },
            brewer = brew.brewerId.takeIf { id -> brewers.none { it.brewer.id == id } },
            method = brew.methodId.takeIf { id -> methods.none { it.method.id == id } },
        )
    val brewer =
        deleted.brewer?.let { deletedBrewer(it, brew) }
            ?: brewers.find { it.brewer.id == brew.brewerId }
    val deletedMethod = deleted.method?.let { deletedMethod(it, brew, brewer) }
    return copy(
        methods =
            (methods + listOfNotNull(deletedMethod)).map { method ->
                method.copy(
                    grinders =
                        method.grinders.map { it.copy(nudge = null) } +
                            listOfNotNull(deleted.grinder?.let { deletedGrinder(it, brew) }),
                    brewers =
                        if (method.method.id != brew.methodId) method.brewers
                        else (method.brewers + listOfNotNull(brewer)).distinct(),
                )
            },
        bags = bags + listOfNotNull(finishedBag, deleted.bag?.let { Bag(it, brew.beanId) }),
        deleted = deleted,
    )
}

/** A grinder of which only the setting of the [brew] is known, so it has no other. */
private fun deletedGrinder(id: UserGrinderId, brew: Brew) =
    GrinderStart(
        id = id,
        name = "",
        main = DialRange(brew.grind.main, brew.grind.main, step = 1.0),
        fine = brew.grind.fine?.let { DialRange(it, it, step = 1.0) },
        grind = brew.grind,
        doseG = null,
    )

/** A brewer that has a temperature when the [brew] has one, so that it is not lost. */
private fun deletedBrewer(id: UserBrewerId, brew: Brew) =
    OwnBrewer(
        UserBrewer(id, BrewerModelId("")),
        BrewerModel(
            id = BrewerModelId(""),
            brand = "",
            name = "",
            category = categoryOf(brew, brewer = null),
            tempControl = if (brew.waterTempC == null) TempControl.None else TempControl.Adjustable,
        ),
    )

private fun BrewStart.deletedMethod(id: MethodId, brew: Brew, brewer: OwnBrewer?) =
    MethodStart(
        method = Method(id, name = "", category = categoryOf(brew, brewer)),
        grinders = methods.first().grinders.map { it.copy(grind = null, doseG = null) },
        selectedGrinder = null,
    )

/** Only an espresso has a yield, and only the others have water. */
private fun categoryOf(brew: Brew, brewer: OwnBrewer?): MethodCategory =
    when {
        brew.yieldG != null -> MethodCategory.Espresso
        brew.waterG != null -> MethodCategory.Filter
        else -> brewer?.model?.category ?: MethodCategory.Filter
    }
