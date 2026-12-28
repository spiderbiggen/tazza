package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.model.RoasterFields
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.data.rows.RowKind
import com.spiderbiggen.tazza.data.rows.RowSource
import com.spiderbiggen.tazza.data.rows.put
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class StoredRoasterRepository(private val rows: RowSource) : RoasterRepository {
    override fun roasters(): Flow<Stored<List<Roaster>>> =
        rows.rows(RowKind.Roasters).map { stored ->
            stored.map { list -> list.sortedByName { it.name }.map { it.toDomain() } }
        }

    override suspend fun saveRoaster(roaster: Roaster): Either<DomainError, Unit> =
        rows.put(
            RowKind.Roasters,
            roaster.id.value,
            RoasterFields.serializer(),
            roaster.toApiFields(),
        )

    override suspend fun deleteRoaster(id: RoasterId): Either<DomainError, Unit> =
        rows.delete(RowKind.Roasters, id.value)
}
