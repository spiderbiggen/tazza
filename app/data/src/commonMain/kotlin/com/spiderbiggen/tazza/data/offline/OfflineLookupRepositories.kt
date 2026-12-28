package com.spiderbiggen.tazza.data.offline

import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.Origin
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.OriginRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class OfflineFlavorTagRepository(private val rows: OfflineRows) : FlavorTagRepository {
    override fun flavorTags(): Flow<Stored<List<FlavorTag>>> =
        rows.stored.shared(RowKind.FlavorTags).map { stored ->
            stored.map { list -> list.map { it.toDomain() } }
        }
}

internal class OfflineOriginRepository(private val rows: OfflineRows) : OriginRepository {
    override fun origins(): Flow<Stored<List<Origin>>> =
        rows.stored.shared(RowKind.Origins).map { stored ->
            stored.map { list -> list.map { Origin(it.country, it.region) } }
        }
}
