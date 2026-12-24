package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository

/** For tests that use only a part of the repository, to delegate the rest to. */
internal object UnusedGrinders : GrinderRepository {
    override suspend fun getModels() = error("Not used")

    override suspend fun getOwnGrinders() = error("Not used")

    override suspend fun saveGrinder(grinder: UserGrinder) = error("Not used")

    override suspend fun deleteGrinder(id: UserGrinderId) = error("Not used")

    override suspend fun getReferences(id: UserGrinderId) = error("Not used")

    override suspend fun saveReferences(id: UserGrinderId, references: List<GrindReference>) =
        error("Not used")
}

/** For tests that use only a part of the repository, to delegate the rest to. */
internal object UnusedBrewers : BrewerRepository {
    override suspend fun getModels() = error("Not used")

    override suspend fun getOwnBrewers() = error("Not used")

    override suspend fun saveBrewer(brewer: UserBrewer) = error("Not used")

    override suspend fun deleteBrewer(id: UserBrewerId) = error("Not used")
}
