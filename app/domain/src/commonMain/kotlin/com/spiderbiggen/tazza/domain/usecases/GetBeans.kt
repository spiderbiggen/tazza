package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.getOrElse
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** A [bean] with the name of its roaster, or null when it has none or the name is not known. */
data class BeanWithRoaster(val bean: Bean, val roasterName: String?)

/**
 * Loads all beans with their roaster names, in the order the API returns them. Only a failure to
 * load the beans is returned; when the roasters cannot be loaded the names are null.
 */
fun interface GetBeans {
    suspend operator fun invoke(): Either<DomainError, List<BeanWithRoaster>>
}

/** The [GetBeans] that reads from the repositories. */
class GetBeansFromRepositories(
    private val beans: BeanRepository,
    private val roasters: RoasterRepository,
) : GetBeans {
    override suspend fun invoke(): Either<DomainError, List<BeanWithRoaster>> = coroutineScope {
        val roasterNames = async {
            roasters.getRoasters().getOrElse { emptyList() }.associate { it.id to it.name }
        }
        beans
            .getBeans()
            // The names are of no use without beans, so do not wait for them.
            .onLeft { roasterNames.cancel() }
            .map { found ->
                val names = roasterNames.await()
                found.map { BeanWithRoaster(it, roasterName = names[it.roasterId]) }
            }
    }
}
