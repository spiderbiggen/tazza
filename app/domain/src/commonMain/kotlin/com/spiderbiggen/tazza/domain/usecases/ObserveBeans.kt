package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanWithRoaster
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * The beans with their roaster names, in the order the API returns them. The names are null while
 * the roasters are not there.
 */
fun interface ObserveBeans {
    operator fun invoke(): Flow<Stored<List<BeanWithRoaster>>>

    companion object {
        /** What to refresh for it. */
        val parts = setOf(DataPart.Beans, DataPart.Roasters)
    }
}

/** The [ObserveBeans] that reads from the repositories. */
class ObserveBeansInRepositories(
    private val beans: BeanRepository,
    private val roasters: RoasterRepository,
) : ObserveBeans {
    override fun invoke(): Flow<Stored<List<BeanWithRoaster>>> =
        combine(beans.beans(), roasters.roasters()) { found, roasters ->
            found.map { withRoasters(it, roasters.value) }
        }
}

internal fun withRoasters(beans: List<Bean>, roasters: List<Roaster>): List<BeanWithRoaster> {
    val names = roasters.associate { it.id to it.name }
    return beans.map { BeanWithRoaster(it, roasterName = names[it.roasterId]) }
}
