package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.Gear
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.OwnBrewer
import com.spiderbiggen.tazza.domain.models.OwnGrinder
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest

class GetGearTest {
    private val grinderModel =
        GrinderModel(
            GrinderModelId("smart"),
            "Sage",
            "Smart",
            FinerIs.Lower,
            DialRange(1.0, 60.0, 1.0),
            fine = null,
        )
    private val brewerModel =
        BrewerModel(
            BrewerModelId("v60"),
            "Hario",
            "V60",
            MethodCategory.Filter,
            TempControl.Adjustable,
        )
    private val grinder = UserGrinder(UserGrinderId("g"), grinderModel.id, "Kitchen", null)
    private val brewer = UserBrewer(UserBrewerId("b"), brewerModel.id)

    private class Grinders(
        private val models: List<GrinderModel>,
        private val own: Either<DomainError, List<UserGrinder>>,
    ) : GrinderRepository {
        override suspend fun getModels() = models.right()

        override suspend fun getOwnGrinders() = own

        override suspend fun saveGrinder(grinder: UserGrinder) = Unit.right()

        override suspend fun deleteGrinder(id: UserGrinderId) = Unit.right()

        override suspend fun getReferences(id: UserGrinderId) = emptyList<GrindReference>().right()

        override suspend fun saveReferences(id: UserGrinderId, references: List<GrindReference>) =
            Unit.right()
    }

    private inner class Brewers(private val own: List<UserBrewer>) : BrewerRepository {
        override suspend fun getModels() = listOf(brewerModel).right()

        override suspend fun getOwnBrewers() = own.right()

        override suspend fun saveBrewer(brewer: UserBrewer) = Unit.right()

        override suspend fun deleteBrewer(id: UserBrewerId) = Unit.right()
    }

    @Test
    fun `given own gear when loaded then each has its model and a name`() = runTest {
        val grinders = Grinders(listOf(grinderModel), listOf(grinder).right())

        val gear = GetGearFromRepositories(grinders, Brewers(listOf(brewer)))().getOrNull()

        assertEquals(
            Gear(
                listOf(OwnGrinder(grinder, grinderModel)),
                listOf(OwnBrewer(brewer, brewerModel)),
            ),
            gear,
        )
        assertEquals("Kitchen", gear?.grinders?.single()?.name)
        assertEquals("Hario V60", gear?.brewers?.single()?.name)
    }

    @Test
    fun `given grinders that fail when loaded then that is returned`() = runTest {
        val grinders = Grinders(listOf(grinderModel), DomainError.Unauthorized.left())

        val gear = GetGearFromRepositories(grinders, Brewers(emptyList()))()

        assertEquals(DomainError.Unauthorized.left(), gear)
    }
}
