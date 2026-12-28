package com.spiderbiggen.tazza.domain.repositories

import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.Stored
import kotlinx.coroutines.flow.Flow

/** Read access to flavour tags. */
interface FlavorTagRepository {
    fun flavorTags(): Flow<Stored<List<FlavorTag>>>
}
