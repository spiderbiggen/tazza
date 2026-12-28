package com.spiderbiggen.tazza.data.repositories

import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import kotlinx.coroutines.flow.Flow

internal class ApiFlavorTagRepository(private val data: RememberedData) : FlavorTagRepository {
    override fun flavorTags(): Flow<Stored<List<FlavorTag>>> = data.flavorTags.stored
}
