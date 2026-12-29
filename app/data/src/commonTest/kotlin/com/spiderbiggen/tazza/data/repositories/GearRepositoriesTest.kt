package com.spiderbiggen.tazza.data.repositories

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.data.load
import com.spiderbiggen.tazza.data.offline.FakeServer
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonObject

/** Brewers, and deleting own gear. */
class GearRepositoriesTest {
    private val server = FakeServer()
    private val koin = server.koin
    private val brewers = koin.get<BrewerRepository>()

    @BeforeTest fun logIn() = runTest { server.login() }

    private val times =
        """"created_at":"2026-12-01T08:00:00Z","updated_at":"2026-12-01T08:00:00Z""""
    private val full = UserBrewer(UserBrewerId("b1"), BrewerModelId("m1"), "Kitchen", "54 mm")
    private val minimal = UserBrewer(UserBrewerId("b2"), BrewerModelId("m1"))

    @Test
    fun `given brewer models when listed then every kind is mapped`() = runTest {
        val body =
            """
            [{"id":"1","brand":"Sage","name":"Bambino","aliases":["Breville Bambino"],
              "category":"espresso","temp_control":"none","notes":"54 mm"},
             {"id":"2","brand":"Gaggia","name":"Classic","category":"immersion","temp_control":"fixed"},
             {"id":"3","brand":"Hario","name":"V60","category":"filter","temp_control":"adjustable"}]
            """
        server.responses["/api/v1/brewers"] = body

        val models =
            koin.load(DataPart.BrewerModels) { get<BrewerRepository>().models() }.getOrNull()

        assertEquals(
            listOf(
                BrewerModel(
                    BrewerModelId("1"),
                    "Sage",
                    "Bambino",
                    MethodCategory.Espresso,
                    TempControl.None,
                    listOf("Breville Bambino"),
                    "54 mm",
                ),
                BrewerModel(
                    BrewerModelId("2"),
                    "Gaggia",
                    "Classic",
                    MethodCategory.Immersion,
                    TempControl.Fixed,
                ),
                BrewerModel(
                    BrewerModelId("3"),
                    "Hario",
                    "V60",
                    MethodCategory.Filter,
                    TempControl.Adjustable,
                ),
            ),
            models?.sortedBy { it.id.value },
        )
    }

    @Test
    fun `given own brewers when listed then optional fields may be missing`() = runTest {
        val body =
            """
            [{"id":"b1","brewer_id":"m1","nickname":"Kitchen","notes":"54 mm",$times},
             {"id":"b2","brewer_id":"m1",$times}]
            """
        server.changes = mapOf("user_brewers" to body)

        assertEquals(
            listOf(full, minimal).right(),
            koin.load(DataPart.OwnBrewers) { get<BrewerRepository>().ownBrewers() },
        )
    }

    @Test
    fun `given a full and a minimal brewer when saved then its fields are put under its id`() =
        runTest {
            val expected =
                mapOf(
                    full to """{"brewer_id":"m1","nickname":"Kitchen","notes":"54 mm"}""",
                    minimal to """{"brewer_id":"m1"}""",
                )
            expected.forEach { (brewer, fields) ->
                assertEquals(Unit.right(), brewers.saveBrewer(brewer))

                val path = "/api/v1/me/brewers/${brewer.id.value}"
                assertEquals("PUT $path", server.writes.last().toString())
                val sent = Json.parseToJsonElement(server.bodies.last())
                assertEquals(
                    Json.parseToJsonElement(fields).jsonObject.toMap(),
                    sent.jsonObject.filterValues { it != JsonNull },
                )
            }
        }

    @Test
    fun `given own gear when deleted then the requests name it`() = runTest {
        val brewer = brewers.deleteBrewer(full.id)
        val grinder = koin.get<GrinderRepository>().deleteGrinder(UserGrinderId("g1"))

        assertEquals(listOf(Unit.right(), Unit.right()), listOf(brewer, grinder))
        assertEquals(
            listOf("DELETE /api/v1/me/brewers/b1", "DELETE /api/v1/me/grinders/g1"),
            server.writes.map { it.toString() },
        )
    }

    @Test
    fun `given gear that is gone when deleted then that is returned`() = runTest {
        server.missing += setOf("/api/v1/me/brewers/b1", "/api/v1/me/grinders/g1")

        val brewer = brewers.deleteBrewer(full.id)
        val grinder = koin.get<GrinderRepository>().deleteGrinder(UserGrinderId("g1"))

        assertEquals(DomainError.NotFound.left(), brewer)
        assertEquals(DomainError.NotFound.left(), grinder)
    }

    private val minimalGrinder =
        UserGrinder(UserGrinderId("g1"), GrinderModelId("m1"), null, null, null)

    @Test
    fun `given a full grinder when saved then every field is sent`() = runTest {
        val grinder =
            minimalGrinder.copy(
                nickname = "Kitchen",
                calibratedAt = Instant.parse("2026-12-02T08:00:00Z"),
                notes = "Burr at 6",
            )

        koin.get<GrinderRepository>().saveGrinder(grinder)

        val expected =
            """
            {"grinder_id":"m1","nickname":"Kitchen","calibrated_at":"2026-12-02T08:00:00Z",
             "notes":"Burr at 6"}
            """
        assertEquals("PUT /api/v1/me/grinders/g1", server.writes.single().toString())
        assertEquals(
            Json.parseToJsonElement(expected),
            Json.parseToJsonElement(server.bodies.single()),
        )
    }

    @Test
    fun `given a grinder with only a model when saved then nothing else is set`() = runTest {
        koin.get<GrinderRepository>().saveGrinder(minimalGrinder)

        assertEquals("PUT /api/v1/me/grinders/g1", server.writes.single().toString())
        assertEquals(
            Json.parseToJsonElement("""{"grinder_id":"m1"}"""),
            Json.parseToJsonElement(server.bodies.single()),
        )
    }
}
