package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BagOverview
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BeanWithRoaster
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewRating
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.Gear
import com.spiderbiggen.tazza.domain.models.GrindRange
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.GrindSource
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.Home
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.OwnBrewer
import com.spiderbiggen.tazza.domain.models.OwnGrinder
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.RestStatus
import com.spiderbiggen.tazza.domain.models.StartingGrind
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

class RecommendationsTest {
    private val start = Instant.parse("2026-12-01T08:00:00Z")
    private val espresso = Method(MethodId("espresso"), "Espresso", MethodCategory.Espresso)
    private val pour = Method(MethodId("pour"), "Pour-over", MethodCategory.Filter)

    private fun bag(id: String) =
        BagOverview(
            Bag(BagId(id), BeanId("bean-$id"), roastedOn = LocalDate(2026, 12, 1)),
            BeanWithRoaster(bean("bean-$id"), null),
            null,
            0,
            emptyList(),
        )

    private val oneDial =
        GrinderModel(
            GrinderModelId("one"),
            "One",
            "Dial",
            FinerIs.Lower,
            DialRange(1.0, 60.0, 1.0),
            fine = null,
        )
    private val twoDials = oneDial.copy(id = GrinderModelId("two"), fine = DialRange(0.0, 9.0, 0.5))
    private val first =
        OwnGrinder(UserGrinder(UserGrinderId("g1"), oneDial.id, null, null), oneDial)
    private val second =
        OwnGrinder(UserGrinder(UserGrinderId("g2"), twoDials.id, null, null), twoDials)

    private fun recipe(id: String, method: Method = espresso) =
        Recipe(RecipeId(id), id, method.id, 18.0, 36.0, start, waterTempC = 93.0)

    private fun brew(day: Int, bag: String = "a", method: Method = espresso) =
        Brew(
            BrewId("$day"),
            start + day.days,
            BeanId("bean-$bag"),
            first.grinder.id,
            method.id,
            GrindSetting(14.0),
            18.0,
            bagId = BagId(bag),
        )

    private fun brewer(id: String, control: TempControl) =
        OwnBrewer(
            UserBrewer(UserBrewerId(id), BrewerModelId(id)),
            BrewerModel(BrewerModelId(id), "Brand", id, MethodCategory.Espresso, control),
        )

    private val home =
        Home(
            bags = listOf(bag("a"), bag("b")),
            methods = listOf(espresso, pour),
            gear = Gear(listOf(first, second), emptyList()),
        )

    @Test
    fun `given no brews when recommended then the first of everything is chosen`() {
        val found = home.recommend()

        assertEquals("a", found?.bag?.bag?.id?.value)
        assertEquals(espresso, found?.method)
        assertEquals(first, found?.grinder)
        assertNull(found?.recipe)
        assertNull(found?.grind)
    }

    @Test
    fun `given no open bag or no grinder when recommended then that is missing`() {
        assertNull(home.copy(bags = emptyList()).recommend())
        val found = home.copy(gear = Gear(emptyList(), emptyList())).recommend()
        assertNull(found?.grinder)
        assertNull(found?.grind)
    }

    @Test
    fun `given brews when recommended then the latest decides unless the user chose`() {
        val brewed =
            home.copy(
                brews =
                    listOf(
                        brew(3, "b", pour).copy(grinderId = second.grinder.id),
                        brew(2, "a", espresso),
                    )
            )

        val latest = brewed.recommend()
        assertEquals("b", latest?.bag?.bag?.id?.value)
        assertEquals(pour, latest?.method)
        assertEquals(second, latest?.grinder)
        assertEquals(espresso, brewed.recommend(bagId = BagId("a"))?.method)

        val chosen = brewed.recommend(BagId("b"), espresso.id, second.grinder.id)
        assertEquals("b", chosen?.bag?.bag?.id?.value)
        assertEquals(espresso, chosen?.method)
        assertEquals(second, chosen?.grinder)

        val gone = brewed.recommend(BagId("gone"), MethodId("gone"), UserGrinderId("gone"))
        assertEquals(latest, gone)
    }

