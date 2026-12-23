package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.raise.either
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** One of the user's grinders with its [model]. */
data class OwnGrinder(val grinder: UserGrinder, val model: GrinderModel) {
    /** What the user calls it, or else its model. */
    val name: String
        get() = grinder.nickname ?: model.fullName
}

/** One of the user's brewers with its [model]. */
data class OwnBrewer(val brewer: UserBrewer, val model: BrewerModel) {
    /** What the user calls it, or else its model. */
    val name: String
        get() = brewer.nickname ?: model.fullName
}

/** Everything the user brews with. */
data class Gear(val grinders: List<OwnGrinder>, val brewers: List<OwnBrewer>)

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
