package com.spiderbiggen.tazza.presentation.gear

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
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
    /** The kinds of data that the models and the user's own gear are. */
    val modelPart: DataPart
    val ownPart: DataPart

    fun models(): Flow<Stored<List<GearModel>>>

    /** The user's own one with this [id], or null when it is not there. */
    fun own(id: String): Flow<Stored<OwnGear?>>

    suspend fun save(gear: OwnGear): Either<DomainError, Unit>

    suspend fun delete(id: String): Either<DomainError, Unit>
}

internal class GrinderStore(private val grinders: GrinderRepository) : GearStore {
    override val modelPart = DataPart.GrinderModels
    override val ownPart = DataPart.OwnGrinders

    override fun models() =
        grinders.models().map { stored ->
            stored.map { all -> all.map { GearModel(it.id.value, it.fullName, it.aliases) } }
        }

    override fun own(id: String) =
        grinders.ownGrinders().map { stored ->
            stored.map { all ->
                all.find { it.id.value == id }
                    ?.let { OwnGear(id, it.modelId.value, it.nickname, it.notes, it.calibratedAt) }
            }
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
    override val modelPart = DataPart.BrewerModels
    override val ownPart = DataPart.OwnBrewers

    override fun models() =
        brewers.models().map { stored ->
            stored.map { all -> all.map { GearModel(it.id.value, it.fullName, it.aliases) } }
        }

    override fun own(id: String) =
        brewers.ownBrewers().map { stored ->
            stored.map { all ->
                all.find { it.id.value == id }
                    ?.let { OwnGear(id, it.modelId.value, it.nickname, it.notes) }
            }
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
