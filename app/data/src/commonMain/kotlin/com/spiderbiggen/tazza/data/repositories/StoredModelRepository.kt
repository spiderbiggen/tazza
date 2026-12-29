package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.model.BrewerFields
import com.spiderbiggen.tazza.data.api.model.GrinderFields
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.rows.RowKind
import com.spiderbiggen.tazza.data.rows.RowSource
import com.spiderbiggen.tazza.data.rows.put
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.repositories.ModelRepository

internal class StoredModelRepository(private val rows: RowSource) : ModelRepository {
    override suspend fun saveGrinder(model: GrinderModel): Either<DomainError, Unit> =
        rows.put(
            RowKind.Grinders,
            model.id.value,
            GrinderFields.serializer(),
            model.toApiFields(),
        )

    override suspend fun deleteGrinder(id: GrinderModelId): Either<DomainError, Unit> =
        rows.delete(RowKind.Grinders, id.value)

    override suspend fun saveBrewer(model: BrewerModel): Either<DomainError, Unit> =
        rows.put(RowKind.Brewers, model.id.value, BrewerFields.serializer(), model.toApiFields())

    override suspend fun deleteBrewer(id: BrewerModelId): Either<DomainError, Unit> =
        rows.delete(RowKind.Brewers, id.value)
}
