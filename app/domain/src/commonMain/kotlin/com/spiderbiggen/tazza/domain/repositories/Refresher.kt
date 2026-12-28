package com.spiderbiggen.tazza.domain.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.RoasterId

/** What can be asked from the server. One that [isPersonal] needs a login. */
enum class DataPart(val isPersonal: Boolean = false) {
    Bags(isPersonal = true),
    Brews(isPersonal = true),

    /** The user's grinders, with the settings they normally use. */
    OwnGrinders(isPersonal = true),
    OwnBrewers(isPersonal = true),

    /** The built-in ones and those of the user. */
    Methods(isPersonal = true),

    /** The built-in ones and those of the user. */
    Recipes(isPersonal = true),
    Beans,
    Roasters,
    GrinderModels,
    BrewerModels,
    FlavorTags,
    Origins,
}

/** Asks the server for newer data. What it gives arrives in the flows of the repositories. */
interface Refresher {
    /** Refreshes these [parts], and gives why some could not be. Those stay as they were. */
    suspend fun refresh(parts: Set<DataPart>): Map<DataPart, DomainError>

    /** Refreshes one bean. With [DomainError.NotFound] it is gone from the device as well. */
    suspend fun refreshBean(id: BeanId): Either<DomainError, Unit>

    /** Refreshes one roaster, like [refreshBean]. */
    suspend fun refreshRoaster(id: RoasterId): Either<DomainError, Unit>
}
