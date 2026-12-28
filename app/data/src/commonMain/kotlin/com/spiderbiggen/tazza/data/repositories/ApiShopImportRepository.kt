package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.ImportsApi
import com.spiderbiggen.tazza.data.api.model.ImportCommit
import com.spiderbiggen.tazza.data.api.model.ShopifyImport
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.ShopImport
import com.spiderbiggen.tazza.domain.models.ShopImportId
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.repositories.ShopImportRepository

internal class ApiShopImportRepository(
    private val api: ImportsApi,
    private val refresher: Refresher,
) : ShopImportRepository {
    override suspend fun readShop(address: String): Either<DomainError, ShopImport> =
        apiCall({ api.previewImport(ShopifyImport(address)) }) { it.toDomain() }

    override suspend fun addBeans(
        id: ShopImportId,
        roasterName: String,
        beans: Set<BeanId>,
    ): Either<DomainError, Unit> {
        val commit = ImportCommit(beans.map { it.value }.toSet(), roasterName)
        return apiCall({ api.commitImport(id.value, commit) }) {}
            .onRight {
                // Only the server has the new rows.
                refresher.refresh(setOf(DataPart.Beans, DataPart.Roasters))
            }
    }
}
