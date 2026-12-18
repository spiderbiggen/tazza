package com.spiderbiggen.tazza.data.catalog

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.domain.DomainError
import com.spiderbiggen.tazza.domain.catalog.Bean
import com.spiderbiggen.tazza.domain.catalog.BeanFilter
import com.spiderbiggen.tazza.domain.catalog.BeanId
import com.spiderbiggen.tazza.domain.catalog.BeanRepository
import com.spiderbiggen.tazza.domain.catalog.FlavorTag
import com.spiderbiggen.tazza.domain.catalog.FlavorTagRepository
import com.spiderbiggen.tazza.domain.catalog.Roaster
import com.spiderbiggen.tazza.domain.catalog.RoasterId
import com.spiderbiggen.tazza.domain.catalog.RoasterRepository

/** The catalog repositories backed by one API client. */
class CatalogRepositories internal constructor(api: CatalogApi) {
    val roasters: RoasterRepository = ApiRoasterRepository(api)
    val beans: BeanRepository = ApiBeanRepository(api)
    val flavorTags: FlavorTagRepository = ApiFlavorTagRepository(api)

    companion object {
        /** Creates repositories that talk to the API at [baseUrl]. */
        fun create(baseUrl: String): CatalogRepositories = CatalogRepositories(CatalogApi(baseUrl))
    }
}

internal class ApiRoasterRepository(private val api: CatalogApi) : RoasterRepository {
    override suspend fun getRoasters(): Either<DomainError, List<Roaster>> =
        apiCall(api::listRoasters) { list -> list.map { it.toDomain() } }

    override suspend fun getRoaster(id: RoasterId): Either<DomainError, Roaster> =
        apiCall({ api.getRoaster(id.value) }) { it.toDomain() }
}

internal class ApiBeanRepository(private val api: CatalogApi) : BeanRepository {
    override suspend fun getBeans(filter: BeanFilter): Either<DomainError, List<Bean>> =
        apiCall({
            api.listBeans(
                barcode = filter.barcode,
                roastLevel = filter.roastLevel?.toApiValue(),
                originCountry = filter.originCountry,
                process = filter.process,
                flavorTags =
                    filter.flavorTags.takeIf { it.isNotEmpty() }?.joinToString(",") { it.value },
            )
        }) { list ->
            list.map { it.toDomain() }
        }

    override suspend fun getBean(id: BeanId): Either<DomainError, Bean> =
        apiCall({ api.getBean(id.value) }) { it.toDomain() }
}

internal class ApiFlavorTagRepository(private val api: CatalogApi) : FlavorTagRepository {
    override suspend fun getFlavorTags(): Either<DomainError, List<FlavorTag>> =
        apiCall(api::listFlavorTags) { list -> list.map { it.toDomain() } }
}
