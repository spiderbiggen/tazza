package com.spiderbiggen.tazza.data.repositories

import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.data.rows.RowKind
import com.spiderbiggen.tazza.data.rows.RowSource
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.Origin
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.OriginRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class StoredFlavorTagRepository(private val rows: RowSource) : FlavorTagRepository {
    override fun flavorTags(): Flow<Stored<List<FlavorTag>>> =
        rows.rows(RowKind.FlavorTags).map { stored ->
            stored.map { list -> list.map { it.toDomain() } }
        }
}

internal class StoredOriginRepository(private val rows: RowSource) : OriginRepository {
    override fun origins(): Flow<Stored<List<Origin>>> =
        rows.rows(RowKind.Origins).map { stored ->
            stored.map { list -> list.map { Origin(it.country, it.region) } }
        }
}
