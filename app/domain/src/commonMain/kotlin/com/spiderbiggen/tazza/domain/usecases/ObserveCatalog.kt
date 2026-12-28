package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.Catalog
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * The shared catalog. It is null when there are no beans and it is not known whether that is right.
 * Before it is complete, it has the rows that the user's own rows refer to.
 */
fun interface ObserveCatalog {
    operator fun invoke(): Flow<Stored<Catalog?>>

    companion object {
        /** What to refresh for it. */
        val parts =
            setOf(
                DataPart.Beans,
                DataPart.Roasters,
                DataPart.GrinderModels,
                DataPart.BrewerModels,
                DataPart.FlavorTags,
            )
    }
}

/** The [ObserveCatalog] that reads from the repositories. */
class ObserveCatalogInRepositories(
    private val beans: BeanRepository,
    private val roasters: RoasterRepository,
    private val grinders: GrinderRepository,
    private val brewers: BrewerRepository,
    private val flavorTags: FlavorTagRepository,
) : ObserveCatalog {
    override fun invoke(): Flow<Stored<Catalog?>> =
        combine(
            beans.beans(),
            roasters.roasters(),
            grinders.models(),
            brewers.models(),
            flavorTags.flavorTags(),
        ) { beans, roasters, grinders, brewers, tags ->
            // Without the tags no row is missing.
            val isComplete = listOf(beans, roasters, grinders, brewers).all { it.isComplete }
            val catalog =
                Catalog(
                    beans = withRoasters(beans.value, roasters.value),
                    roasters = roasters.value,
                    grinders = grinders.value,
                    brewers = brewers.value,
                    flavorTags = tags.value,
                    isIncomplete = !isComplete,
                )
            Stored(catalog.takeIf { beans.isComplete || beans.value.isNotEmpty() }, isComplete)
        }
}
