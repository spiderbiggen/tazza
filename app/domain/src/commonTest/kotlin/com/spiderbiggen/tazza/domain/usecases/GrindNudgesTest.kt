package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewRating
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.GrindNudge
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class GrindNudgesTest {
    private val beanId = BeanId("bean")
    private val lowerIsFiner =
        GrinderModel(
            GrinderModelId("model"),
            "Sage",
            "Pro",
            FinerIs.Lower,
            DialRange(1.0, 60.0, 1.0),
            fine = null,
        )
    private val higherIsFiner = lowerIsFiner.copy(finerIs = FinerIs.Higher)
    private val twoDials = lowerIsFiner.copy(fine = DialRange(0.0, 9.0, 0.5))
    private val grinder = UserGrinder(UserGrinderId("own"), lowerIsFiner.id, null, null)

    private fun brew(rating: BrewRating?, grind: GrindSetting = GrindSetting(14.0), at: Long = 1) =
        Brew(
            id = BrewId("$at"),
            brewedAt = Instant.fromEpochSeconds(at),
            beanId = beanId,
            grinderId = grinder.id,
            methodId = MethodId("espresso"),
            grind = grind,
            doseG = 18.0,
            rating = rating,
        )

    private fun nudge(
        rating: BrewRating?,
        grind: GrindSetting = GrindSetting(14.0),
        model: GrinderModel = lowerIsFiner,
    ) = grindNudge(beanId, grinder, model, listOf(brew(rating, grind)))

    @Test
    fun `given each rating and finer direction when nudged then the setting moves one step`() {
        val expected =
            listOf(
                Triple(lowerIsFiner, BrewRating.Sour, 13.0),
                Triple(lowerIsFiner, BrewRating.Balanced, 14.0),
                Triple(lowerIsFiner, BrewRating.Bitter, 15.0),
                Triple(higherIsFiner, BrewRating.Sour, 15.0),
                Triple(higherIsFiner, BrewRating.Balanced, 14.0),
                Triple(higherIsFiner, BrewRating.Bitter, 13.0),
            )
        expected.forEach { (model, rating, main) ->
            val nudge = nudge(rating, model = model)
            assertEquals(GrindNudge(GrindSetting(14.0), rating, GrindSetting(main)), nudge)
            assertEquals(false, nudge?.isAtEnd)
        }
    }

    @Test
    fun `given two dials when nudged then only the fine one moves`() {
        val last = GrindSetting(4.0, 7.0)

        assertEquals(GrindSetting(4.0, 7.5), nudge(BrewRating.Bitter, last, twoDials)?.suggested)
        assertEquals(GrindSetting(4.0, 6.5), nudge(BrewRating.Sour, last, twoDials)?.suggested)
    }

    @Test
    fun `given the end of the dial when nudged past it then the setting stays and says so`() {
        val ends =
            listOf(
                nudge(BrewRating.Sour, GrindSetting(1.0)),
                nudge(BrewRating.Bitter, GrindSetting(60.0)),
                nudge(BrewRating.Sour, GrindSetting(4.0, 0.0), twoDials),
            )
        ends.forEach {
            assertEquals(it?.last, it?.suggested)
            assertEquals(true, it?.isAtEnd)
        }
    }

    @Test
    fun `given a balanced brew at the end of the dial when nudged then the end does not matter`() {
        assertEquals(false, nudge(BrewRating.Balanced, GrindSetting(1.0))?.isAtEnd)
    }

    @Test
    fun `given less than a step left when nudged then the setting goes to the end`() {
        val nudge = nudge(BrewRating.Bitter, GrindSetting(59.5))

        assertEquals(GrindSetting(60.0), nudge?.suggested)
        assertEquals(false, nudge?.isAtEnd)
    }

    @Test
    fun `given a setting between two steps when nudged then it moves a whole step`() {
        assertEquals(GrindSetting(13.5), nudge(BrewRating.Sour, GrindSetting(14.5))?.suggested)
    }

    @Test
    fun `given several brews when nudged then only the latest one counts`() {
        val sour = brew(BrewRating.Sour, GrindSetting(20.0), at = 1)

        val rated = listOf(brew(BrewRating.Bitter, at = 2), sour)
        assertEquals(
            GrindSetting(15.0),
            grindNudge(beanId, grinder, lowerIsFiner, rated)?.suggested,
        )
        val unrated = listOf(brew(rating = null, at = 2), sour)
        assertNull(grindNudge(beanId, grinder, lowerIsFiner, unrated))
    }

    @Test
    fun `given a calibration when nudged then only a brew from after it counts`() {
        val brews = listOf(brew(BrewRating.Sour, at = 5))
        fun calibratedAt(seconds: Long) =
            grinder.copy(calibratedAt = Instant.fromEpochSeconds(seconds))

        assertNull(grindNudge(beanId, calibratedAt(6), lowerIsFiner, brews))
        assertEquals(
            GrindSetting(13.0),
            grindNudge(beanId, calibratedAt(5), lowerIsFiner, brews)?.suggested,
        )
    }

    @Test
    fun `given no brew of the bean on the grinder when nudged then there is none`() {
        val sour = brew(BrewRating.Sour)
        val others =
            listOf(
                sour.copy(beanId = BeanId("other")),
                sour.copy(grinderId = UserGrinderId("other")),
            )

        assertNull(grindNudge(beanId, grinder, lowerIsFiner, others))
        assertNull(grindNudge(beanId, grinder, lowerIsFiner, emptyList()))
    }
}
