package com.spiderbiggen.tazza.data.catalog

import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.domain.catalog.BeanRepository
import com.spiderbiggen.tazza.domain.catalog.FlavorTagRepository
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
