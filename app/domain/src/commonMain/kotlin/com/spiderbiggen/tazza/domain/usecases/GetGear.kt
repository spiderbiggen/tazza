package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.raise.either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Gear
import com.spiderbiggen.tazza.domain.models.OwnBrewer
import com.spiderbiggen.tazza.domain.models.OwnGrinder
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** Loads the user's gear with the models from the catalog. */
fun interface GetGear {
    suspend operator fun invoke(): Either<DomainError, Gear>
}

/** The [GetGear] that reads from the repositories. */
class GetGearFromRepositories(
    private val grinders: GrinderRepository,
    private val brewers: BrewerRepository,
) : GetGear {
    override suspend fun invoke(): Either<DomainError, Gear> = coroutineScope {
        val grinderModels = async { grinders.getModels() }
        val ownGrinders = async { grinders.getOwnGrinders() }
        val brewerModels = async { brewers.getModels() }
        val ownBrewers = async { brewers.getOwnBrewers() }
        either {
            val grindersById = grinderModels.await().bind().associateBy { it.id }
            val brewersById = brewerModels.await().bind().associateBy { it.id }
            Gear(
                ownGrinders.await().bind().mapNotNull { own ->
                    grindersById[own.modelId]?.let { OwnGrinder(own, it) }
                },
                ownBrewers.await().bind().mapNotNull { own ->
                    brewersById[own.modelId]?.let { OwnBrewer(own, it) }
                },
            )
        }
    }
}
