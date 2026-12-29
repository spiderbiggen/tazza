package com.spiderbiggen.tazza.data.repositories

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.data.load
import com.spiderbiggen.tazza.data.offline.FakeServer
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonObject

class BagRepositoryTest {
    private val server = FakeServer()
    private val koin = server.koin
    private val bags = koin.get<BagRepository>()

    @BeforeTest fun logIn() = runTest { server.login() }

    private val times =
        """"created_at":"2026-12-01T08:00:00Z","updated_at":"2026-12-01T08:00:00Z""""
    private val fullFields =
        """
        "bean_id":"b1","roasted_on":"2026-12-01","purchased_on":"2026-12-03","weight_g":250.0,
        "price_cents":1450,"opened_on":"2026-12-10","finished_on":"2026-12-24","notes":"gift"
        """
            .trimIndent()
    private val minimal = Bag(BagId("p2"), BeanId("b1"))
    private val full =
        Bag(
            id = BagId("p1"),
            beanId = BeanId("b1"),
            roastedOn = LocalDate(2026, 12, 1),
            purchasedOn = LocalDate(2026, 12, 3),
            weightG = 250.0,
            priceCents = 1450,
            openedOn = LocalDate(2026, 12, 10),
            finishedOn = LocalDate(2026, 12, 24),
            notes = "gift",
        )

    @Test
    fun `given a full and a minimal bag when listed then both are mapped`() = runTest {
        server.changes =
            mapOf(
                "bags" to """[{"id":"p1",$fullFields,$times},{"id":"p2","bean_id":"b1",$times}]"""
            )

        assertEquals(
            listOf(full, minimal).right(),
            koin.load(DataPart.Bags) { bags.bags() },
        )
    }

    @Test
    fun `given a bean when listed then the bags are filtered by it`() = runTest {
        server.changes =
            mapOf(
                "bags" to """[{"id":"p1",$fullFields,$times},{"id":"p3","bean_id":"b2",$times}]"""
            )

        val found = koin.load(DataPart.Bags) { bags.bags(BeanId("b1")) }

        assertEquals(listOf(full).right(), found)
    }

    @Test
    fun `given a full and a minimal bag when saved then its fields are put under its id`() =
        runTest {
            val expected = mapOf(full to "{$fullFields}", minimal to """{"bean_id":"b1"}""")
            expected.forEach { (bag, fields) ->
                assertEquals(Unit.right(), bags.saveBag(bag))

                assertEquals("PUT /api/v1/bags/${bag.id.value}", server.writes.last().toString())
                val sent = Json.parseToJsonElement(server.bodies.last())
                assertEquals(
                    Json.parseToJsonElement(fields).jsonObject.toMap(),
                    sent.jsonObject.filterValues { it != JsonNull },
                )
            }
        }

    @Test
    fun `given a bag when deleted then the request names it`() = runTest {
        assertEquals(Unit.right(), bags.deleteBag(full.id))

        assertEquals("DELETE /api/v1/bags/p1", server.writes.single().toString())
    }

    @Test
    fun `given a bag that is gone when saved or deleted then that is returned`() = runTest {
        server.missing += "/api/v1/bags/p1"

        assertEquals(DomainError.NotFound.left(), bags.saveBag(full))
        assertEquals(DomainError.NotFound.left(), bags.deleteBag(full.id))
    }
}