    @Test
    fun `given no brews but a brewer when recommended then its kind of method is chosen`() {
        val brewer = brewer("v60", TempControl.Adjustable)
        val filter = brewer.copy(model = brewer.model.copy(category = MethodCategory.Filter))

        val found = home.copy(gear = Gear(emptyList(), listOf(filter))).recommend()

        assertEquals(pour, found?.method)
    }

    @Test
    fun `given several recipes when recommended then the most specific one wins`() {
        val builtIn = recipe("built in").copy(isBuiltIn = true, updatedAt = start + 9.days)
        val old = recipe("old")
        val own = recipe("own").copy(updatedAt = start + 1.days)
        val forBrewer = builtIn.copy(id = RecipeId("brewer"), brewerId = BrewerModelId("bambino"))
        val forBean = builtIn.copy(id = RecipeId("bean"), beanId = BeanId("bean-a"))
        val unusable =
            listOf(
                recipe("other method", pour),
                recipe("other bean").copy(beanId = BeanId("bean-b")),
                recipe("other brewer").copy(brewerId = BrewerModelId("gaggia")),
            )
        val owner =
            home.copy(gear = Gear(emptyList(), listOf(brewer("bambino", TempControl.Adjustable))))
        fun best(vararg recipes: Recipe) =
            owner.copy(recipes = unusable + recipes).recommend(methodId = espresso.id)?.recipe

        assertNull(best())
        assertEquals(builtIn, best(builtIn))
        assertEquals(own, best(old, own, builtIn))
        assertEquals(forBrewer, best(old, own, builtIn, forBrewer))
        assertEquals(forBean, best(forBean, old, own, builtIn, forBrewer))
    }

    @Test
    fun `given a brewer when recommended then the temperature shows if it has one`() {
        val none = brewer("bambino", TempControl.None)
        val fixed = brewer("gaggia", TempControl.Fixed)
        for ((brewers, expected) in
            listOf(
                emptyList<OwnBrewer>() to 93.0,
                listOf(none) to null,
                listOf(fixed, none) to 93.0,
            )) {
            val found =
                home
                    .copy(gear = Gear(emptyList(), brewers), recipes = listOf(recipe("any")))
                    .recommend(methodId = espresso.id)
            assertEquals(expected, found?.waterTempC)
        }
    }

    @Test
    fun `given two brewers when recommended then the recipe is for the chosen or latest one`() {
        val bambino = brewer("bambino", TempControl.None)
        val gaggia = brewer("gaggia", TempControl.Fixed)
        val owner =
            home.copy(
                gear = Gear(emptyList(), listOf(bambino, gaggia)),
                recipes =
                    listOf(
                        recipe("any"),
                        recipe("for bambino").copy(brewerId = bambino.model.id),
                    ),
            )
        fun found(chosen: OwnBrewer? = null, vararg brews: Brew) =
            owner
                .copy(brews = brews.toList())
                .recommend(methodId = espresso.id, brewerId = chosen?.brewer?.id)
                .let { it?.brewer to it?.recipe?.name }

        assertEquals(bambino to "for bambino", found())
        assertEquals(gaggia to "any", found(gaggia))
        val latest = brew(2).copy(brewerId = gaggia.brewer.id)
        assertEquals(gaggia to "any", found(null, latest))
        assertEquals(bambino to "for bambino", found(bambino, latest))
        assertNull(owner.recommend(methodId = pour.id)?.brewer)
    }

