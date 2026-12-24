package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.ShopImport
import com.spiderbiggen.tazza.domain.models.ShopImportId

/** Adds the beans of a roaster's shop to the catalog. Both steps need a login. */
interface ShopImportRepository {
    /**
     * Reads the shop at this [address] and saves nothing. An address without a shop is
     * [DomainError.Invalid], and a shop that refuses or does not answer is
     * [DomainError.Unavailable] without a cause.
     */
    suspend fun readShop(address: String): Either<DomainError, ShopImport>

    /**
     * Adds these [beans] of the shop, with a roaster of this [roasterName]. Beans that were added
     * before are not added again. [DomainError.NotFound] when the shop has to be read again.
     */
    suspend fun addBeans(
        id: ShopImportId,
        roasterName: String,
        beans: Set<BeanId>,
    ): Either<DomainError, Unit>
}
