package com.spiderbiggen.tazza.data.repositories

import com.spiderbiggen.tazza.data.load
import com.spiderbiggen.tazza.data.testKoin
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewRating
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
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
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonObject

class BrewRepositoriesTest {
    private val requests = mutableListOf<HttpRequestData>()

    /** Without the lists that are loaded again after an edit. */
    private val writes
        get() = requests.filter { it.method != HttpMethod.Get }

    private fun koin(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        testKoin(
            MockEngine { request ->
                requests += request
                // Grinders come with their usual settings, which these tests do not have.
                val isSettings = request.url.encodedPath.endsWith("/references")
                respond(
                    if (isSettings) "[]" else body,
                    status,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        )

    private val fullJson =
        """
        {"id":"w1","brewed_at":"2026-12-22T08:00:00Z","bean_id":"b1","user_grinder_id":"g1",
         "method_id":"m1","grind":{"main":4.0,"fine":7.5},"dose_g":18.0,"yield_g":36.5,
         "time_s":28.0,"rating":"sour","score":3,"taste_tags":["lemon"],"notes":"fast",
         "bag_id":"p1","water_g":250.0,"water_temp_c":94.0,"user_brewer_id":"u1","recipe_id":"r1",
         "created_at":"2026-12-22T08:00:01Z","updated_at":"2026-12-22T08:00:01Z"}
        """
            .trimIndent()

    private val full =
        Brew(
            id = BrewId("w1"),
            brewedAt = Instant.parse("2026-12-22T08:00:00Z"),
            beanId = BeanId("b1"),
            grinderId = UserGrinderId("g1"),
            methodId = MethodId("m1"),
            grind = GrindSetting(4.0, 7.5),
            doseG = 18.0,
            yieldG = 36.5,
            timeS = 28.0,
            rating = BrewRating.Sour,
            score = 3,
            tasteTags = listOf("lemon"),
            notes = "fast",
            bagId = BagId("p1"),
            waterG = 250.0,
            waterTempC = 94.0,
            brewerId = UserBrewerId("u1"),
            recipeId = RecipeId("r1"),
        )

    @Test
    fun `given brews when listed then they are mapped and filtered by bean`() = runTest {
        val brews =
            koin("[$fullJson]").load(DataPart.Brews) { get<BrewRepository>().brews(BeanId("b1")) }

        assertEquals(listOf(full), brews.getOrNull())
        assertEquals("/api/v1/brews", requests.single().url.encodedPath)
        assertEquals(emptySet(), requests.single().url.parameters.names())
    }

    @Test
    fun `given every rating when listed then each is mapped`() = runTest {
        val expected = listOf("sour", "balanced", "bitter").zip(BrewRating.entries)
        expected.forEach { (value, rating) ->
            val body = "[${fullJson.replace("sour", value)}]"
            val brew =
                koin(body)
                    .load(DataPart.Brews) { get<BrewRepository>().brews(BeanId("b1")) }
                    .getOrNull()
                    ?.single()
            assertEquals(rating, brew?.rating)
        }
    }

    @Test
    fun `given an unknown rating when listed then the brew has no rating`() = runTest {
        val body = "[${fullJson.replace("sour", "salty")}]"

        val brews =
            koin(body)
                .load(DataPart.Brews) { get<BrewRepository>().brews(BeanId("b1")) }
                .getOrNull()

        assertEquals(listOf(full.copy(rating = null)), brews)
    }

    @Test
    fun `given a full brew when saved then it is put under its id with every field`() = runTest {
        BrewRating.entries.zip(listOf("sour", "balanced", "bitter")).forEach { (rating, value) ->
            val result = koin(fullJson).get<BrewRepository>().saveBrew(full.copy(rating = rating))

            assertTrue(result.isRight())
            val request = writes.last()
            assertEquals(HttpMethod.Put, request.method)
            assertEquals("/api/v1/brews/w1", request.url.encodedPath)
            val sent = Json.parseToJsonElement(request.body.toByteArray().decodeToString())
            val fields =
                Json.parseToJsonElement(fullJson.replace("sour", value)).jsonObject -
                    setOf("id", "created_at", "updated_at")
            assertEquals(fields, sent.jsonObject.filterValues { it != JsonNull })
        }
    }

    @Test
    fun `given each status when a brew is saved then the matching error is returned`() = runTest {
        val expected =
            mapOf(
                HttpStatusCode.Unauthorized to DomainError.Unauthorized,
                HttpStatusCode.NotFound to DomainError.NotFound,
                HttpStatusCode.UnprocessableEntity to DomainError.Invalid("HTTP 422"),
            )
        expected.forEach { (status, error) ->
            val result = koin("""{"error":"no"}""", status).get<BrewRepository>().saveBrew(full)
            assertEquals(error, result.leftOrNull())
        }
    }

    @Test
    fun `given methods when listed then each category is mapped`() = runTest {
        val names = listOf("espresso", "filter", "immersion", "other")
        val body =
            names.joinToString(",", "[", "]") { """{"id":"$it","name":"N","category":"$it"}""" }

        val methods =
            koin(body).load(DataPart.Methods) { get<MethodRepository>().ownMethods() }.getOrNull()

        assertEquals(
            names.zip(MethodCategory.entries) { id, category ->
                Method(MethodId(id), "N", category)
            },
            methods,
        )
    }

    @Test
    fun `given an unknown category when methods are listed then Unexpected is returned`() =
        runTest {
            val body = """[{"id":"1","name":"Siphon","category":"vacuum"}]"""

            val result = koin(body).load(DataPart.Methods) { get<MethodRepository>().methods() }

            assertIs<DomainError.Unexpected>(result.leftOrNull())
        }

    @Test
    fun `given grinder models when listed then dials and finer direction are mapped`() = runTest {
        val body =
            """
            [{"id":"1","brand":"Sage","name":"Pro","setting_type":"single","finer_is":"lower",
              "aliases":["Breville Pro"],
              "main":{"min":1.0,"max":60.0,"step":1.0}},
             {"id":"2","brand":"Two","name":"Dials","setting_type":"coarse_fine",
              "finer_is":"higher","main":{"min":1.0,"max":10.0,"step":1.0},
              "fine":{"min":0.0,"max":9.0,"step":0.5}}]
            """

        val models =
            koin(body)
                .load(DataPart.GrinderModels) { get<GrinderRepository>().models() }
                .getOrNull()

        val single =
            GrinderModel(
                GrinderModelId("1"),
                "Sage",
                "Pro",
                FinerIs.Lower,
                DialRange(1.0, 60.0, 1.0),
                null,
                listOf("Breville Pro"),
            )
        val double =
            GrinderModel(
                GrinderModelId("2"),
                "Two",
                "Dials",
                FinerIs.Higher,
                DialRange(1.0, 10.0, 1.0),
                DialRange(0.0, 9.0, 0.5),
            )
        assertEquals(listOf(single, double), models)
    }

    @Test
    fun `given own grinders when listed then optional fields may be missing`() = runTest {
        val times = """"created_at":"2026-12-01T08:00:00Z","updated_at":"2026-12-01T08:00:00Z""""
        val body =
            """
            [{"id":"g1","grinder_id":"1","nickname":"Kitchen",
              "calibrated_at":"2026-12-02T08:00:00Z","notes":"Burr at 6",$times},
             {"id":"g2","grinder_id":"1",$times}]
            """

        val grinders =
            koin(body)
                .load(DataPart.OwnGrinders) { get<GrinderRepository>().ownGrinders() }
                .getOrNull()

        val calibrated = Instant.parse("2026-12-02T08:00:00Z")
        assertEquals(
            listOf(
                UserGrinder(
                    UserGrinderId("g1"),
                    GrinderModelId("1"),
                    "Kitchen",
                    calibrated,
                    "Burr at 6",
                ),
                UserGrinder(UserGrinderId("g2"), GrinderModelId("1"), null, null),
            ),
            grinders,
        )
        assertEquals("/api/v1/me/grinders", requests.first().url.encodedPath)
    }

    @Test
    fun `given a brew when deleted then its id is sent`() = runTest {
        val result = koin("", HttpStatusCode.NoContent).get<BrewRepository>().deleteBrew(full.id)

        assertTrue(result.isRight())
        val request = writes.single()
        assertEquals(
            HttpMethod.Delete to "/api/v1/brews/w1",
            request.method to request.url.encodedPath,
        )
    }
}
