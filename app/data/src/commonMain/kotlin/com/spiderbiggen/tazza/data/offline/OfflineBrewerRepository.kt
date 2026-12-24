package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.api.model.UserBrewerFields
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository

internal class OfflineBrewerRepository(
    private val rows: OfflineRows,
    private val catalog: CatalogApi,
) : BrewerRepository {
    override suspend fun getModels(): Either<DomainError, List<BrewerModel>> =
        rows
            .shared(RowKind.Brewers) { catalog.listBrewers() }
            .map { list -> list.sortedByName { "${it.brand} ${it.name}" }.map { it.toDomain() } }

    override suspend fun getOwnBrewers(): Either<DomainError, List<UserBrewer>> =
        rows.personal(RowKind.UserBrewers).map { list ->
            list.sortedWith(compareBy({ it.createdAt }, { it.id })).map { it.toDomain() }
        }

    override suspend fun saveBrewer(brewer: UserBrewer): Either<DomainError, Unit> =
        rows.put(
            RowKind.UserBrewers,
            brewer.id.value,
            UserBrewerFields.serializer(),
            brewer.toApiFields(),
        )

    override suspend fun deleteBrewer(id: UserBrewerId): Either<DomainError, Unit> =
        rows.deletePersonal(RowKind.UserBrewers, id.value)
}
