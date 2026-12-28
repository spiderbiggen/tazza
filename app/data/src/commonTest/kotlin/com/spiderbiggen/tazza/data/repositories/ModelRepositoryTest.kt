package com.spiderbiggen.tazza.data.repositories

import arrow.core.right
import com.spiderbiggen.tazza.data.load
import com.spiderbiggen.tazza.data.one
import com.spiderbiggen.tazza.data.testKoin
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.GrinderScale
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.domain.models.UserId
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.ModelRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Changing the shared catalog, and telling the rest of the app about it. */
class ModelRepositoryTest {
    private val requests = mutableListOf<HttpRequestData>()

    /** Without the lists that are loaded again after an edit. */
    private val writes
        get() = requests.filter { it.method != HttpMethod.Get }

    private var body = ""
    private var status = HttpStatusCode.OK

    private val koin =
        testKoin(
            MockEngine { request ->
                requests += request
                respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
            }
        )
    private val models = koin.get<ModelRepository>()

    private val grinderJson =
        """
        {"brand":"Two","name":"Dials","aliases":["2D"],"setting_type":"coarse_fine",
         "finer_is":"higher","main":{"min":1.0,"max":10.0,"step":1.0},
         "fine":{"min":0.0,"max":9.0,"step":0.5},"burr_tag":"64 mm"}
        """
    private val grinder =
        GrinderModel(
            GrinderModelId("g"),
            "Two",
            "Dials",
            FinerIs.Higher,
            DialRange(1.0, 10.0, 1.0),
            DialRange(0.0, 9.0, 0.5),
            listOf("2D"),
            GrinderScale.CoarseFine,
            "64 mm",
        )
    private val brewerJson =
        """
        {"brand":"Hario","name":"V60","aliases":["Dripper"],"category":"filter",
         "temp_control":"adjustable","notes":"Size 02"}
        """
    private val brewer =
        BrewerModel(
            BrewerModelId("b"),
            "Hario",
            "V60",
            MethodCategory.Filter,
            TempControl.Adjustable,
            listOf("Dripper"),
            "Size 02",
        )

    /** The [json] with the fields that only the server sets. */
    private fun stored(json: String, id: String) =
        json.trim().dropLast(1) + ""","id":"$id","created_by":"u"}"""

    private suspend fun assertSent(path: String, json: String) {
        val request = writes.last()
        assertEquals(HttpMethod.Put to path, request.method to request.url.encodedPath)
        val sent = Json.parseToJsonElement(request.body.toByteArray().decodeToString())
        assertEquals(Json.parseToJsonElement(json), sent)
    }

    @Test
    fun `given full models when saved then every field is sent`() = runTest {
        body = stored(grinderJson, "g")
        assertEquals(Unit.right(), models.saveGrinder(grinder))
        assertSent("/api/v1/grinders/g", grinderJson)

        body = stored(brewerJson, "b")
        assertEquals(Unit.right(), models.saveBrewer(brewer))
        assertSent("/api/v1/brewers/b", brewerJson)
    }

    @Test
    fun `given stored models when listed then nothing is lost`() = runTest {
        body = "[${stored(grinderJson, "g")}]"
        assertEquals(
            listOf(grinder.copy(createdBy = UserId("u"))).right(),
            koin.load(DataPart.GrinderModels) { get<GrinderRepository>().models() },
        )

        body = "[${stored(brewerJson, "b")}]"
        assertEquals(
            listOf(brewer.copy(createdBy = UserId("u"))).right(),
            koin.load(DataPart.BrewerModels) { get<BrewerRepository>().models() },
        )
    }

    @Test
    fun `given each kind of value when saved and listed then it is the same`() = runTest {
        val single = grinder.copy(fine = null, scale = GrinderScale.Single, burrTag = null)
        listOf(single, single.copy(scale = GrinderScale.Clicks, finerIs = FinerIs.Lower)).forEach {
            models.saveGrinder(it)
            body = "[${stored(writes.last().body.toByteArray().decodeToString(), "g")}]"
            val listed =
                koin
                    .load(DataPart.GrinderModels) { get<GrinderRepository>().models() }
                    .getOrNull()
                    ?.single()
            assertEquals(it.copy(createdBy = UserId("u")), listed)
        }
        MethodCategory.entries.zip(TempControl.entries + TempControl.None).forEach {
            val model = brewer.copy(category = it.first, tempControl = it.second)
            models.saveBrewer(model)
            body = "[${stored(writes.last().body.toByteArray().decodeToString(), "b")}]"
            val listed =
                koin
                    .load(DataPart.BrewerModels) { get<BrewerRepository>().models() }
                    .getOrNull()
                    ?.single()
            assertEquals(model.copy(createdBy = UserId("u")), listed)
        }
    }

