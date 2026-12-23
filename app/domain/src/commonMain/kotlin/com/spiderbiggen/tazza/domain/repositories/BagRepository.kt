package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError

/** The bags of the logged-in user. */
interface BagRepository {
    /**
     * The user's bags, the latest roast date first and those without one last. With a [beanId],
     * only those of that bean.
     */
    suspend fun getBags(beanId: BeanId? = null): Either<DomainError, List<Bag>>

    /**
     * Stores [bag], replacing every field of the one with the same id. The bean of a stored bag
     * cannot change.
     */
    suspend fun saveBag(bag: Bag): Either<DomainError, Unit>

    /** Deletes the bag. Its brews stay. */
    suspend fun deleteBag(id: BagId): Either<DomainError, Unit>
}
