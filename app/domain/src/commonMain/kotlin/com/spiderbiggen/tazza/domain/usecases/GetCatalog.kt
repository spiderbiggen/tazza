package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.getOrElse
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope

/**
 * Everything in the shared catalog, in the order the API returns it. [isIncomplete] is true when
 * the roasters, grinders or brewers could not be loaded, which are then empty.
 */
data class Catalog(
    val beans: List<BeanWithRoaster> = emptyList(),
    val roasters: List<Roaster> = emptyList(),
    val grinders: List<GrinderModel> = emptyList(),
    val brewers: List<BrewerModel> = emptyList(),
    val flavorTags: List<FlavorTag> = emptyList(),
    val isIncomplete: Boolean = false,
)

/** Loads the shared catalog. Only a failure to load the beans is returned. */
fun interface GetCatalog {
    suspend operator fun invoke(): Either<DomainError, Catalog>
}

/** The [GetCatalog] that reads from the repositories. */
class GetCatalogFromRepositories(
    private val beans: BeanRepository,
    private val roasters: RoasterRepository,
    private val grinders: GrinderRepository,
    private val brewers: BrewerRepository,
    private val flavorTags: FlavorTagRepository,
) : GetCatalog {
    override suspend fun invoke(): Either<DomainError, Catalog> = coroutineScope {
        val allRoasters = async { roasters.getRoasters() }
        val grinderModels = async { grinders.getModels() }
        val brewerModels = async { brewers.getModels() }
        val tags = async { flavorTags.getFlavorTags() }
        beans
            .getBeans()
            // The rest is of no use without beans, so do not wait for it.
            .onLeft { coroutineContext.cancelChildren() }
            .map { found ->
                val parts = listOf(allRoasters.await(), grinderModels.await(), brewerModels.await())
                val foundRoasters = allRoasters.await().getOrElse { emptyList() }
                val names = foundRoasters.associate { it.id to it.name }
                Catalog(
                    beans = found.map { BeanWithRoaster(it, names[it.roasterId]) },
                    roasters = foundRoasters,
                    grinders = grinderModels.await().getOrElse { emptyList() },
                    brewers = brewerModels.await().getOrElse { emptyList() },
                    flavorTags = tags.await().getOrElse { emptyList() },
                    isIncomplete = parts.any { it.isLeft() },
                )
            }
    }
}
