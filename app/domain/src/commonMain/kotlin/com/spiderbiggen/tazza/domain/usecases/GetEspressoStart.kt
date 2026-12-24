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
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/**
 * What logging an espresso starts from. [selectedGrinder] is the grinder of the latest espresso
 * with the bean, or the user's only one; it is null when the user has to choose or has no grinder.
 * [bags] are the open bags of the bean, and [selectedBag] the one the coffee probably comes from.
 */
data class EspressoStart(
    val beanName: String,
    val methodId: MethodId,
    val grinders: List<GrinderStart>,
    val selectedGrinder: UserGrinderId?,
    val bags: List<Bag> = emptyList(),
    val selectedBag: BagId? = null,
)

/**
 * One of the user's grinders, with the [grind] and [doseG] of the latest espresso with the bean and
 * this grinder, or with another bean when there is none. Brews from before the last calibration do
 * not count for [grind], because their number no longer means the same. [fine] is set when the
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

/**
 * Loads what is needed to log an espresso with one bean, from the bag [bagId] when that is given.
 */
fun interface GetEspressoStart {
    suspend operator fun invoke(beanId: BeanId, bagId: BagId?): Either<DomainError, EspressoStart>
}

/** The [GetEspressoStart] that reads from the repositories. */
class GetEspressoStartFromRepositories(
    private val beans: BeanRepository,
    private val methods: MethodRepository,
    private val grinders: GrinderRepository,
    private val brews: BrewRepository,
    private val bags: BagRepository,
) : GetEspressoStart {
    override suspend fun invoke(
        beanId: BeanId,
        bagId: BagId?,
    ): Either<DomainError, EspressoStart> = coroutineScope {
        val bean = async { beans.getBean(beanId) }
        val methods = async { methods.getMethods() }
        val models = async { grinders.getModels() }
        val own = async { grinders.getOwnGrinders() }
        val history = async { brews.getBrews() }
        val bags = async { bags.getBags(beanId) }
        either {
            val beanName = bean.await().bind().name
            val espressoIds =
                methods
                    .await()
                    .bind()
                    .filter { it.category == MethodCategory.Espresso }
                    .map { it.id }
            val methodId =
                ensureNotNull(espressoIds.firstOrNull()) {
                    DomainError.Unexpected(IllegalStateException("No espresso method"))
                }
            val modelsById = models.await().bind().associateBy { it.id }
            val ownGrinders = own.await().bind()
            val espressos = history.await().bind().filter { it.methodId in espressoIds }
            val starts = ownGrinders.mapNotNull { grinder ->
                modelsById[grinder.modelId]?.let { model ->
                    grinderStart(
                        grinder,
                        model,
                        beanId,
                        espressos.filter { it.grinderId == grinder.id },
                    )
                }
            }
            val latestBrew = espressos.firstOrNull { it.beanId == beanId }
            val openBags = bags.await().bind().filterNot { it.isFinished }
            val latest = starts.find { it.id == latestBrew?.grinderId }
            EspressoStart(
                beanName = beanName,
                methodId = methodId,
                grinders = starts,
                selectedGrinder = (latest ?: starts.singleOrNull())?.id,
                bags = openBags,
                selectedBag = openBags.probable(bagId, latestBrew?.bagId),
            )
        }
    }
}

/** The [chosen] bag, or else the [last] one, or else the only one, as far as they are open. */
private fun List<Bag>.probable(chosen: BagId?, last: BagId?): BagId? =
    (find { it.id == chosen } ?: find { it.id == last } ?: singleOrNull())?.id

private fun grinderStart(
    grinder: UserGrinder,
    model: GrinderModel,
    beanId: BeanId,
    espressos: List<Brew>,
): GrinderStart {
    // The sort is stable, so both the bean's own brews and the others stay newest first.
    val candidates = espressos.sortedByDescending { it.beanId == beanId }
    val calibratedAt = grinder.calibratedAt
    val comparable = candidates.firstOrNull { calibratedAt == null || it.brewedAt >= calibratedAt }
    return GrinderStart(
        id = grinder.id,
        name = grinder.nickname ?: "${model.brand} ${model.name}",
        main = model.main,
        fine = model.fine,
        grind = comparable?.grind,
        doseG = candidates.firstOrNull()?.doseG,
        nudge = grindNudge(beanId, grinder, model, espressos),
    )
}
