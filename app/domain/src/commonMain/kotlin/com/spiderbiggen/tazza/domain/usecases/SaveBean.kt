package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.raise.either
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository

/**
 * Stores a bean, together with its roaster when that is new. After a failure the roaster may be
 * stored without the bean; trying again with the same ids stores neither twice.
 */
fun interface SaveBean {
    suspend operator fun invoke(bean: Bean, newRoaster: Roaster?): Either<DomainError, Unit>
}

/** The [SaveBean] that writes to the repositories. */
class SaveBeanToRepositories(
    private val beans: BeanRepository,
    private val roasters: RoasterRepository,
) : SaveBean {
    override suspend fun invoke(bean: Bean, newRoaster: Roaster?): Either<DomainError, Unit> =
        either {
            // The bean refers to its roaster, so that has to exist first.
            if (newRoaster != null) roasters.saveRoaster(newRoaster).bind()
            beans.saveBean(bean.copy(roasterId = newRoaster?.id ?: bean.roasterId)).bind()
        }
}
