package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.Gear
import com.spiderbiggen.tazza.domain.models.OwnBrewer
import com.spiderbiggen.tazza.domain.models.OwnGrinder
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * The user's gear with the models from the catalog. It is complete once their own gear is there; a
 * grinder or brewer is left out while its model is not.
 */
fun interface ObserveGear {
    operator fun invoke(): Flow<Stored<Gear>>

    companion object {
        /** What to refresh for it. */
        val parts =
            setOf(
                DataPart.OwnGrinders,
                DataPart.OwnBrewers,
                DataPart.GrinderModels,
                DataPart.BrewerModels,
            )
    }
}

/** The [ObserveGear] that reads from the repositories. */
class ObserveGearInRepositories(
    private val grinders: GrinderRepository,
    private val brewers: BrewerRepository,
) : ObserveGear {
    override fun invoke(): Flow<Stored<Gear>> =
        combine(
            grinders.models(),
            grinders.ownGrinders(),
            brewers.models(),
            brewers.ownBrewers(),
        ) { grinderModels, ownGrinders, brewerModels, ownBrewers ->
            val grindersById = grinderModels.value.associateBy { it.id }
            val brewersById = brewerModels.value.associateBy { it.id }
            val gear =
                Gear(
                    ownGrinders.value.mapNotNull { own ->
                        grindersById[own.modelId]?.let { OwnGrinder(own, it) }
                    },
                    ownBrewers.value.mapNotNull { own ->
                        brewersById[own.modelId]?.let { OwnBrewer(own, it) }
                    },
                )
            Stored(gear, isComplete = ownGrinders.isComplete && ownBrewers.isComplete)
        }
}