    @Test
    fun `given an unknown roast level when loaded and saved then it is sent back`() = runTest {
        body =
            """{"id":"b1","is_blend":false,"name":"Gesha","roast_level":"omni","created_by":"u",
            "created_at":"2026-12-01T08:00:00Z","updated_at":"2026-12-01T08:00:00Z"}"""
        val beans = koin.get<BeanRepository>()

        val loaded = koin.one(bean.id).getOrNull()
        assertEquals(bean.copy(otherRoastLevel = "omni", createdBy = UserId("u")), loaded)
        beans.saveBean(checkNotNull(loaded))

        val sent = Json.parseToJsonElement(writes.last().body.toByteArray().decodeToString())
        assertEquals("omni", sent.jsonObject["roast_level"]?.jsonPrimitive?.content)
    }

    @Test
    fun `given a row when deleted then its path is used and a refusal is told`() = runTest {
        val roasters = koin.get<RoasterRepository>()
        status = HttpStatusCode.NoContent
        assertEquals(Unit.right(), roasters.deleteRoaster(RoasterId("r")))
        models.deleteGrinder(grinder.id)
        models.deleteBrewer(brewer.id)

        val expected = listOf("/api/v1/roasters/r", "/api/v1/grinders/g", "/api/v1/brewers/b")
        assertEquals(expected, writes.map { it.url.encodedPath })
        assertEquals(setOf(HttpMethod.Delete), writes.map { it.method }.toSet())

        status = HttpStatusCode.Conflict
        assertEquals(
            DomainError.InUse,
            roasters.deleteRoaster(RoasterId("r")).leftOrNull(),
        )
        status = HttpStatusCode.Forbidden
        assertEquals(DomainError.Forbidden, models.deleteGrinder(grinder.id).leftOrNull())
    }

    private val bean =
        Bean(
            id = BeanId("b1"),
            roasterId = null,
            name = "Gesha",
            originCountry = null,
            process = null,
            variety = null,
            roastLevel = null,
            flavorNotes = emptyList(),
            flavorTags = emptyList(),
            isBlend = false,
            barcode = null,
        )

    @Test
    fun `given each change when it is made then its list is loaded only after a success`() =
        runTest {
            val times =
                """"created_at":"2026-12-01T08:00:00Z","updated_at":"2026-12-01T08:00:00Z""""
            val shared = """"name":"Gesha","created_by":"u",$times"""
            val beans = koin.get<BeanRepository>()
            val roasters = koin.get<RoasterRepository>()
            val changes =
                listOf(
                    """{"id":"b1","is_blend":false,$shared}""" to suspend { beans.saveBean(bean) },
                    "" to suspend { beans.deleteBean(bean.id) },
                    """{"id":"r",$shared}""" to
                        suspend { roasters.saveRoaster(Roaster(RoasterId("r"), "N", null, null)) },
                    "" to suspend { roasters.deleteRoaster(RoasterId("r")) },
                    stored(grinderJson, "g") to suspend { models.saveGrinder(grinder) },
                    "" to suspend { models.deleteGrinder(grinder.id) },
                    stored(brewerJson, "b") to suspend { models.saveBrewer(brewer) },
                    "" to suspend { models.deleteBrewer(brewer.id) },
                )

            val loaded = changes.flatMap { (response, change) ->
                body = response
                status = HttpStatusCode.InternalServerError
                change()
                assertEquals(emptyList(), requests.filter { it.method == HttpMethod.Get })

                status = if (response.isEmpty()) HttpStatusCode.NoContent else HttpStatusCode.OK
                change()
                val lists = requests.filter { it.method == HttpMethod.Get }
                requests.clear()
                lists.map { it.url.encodedPath }
            }

            val kinds = listOf("beans", "roasters", "grinders", "brewers")
            assertEquals(kinds.flatMap { kind -> List(2) { "/api/v1/$kind" } }, loaded)
        }
}
