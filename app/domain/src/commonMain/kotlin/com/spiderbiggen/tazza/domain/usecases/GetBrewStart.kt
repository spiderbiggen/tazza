package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensureNotNull
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrindNudge
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/**
 * What logging a brew starts from, for each of the [methods]. [selectedMethod] is the one of the
 * latest brew with the bean, or else one the user has a brewer for. [bags] are the open bags of the
 * bean, and [selectedBag] the one the coffee probably comes from. [brews] are those with the bean,
 * newest first, and [finishedBags] its other bags, for [toCorrect].
 */
data class BrewStart(
    val beanName: String,
    val methods: List<MethodStart>,
    val selectedMethod: MethodId,
    val bags: List<Bag> = emptyList(),
    val selectedBag: BagId? = null,
    val brews: List<Brew> = emptyList(),
    val finishedBags: List<Bag> = emptyList(),
) {
    /**
     * What correcting [brew] starts from. Its bag can be chosen even when it is finished, and there
     * is no suggestion, because that is for the next brew.
     */
    fun toCorrect(brew: Brew): BrewStart =
        copy(
            methods =
                methods.map { method ->
                    method.copy(grinders = method.grinders.map { it.copy(nudge = null) })
                },
            bags = bags + finishedBags.filter { it.id == brew.bagId },
        )
}

/**
 * What a brew with one [method] starts from. [selectedGrinder] is the grinder of the latest such
 * brew with the bean, or the user's only one; it is null when the user has to choose or has no
 * grinder. [brewers] are the user's own for this method, and [selectedBrewer] is the one of the
 * latest such brew, or the only one.
 */
data class MethodStart(
    val method: Method,
    val grinders: List<GrinderStart>,
    val selectedGrinder: UserGrinderId?,
    val brewers: List<OwnBrewer> = emptyList(),
    val selectedBrewer: UserBrewerId? = null,
)

/**
 * One of the user's grinders, with the [grind] and [doseG] of the latest brew with the bean, method
 * and this grinder, or with another bean when there is none. Brews from before the last calibration
 * do not count for [grind], because their number no longer means the same. [fine] is set when the
 * grinder has a fine dial. [nudge] is for this bean only and leaves [grind] as it is.
 */
data class GrinderStart(
    val id: UserGrinderId,
    val name: String,
    val main: DialRange,
    val fine: DialRange?,
    val grind: GrindSetting?,
    val doseG: Double?,
    val nudge: GrindNudge? = null,
)

/** Loads what is needed to log a brew with one bean, from the bag [bagId] when that is given. */
fun interface GetBrewStart {
    suspend operator fun invoke(beanId: BeanId, bagId: BagId?): Either<DomainError, BrewStart>
}

/** The [GetBrewStart] that reads from the repositories. */
class GetBrewStartFromRepositories(
    private val beans: BeanRepository,
    private val methods: MethodRepository,
    private val brews: BrewRepository,
    private val bags: BagRepository,
    private val getGear: GetGear,
) : GetBrewStart {
    override suspend fun invoke(
        beanId: BeanId,
        bagId: BagId?,
    ): Either<DomainError, BrewStart> = coroutineScope {
        val bean = async { beans.getBean(beanId) }
        val builtIn = async { methods.getMethods() }
        val own = async { methods.getOwnMethods() }
        val gear = async { getGear() }
        val history = async { brews.getBrews() }
        val bags = async { bags.getBags(beanId) }
        either {
            val beanName = bean.await().bind().name
            val allMethods = builtIn.await().bind() + own.await().bind()
            val ownGear = gear.await().bind()
            val brewed = history.await().bind()
            val (finishedBags, openBags) = bags.await().bind().partition { it.isFinished }
            val selected =
                ensureNotNull(probableMethod(allMethods, ownGear.brewers, brewed, beanId)) {
                    DomainError.Unexpected(IllegalStateException("No brew method"))
                }
            BrewStart(
                beanName = beanName,
                methods =
                    allMethods.map { method ->
                        val ofMethod = brewed.filter { it.methodId == method.id }
                        methodStart(method, ownGear, beanId, ofMethod)
                    },
                selectedMethod = selected.id,
                bags = openBags,
                selectedBag =
                    openBags.probable(bagId, brewed.firstOrNull { it.beanId == beanId }?.bagId),
                brews = brewed.filter { it.beanId == beanId },
                finishedBags = finishedBags,
            )
        }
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
private fun List<Bag>.probable(chosen: BagId?, last: BagId?): BagId? =
    (find { it.id == chosen } ?: find { it.id == last } ?: singleOrNull())?.id

private fun methodStart(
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
    val calibratedAt = grinder.calibratedAt
    val comparable = candidates.firstOrNull { calibratedAt == null || it.brewedAt >= calibratedAt }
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
