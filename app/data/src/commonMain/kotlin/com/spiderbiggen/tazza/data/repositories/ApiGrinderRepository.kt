package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.api.client.GearApi
import com.spiderbiggen.tazza.data.mapping.toApi
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository

internal class ApiGrinderRepository(private val catalog: CatalogApi, private val gear: GearApi) :
    GrinderRepository {
    override suspend fun getModels(): Either<DomainError, List<GrinderModel>> =
        apiCall(catalog::listGrinders) { list -> list.map { it.toDomain() } }

    override suspend fun getOwnGrinders(): Either<DomainError, List<UserGrinder>> =
        apiCall(gear::listUserGrinders) { list -> list.map { it.toDomain() } }

    override suspend fun saveGrinder(grinder: UserGrinder): Either<DomainError, Unit> =
        apiCall({ gear.putUserGrinder(grinder.id.value, grinder.toApiFields()) }) {}

    override suspend fun deleteGrinder(id: UserGrinderId): Either<DomainError, Unit> =
        apiCall({ gear.deleteUserGrinder(id.value) }) {}

    override suspend fun getReferences(
        id: UserGrinderId
    ): Either<DomainError, List<GrindReference>> =
        apiCall({ gear.listGrindReferences(id.value) }) { list -> list.map { it.toDomain() } }

    override suspend fun saveReferences(
        id: UserGrinderId,
        references: List<GrindReference>,
    ): Either<DomainError, Unit> =
        apiCall({ gear.putGrindReferences(id.value, references.map { it.toApi() }) }) {}
}
