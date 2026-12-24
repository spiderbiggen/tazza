package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.repositories.CatalogChanges
import com.spiderbiggen.tazza.domain.repositories.ModelRepository

internal class ApiModelRepository(
    private val api: CatalogApi,
    private val changes: CatalogChanges,
) : ModelRepository {
    override suspend fun saveGrinder(model: GrinderModel): Either<DomainError, Unit> =
        apiCall({ api.putGrinder(model.id.value, model.toApiFields()) }) {}
            .onRight { changes.announce() }

    override suspend fun deleteGrinder(id: GrinderModelId): Either<DomainError, Unit> =
        apiCall({ api.deleteGrinder(id.value) }) {}.onRight { changes.announce() }

    override suspend fun saveBrewer(model: BrewerModel): Either<DomainError, Unit> =
        apiCall({ api.putBrewer(model.id.value, model.toApiFields()) }) {}
            .onRight { changes.announce() }

    override suspend fun deleteBrewer(id: BrewerModelId): Either<DomainError, Unit> =
        apiCall({ api.deleteBrewer(id.value) }) {}.onRight { changes.announce() }
}
