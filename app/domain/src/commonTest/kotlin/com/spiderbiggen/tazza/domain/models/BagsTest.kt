package com.spiderbiggen.tazza.domain.models

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant
import kotlinx.datetime.LocalDate

class BagsTest {
    private val bag = Bag(BagId("bag"), BeanId("bean"), weightG = 250.0)

    private fun brew(doseG: Double, bagId: BagId? = bag.id) =
        Brew(
            id = BrewId("brew"),
            brewedAt = Instant.fromEpochSeconds(0),
            beanId = bag.beanId,
            grinderId = UserGrinderId("grinder"),
            methodId = MethodId("method"),
            grind = GrindSetting(14.0),
            doseG = doseG,
            bagId = bagId,
        )

    @Test
    fun `given brews from several bags when the rest is worked out then only its own count`() {
        val brews = listOf(brew(18.0), brew(18.5), brew(30.0, BagId("other")), brew(30.0, null))

        assertEquals(213.5, bag.gramsLeft(brews))
    }

    @Test
    fun `given more brewed than the bag held when the rest is worked out then it is zero`() {
        assertEquals(0.0, bag.gramsLeft(listOf(brew(200.0), brew(56.0))))
    }

    @Test
    fun `given no weight when the rest is worked out then it is not known`() {
        assertNull(bag.copy(weightG = null).gramsLeft(listOf(brew(18.0))))
    }

    @Test
    fun `given each boundary when the status is worked out then it changes on the right day`() {
        val today = LocalDate(2026, 12, 31)
        val expected =
            mapOf(
                LocalDate(2027, 1, 1) to RestStatus.Resting(8),
                today to RestStatus.Resting(7),
                LocalDate(2026, 12, 25) to RestStatus.Resting(1),
                LocalDate(2026, 12, 24) to RestStatus.Peak,
                LocalDate(2026, 12, 3) to RestStatus.Peak,
                LocalDate(2026, 12, 2) to RestStatus.PastPeak,
            )
        expected.forEach { (roastedOn, status) ->
            assertEquals(status, RestStatus.of(roastedOn, today), "$roastedOn")
        }
    }
}
