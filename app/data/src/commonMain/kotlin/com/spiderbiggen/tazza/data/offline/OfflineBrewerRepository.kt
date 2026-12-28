package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.model.UserBrewerFields
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class OfflineBrewerRepository(private val rows: OfflineRows) : BrewerRepository {
    override fun models(): Flow<Stored<List<BrewerModel>>> =
        rows.stored.shared(RowKind.Brewers).map { stored ->
            stored.map { list ->
                list.sortedByName { "${it.brand} ${it.name}" }.map { it.toDomain() }
            }
        }

    override fun ownBrewers(): Flow<Stored<List<UserBrewer>>> =
        rows.stored.personal(RowKind.UserBrewers).map { stored ->
            stored.map { list ->
                list.sortedWith(compareBy({ it.createdAt }, { it.id })).map { it.toDomain() }
            }
        }

    override suspend fun saveBrewer(brewer: UserBrewer): Either<DomainError, Unit> =
        rows.put(
            RowKind.UserBrewers,
            brewer.id.value,
            UserBrewerFields.serializer(),
            brewer.toApiFields(),
        )

    override suspend fun deleteBrewer(id: UserBrewerId): Either<DomainError, Unit> =
        rows.delete(RowKind.UserBrewers, id.value)
}
