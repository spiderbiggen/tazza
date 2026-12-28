package com.spiderbiggen.tazza.domain.usecases

import arrow.core.raise.nullable
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.Bags
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewStart
import com.spiderbiggen.tazza.domain.models.Gear
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderStart
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodStart
import com.spiderbiggen.tazza.domain.models.OwnBrewer
import com.spiderbiggen.tazza.domain.models.OwnGrinder
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * What is needed to log a brew with one bean, from the bag [bagId] when that is given. It is null
 * while the bean or every method is not there, and complete once all that is the user's is.
 */
fun interface ObserveBrewStart {
    operator fun invoke(beanId: BeanId, bagId: BagId?): Flow<Stored<BrewStart?>>

    companion object {
        /** What to refresh for it. */
        val parts =
            ObserveGear.parts +
                setOf(DataPart.Beans, DataPart.Methods, DataPart.Brews, DataPart.Bags)
    }
}

/** The [ObserveBrewStart] that reads from the repositories. */
class ObserveBrewStartInRepositories(
    private val brewing: Brewing,
    private val beans: BeanRepository,
    private val observeGear: ObserveGear,
) : ObserveBrewStart {
    override fun invoke(beanId: BeanId, bagId: BagId?): Flow<Stored<BrewStart?>> =
        combine(
            beans.beans(),
            brewing.methods.methods(),
            brewing.brews.brews(),
            brewing.bags.bags(beanId),
            observeGear(),
        ) { beans, methods, brews, bags, gear ->
            val start = nullable {
                val bean = beans.value.find { it.id == beanId }.bind()
                brewStart(bean, bagId, methods.value, brews.value, bags.value, gear.value).bind()
            }
            Stored(start, listOf(methods, brews, bags, gear).all { it.isComplete })
        }
}

private fun brewStart(
    bean: Bean,
    bagId: BagId?,
    methods: List<Method>,
    brews: List<Brew>,
    bags: List<Bag>,
    gear: Gear,
): BrewStart? {
    val ofBean = brews.filter { it.beanId == bean.id }
    val (finishedBags, openBags) = bags.partition { it.isFinished }
    return probableMethod(methods, gear.brewers, brews, bean.id)?.let { selected ->
        BrewStart(
            beanName = bean.name,
            methods =
                methods.map { method ->
                    methodStart(method, gear, bean.id, brews.filter { it.methodId == method.id })
                },
            selectedMethod = selected.id,
            bags = openBags,
            selectedBag = openBags.probable(bagId, ofBean.firstOrNull()?.bagId),
            brews = ofBean,
            finishedBags = finishedBags,
            brewers = gear.brewers,
        )
    }
}

/**
 * The method of the latest brew with the bean or else another, or one there is a brewer for, or the
 * first.
 */
internal fun probableMethod(
    methods: List<Method>,
    brewers: List<OwnBrewer>,
    brews: List<Brew>,
    beanId: BeanId,
): Method? =
    brews.newestFor(beanId).firstNotNullOfOrNull { brew -> methods.find { it.id == brew.methodId } }
        ?: methods.find { method -> brewers.any { it.model.category == method.category } }
        ?: methods.firstOrNull()

/** The brews with the bean and then the others, both newest first. */
internal fun List<Brew>.newestFor(beanId: BeanId): List<Brew> = sortedByDescending {
    // The sort is stable.
    it.beanId == beanId
}

/** The [chosen] bag, or else the [last] one, or else the only one, as far as they are open. */
internal fun List<Bag>.probable(chosen: BagId?, last: BagId?): BagId? =
    (find { it.id == chosen } ?: find { it.id == last } ?: singleOrNull())?.id

internal fun methodStart(
    method: Method,
    gear: Gear,
    beanId: BeanId,
    ofMethod: List<Brew>,
): MethodStart {
    val starts =
        gear.grinders.map { (grinder, model) ->
            grinderStart(grinder, model, beanId, ofMethod.filter { it.grinderId == grinder.id })
        }
    val latest = ofMethod.firstOrNull { it.beanId == beanId }
    val brewers = gear.brewers.filter { it.model.category == method.category }
    val latestBrewer =
        ofMethod.newestFor(beanId).firstNotNullOfOrNull { brew ->
            brewers.find { it.brewer.id == brew.brewerId }
        }
    return MethodStart(
        method = method,
        grinders = starts,
        selectedGrinder = (starts.find { it.id == latest?.grinderId } ?: starts.singleOrNull())?.id,
        brewers = brewers,
        selectedBrewer = (latestBrewer ?: brewers.singleOrNull())?.brewer?.id,
    )
}

private fun grinderStart(
    grinder: UserGrinder,
    model: GrinderModel,
    beanId: BeanId,
    ofMethod: List<Brew>,
): GrinderStart {
    val candidates = ofMethod.newestFor(beanId)
    val comparable = candidates.firstOrNull { grinder.countsSince(it.brewedAt) }
    return GrinderStart(
        id = grinder.id,
        name = OwnGrinder(grinder, model).name,
        main = model.main,
        fine = model.fine,
        grind = comparable?.grind,
        doseG = candidates.firstOrNull()?.doseG,
        nudge = grindNudge(beanId, grinder, model, ofMethod),
    )
}
