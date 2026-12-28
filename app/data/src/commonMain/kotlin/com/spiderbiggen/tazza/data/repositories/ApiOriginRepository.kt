package com.spiderbiggen.tazza.data.repositories

import com.spiderbiggen.tazza.domain.models.Origin
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.OriginRepository
import kotlinx.coroutines.flow.Flow

internal class ApiOriginRepository(private val data: RememberedData) : OriginRepository {
    override fun origins(): Flow<Stored<List<Origin>>> = data.origins.stored
}
