package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.GearApi
import com.spiderbiggen.tazza.data.mapping.toApi
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class ApiGrinderRepository(
    private val gear: GearApi,
    private val data: RememberedData,
) : GrinderRepository {
    override fun models(): Flow<Stored<List<GrinderModel>>> = data.grinderModels.stored

    override fun ownGrinders(): Flow<Stored<List<UserGrinder>>> =
        data.ownGrinders.stored.map { stored -> stored.map { it.grinders } }

    override fun references(): Flow<Stored<Map<UserGrinderId, List<GrindReference>>>> =
        data.ownGrinders.stored.map { stored -> stored.map { it.references } }

    override suspend fun saveGrinder(grinder: UserGrinder): Either<DomainError, Unit> =
        apiCall({ gear.putUserGrinder(grinder.id.value, grinder.toApiFields()) }) {}
            .onRight { data.ownGrinders.refresh() }

    override suspend fun deleteGrinder(id: UserGrinderId): Either<DomainError, Unit> =
        apiCall({ gear.deleteUserGrinder(id.value) }) {}.onRight { data.ownGrinders.refresh() }

    override suspend fun saveReferences(
        id: UserGrinderId,
        references: List<GrindReference>,
    ): Either<DomainError, Unit> =
        apiCall({ gear.putGrindReferences(id.value, references.map { it.toApi() }) }) {}
            .onRight { data.ownGrinders.refresh() }
}