    @Test
    fun `given recipes when asked for a bag then the methods the user can brew are there`() {
        val all =
            home.copy(recipes = listOf(recipe("shot"), recipe("cup", pour)), brews = emptyList())
        fun Home.names(id: String = "a") = recipesFor(BagId(id)).map { it.recipe?.name }

        assertEquals(listOf("shot", "cup"), all.names())
        val machine = Gear(emptyList(), listOf(brewer("bambino", TempControl.None)))
        assertEquals(listOf("shot"), all.copy(gear = machine).names())
        val brewed = all.copy(gear = machine, brews = listOf(brew(2, "b", pour)))
        assertEquals(listOf("shot", "cup"), brewed.names("b"))
        assertEquals(emptyList(), all.names("finished"))
        assertEquals(emptyList(), all.copy(recipes = emptyList()).names())
    }

    private val reference =
        GrindReference(
            espresso.id,
            GrindSetting(12.0),
            start,
            mapOf(BeanId("bean-a") to -2.0, BeanId("bean-b") to -20.0),
        )
    private val ranged =
        recipe("ranged")
            .copy(
                grindRanges =
                    listOf(GrindRange(oneDial.id, 1.0, 30.0), GrindRange(twoDials.id, 4.0, 6.0))
            )
    private val known =
        home.copy(
            brews = listOf(brew(2).copy(rating = BrewRating.Sour)),
            references = mapOf(first.grinder.id to listOf(reference)),
            recipes = listOf(ranged),
        )

    @Test
    fun `given every source when recommended then they are used in order`() {
        val nudged = known.recommend()?.grind
        assertEquals(GrindSetting(13.0) to GrindSource.LastBrew, nudged?.setting to nudged?.source)
        assertEquals(GrindSetting(14.0), nudged?.nudge?.last)

        val unrated = known.copy(brews = listOf(brew(2))).recommend()?.grind
        assertEquals(StartingGrind(GrindSetting(14.0), GrindSource.LastBrew), unrated)

        val unbrewed = known.copy(brews = emptyList())
        assertEquals(
            StartingGrind(GrindSetting(10.0), GrindSource.Reference),
            unbrewed.recommend()?.grind,
        )
        assertEquals(
            GrindSetting(1.0),
            unbrewed.recommend(bagId = BagId("b"))?.grind?.setting,
            "an offset stays inside the dial",
        )
        assertEquals(
            StartingGrind(GrindSetting(16.0), GrindSource.RecipeRange),
            unbrewed.copy(references = emptyMap()).recommend()?.grind,
        )
        assertNull(unbrewed.recommend(methodId = pour.id)?.grind)
    }

    @Test
    fun `given a later calibration when recommended then only the recipe counts`() {
        val calibrated = first.copy(grinder = first.grinder.copy(calibratedAt = start + 3.days))

        val found = known.copy(gear = Gear(listOf(calibrated), emptyList())).recommend()

        assertEquals(GrindSource.RecipeRange, found?.grind?.source)
    }

    @Test
    fun `given two dials when recommended then offsets move the fine one`() {
        val onBoth = reference.copy(grind = GrindSetting(5.0, 6.0))
        val two =
            known.copy(
                brews = emptyList(),
                references = mapOf(second.grinder.id to listOf(onBoth)),
            )

        val referenced = two.recommend(grinderId = second.grinder.id)?.grind
        assertEquals(GrindSetting(5.0, 4.0), referenced?.setting)
        val middle =
            two.copy(references = emptyMap()).recommend(grinderId = second.grinder.id)?.grind
        assertEquals(GrindSetting(5.0, 4.5), middle?.setting)
    }

    @Test
    fun `given a rest window when the bag is judged then the recipe's days count`() {
        val slow = home.copy(recipes = listOf(ranged.copy(restDays = 14..40)))
        val today = LocalDate(2026, 12, 11)

        assertEquals(RestStatus.Peak, home.recommend()?.freshness(today))
        assertEquals(RestStatus.Resting(4), slow.recommend()?.freshness(today))
        val undated = home.bags.first().let { it.copy(bag = it.bag.copy(roastedOn = null)) }
        assertNull(home.copy(bags = listOf(undated)).recommend()?.freshness(today))
    }
}
