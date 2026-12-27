package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanWithRoaster
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.Catalog
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.FlavorTagId
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest

class GetCatalogTest {
    private val failure = DomainError.Unavailable().left()
    private val kiln = roaster("r1", "Kiln & Co")
    private val grinder =
        GrinderModel(
            GrinderModelId("smart"),
            "Sage",
            "Smart",
            FinerIs.Lower,
            DialRange(1.0, 60.0, 1.0),
            fine = null,
        )
    private val brewer =
        BrewerModel(
            BrewerModelId("v60"),
            "Hario",
            "V60",
            MethodCategory.Filter,
            TempControl.Adjustable,
        )
    private val fruity = FlavorTag(FlavorTagId("fruity"), "Fruity")
    private val bean = bean("1", "r1")
    private val complete =
        Catalog(
            listOf(BeanWithRoaster(bean, "Kiln & Co")),
            listOf(kiln),
            listOf(grinder),
            listOf(brewer),
            listOf(fruity),
        )

    private class Grinders(
        private val models: Either<DomainError, List<GrinderModel>>,
        unused: GrinderRepository = UnusedGrinders,
    ) : GrinderRepository by unused {
        override suspend fun getModels() = models
    }

    private class Brewers(
        private val models: Either<DomainError, List<BrewerModel>>,
        unused: BrewerRepository = UnusedBrewers,
    ) : BrewerRepository by unused {
        override suspend fun getModels() = models
    }

    private suspend fun load(
        beans: Either<DomainError, List<Bean>> = listOf(bean).right(),
        roasters: suspend () -> Either<DomainError, List<Roaster>> = { listOf(kiln).right() },
        grinders: Either<DomainError, List<GrinderModel>> = listOf(grinder).right(),
        brewers: Either<DomainError, List<BrewerModel>> = listOf(brewer).right(),
        tags: Either<DomainError, List<FlavorTag>> = listOf(fruity).right(),
    ) =
        GetCatalogFromRepositories(
            FakeBeans(beans),
            FakeRoasters(roasters),
            Grinders(grinders),
            Brewers(brewers),
            FakeFlavorTags(tags),
        )()

    @Test
    fun `given everything when loaded then the catalog is complete`() = runTest {
        assertEquals(complete.right(), load())
    }

    @Test
    fun `given one part that fails when loaded then the rest is there and it says so`() = runTest {
        val withoutRoasters =
            complete.copy(
                beans = listOf(BeanWithRoaster(bean, null)),
                roasters = emptyList(),
                isIncomplete = true,
            )
        assertEquals(withoutRoasters.right(), load(roasters = { failure }))
        assertEquals(
            complete.copy(grinders = emptyList(), isIncomplete = true).right(),
            load(grinders = failure),
        )
        assertEquals(
            complete.copy(brewers = emptyList(), isIncomplete = true).right(),
            load(brewers = failure),
        )
    }

    @Test
    fun `given no flavour tags when loaded then no row is missing`() = runTest {
        assertEquals(complete.copy(flavorTags = emptyList()).right(), load(tags = failure))
    }

    @Test
    fun `given beans that fail when loaded then the error does not wait for the rest`() = runTest {
        assertEquals(failure, load(beans = failure, roasters = { awaitCancellation() }))
    }
}
