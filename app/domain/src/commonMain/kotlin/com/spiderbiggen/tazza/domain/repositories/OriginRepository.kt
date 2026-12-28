package com.spiderbiggen.tazza.domain.repositories

import com.spiderbiggen.tazza.domain.models.Origin
import com.spiderbiggen.tazza.domain.models.Stored
import kotlinx.coroutines.flow.Flow

/** Read access to the known origins of coffee. A bean may have another. */
interface OriginRepository {
    fun origins(): Flow<Stored<List<Origin>>>
}
