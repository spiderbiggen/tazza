package com.spiderbiggen.tazza.presentation.gear

import arrow.core.Either
import arrow.core.flatMap
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import kotlin.time.Instant
import kotlinx.serialization.Serializable

/** What the gear form is about. */
@Serializable
internal enum class GearKind {
    Grinder,
    Brewer,
}

/** A shared model to choose from, with the other names it is sold under. */
internal data class GearModel(
    val id: String,
    val name: String,
    val aliases: List<String> = emptyList(),
)

/** A grinder or brewer the user owns. [calibratedAt] is only for a grinder. */
internal data class OwnGear(
    val id: String,
    val modelId: String,
    val nickname: String? = null,
    val notes: String? = null,
    val calibratedAt: Instant? = null,
)

/** Where the gear form reads and writes, so it is the same for grinders and brewers. */
internal interface GearStore {
    suspend fun getModels(): Either<DomainError, List<GearModel>>

    /** The user's own one with this [id], or [DomainError.NotFound]. */
    suspend fun getOwn(id: String): Either<DomainError, OwnGear>

    suspend fun save(gear: OwnGear): Either<DomainError, Unit>

    suspend fun delete(id: String): Either<DomainError, Unit>
}

internal class GrinderStore(private val grinders: GrinderRepository) : GearStore {
    override suspend fun getModels() =
        grinders.getModels().map { all ->
            all.map { GearModel(it.id.value, it.fullName, it.aliases) }
        }

    override suspend fun getOwn(id: String) =
        grinders.getOwnGrinders().flatMap { all ->
            all.find { it.id.value == id }
                ?.let { OwnGear(id, it.modelId.value, it.nickname, it.notes, it.calibratedAt) }
                .orNotFound()
        }

    override suspend fun save(gear: OwnGear) =
        grinders.saveGrinder(
            UserGrinder(
                id = UserGrinderId(gear.id),
                modelId = GrinderModelId(gear.modelId),
                nickname = gear.nickname,
                calibratedAt = gear.calibratedAt,
                notes = gear.notes,
            )
        )

    override suspend fun delete(id: String) = grinders.deleteGrinder(UserGrinderId(id))
}

internal class BrewerStore(private val brewers: BrewerRepository) : GearStore {
    override suspend fun getModels() =
        brewers.getModels().map { all ->
            all.map { GearModel(it.id.value, it.fullName, it.aliases) }
        }

    override suspend fun getOwn(id: String) =
        brewers.getOwnBrewers().flatMap { all ->
            all.find { it.id.value == id }
                ?.let { OwnGear(id, it.modelId.value, it.nickname, it.notes) }
                .orNotFound()
        }

    override suspend fun save(gear: OwnGear) =
        brewers.saveBrewer(
            UserBrewer(
                id = UserBrewerId(gear.id),
                modelId = BrewerModelId(gear.modelId),
                nickname = gear.nickname,
                notes = gear.notes,
            )
        )

    override suspend fun delete(id: String) = brewers.deleteBrewer(UserBrewerId(id))
}

private fun OwnGear?.orNotFound(): Either<DomainError, OwnGear> =
    this?.right() ?: DomainError.NotFound.left()
