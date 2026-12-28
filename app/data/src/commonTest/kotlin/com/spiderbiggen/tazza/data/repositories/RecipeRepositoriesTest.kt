package com.spiderbiggen.tazza.data.repositories

import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.data.load
import com.spiderbiggen.tazza.data.testKoin
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrindRange
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.RecipeStep
import com.spiderbiggen.tazza.domain.models.StepType
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository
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
import kotlin.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json

/** Recipes, own methods and grind references. */
class RecipeRepositoriesTest {
    /** Answers each path with its body, and any other with a 404. */
    private fun koin(vararg bodies: Pair<String, String>) =
        testKoin(
            MockEngine { request ->
                requests += request
                val body = bodies.toMap()[request.url.encodedPath]
                respond(
                    body ?: """{"error":"no"}""",
                    if (body == null) HttpStatusCode.NotFound else HttpStatusCode.OK,
                    headersOf(HttpHeaders.ContentType, "application/json"),
                )
            }
        )

    private val requests = mutableListOf<HttpRequestData>()

    /** Without the lists that are loaded again after an edit. */
    private val writes
        get() = requests.filter { it.method != HttpMethod.Get }

    private val changed = Instant.parse("2026-12-02T08:00:00Z")

    private fun recipe(id: String, isBuiltIn: Boolean, extra: String = "") =
        """
        {"id":"$id","is_builtin":$isBuiltIn,"is_public":true,"name":"Recipe $id","method_id":"m1",
         "dose_g":15.0,"target_g":250.0,$extra
         "created_at":"2026-12-01T08:00:00Z","updated_at":"2026-12-02T08:00:00Z"}
        """

    private fun minimal(id: String, isBuiltIn: Boolean) =
        Recipe(
            RecipeId(id),
            "Recipe $id",
            MethodId("m1"),
            15.0,
            250.0,
            changed,
            isBuiltIn,
            isPublic = true,
        )

    @Test
    fun `given public and own recipes when loaded then those that others share are left out`() =
        runTest {
            val public = "[${recipe("1", true)},${recipe("2", false)},${recipe("3", false)}]"
            val koin =
                koin("/api/v1/recipes" to public, "/api/v1/me/recipes" to "[${recipe("3", false)}]")

            val loaded = koin.load(DataPart.Recipes) { get<RecipeRepository>().recipes() }

            assertEquals(listOf(minimal("1", true), minimal("3", false)).right(), loaded)
        }

    @Test
    fun `given a recipe with every field when loaded then all are mapped`() = runTest {
        val types =
            listOf("bloom", "pour", "wait", "stir", "press", "pre_infuse", "extract", "stop")
        val steps =
            types.withIndex().joinToString { (at, type) ->
                """{"type":"$type","at_s":$at.0,"to_g":45.0,"note":"slow"}"""
            }
        val extra =
            """
            "bean_id":"b1","brewer_id":"w1","water_temp_c":94.0,"temp_note":"Off the boil",
            "time_s":165.0,"rest":{"from_day":7,"to_day":28},"notes":"Swirl","steps":[$steps],
            "grind_ranges":[{"grinder_id":"g1","min":22.0,"max":28.0}],
            """
        val koin =
            koin(
                "/api/v1/recipes" to "[]",
                "/api/v1/me/recipes" to "[${recipe("1", false, extra)}]",
            )

        assertEquals(
            listOf(full).right(),
            koin.load(DataPart.Recipes) { get<RecipeRepository>().recipes() },
        )
    }

    private val full =
        minimal("1", false)
            .copy(
                beanId = BeanId("b1"),
                brewerId = BrewerModelId("w1"),
                waterTempC = 94.0,
                tempNote = "Off the boil",
                timeS = 165.0,
                restDays = 7..28,
                steps =
                    StepType.entries.mapIndexed { at, type ->
                        RecipeStep(type, at.toDouble(), 45.0, "slow")
                    },
                grindRanges = listOf(GrindRange(GrinderModelId("g1"), 22.0, 28.0)),
                notes = "Swirl",
            )

    @Test
    fun `given a recipe with every field when saved and deleted then all are sent`() = runTest {
        val recipes = koin("/api/v1/me/recipes/1" to recipe("1", false)).get<RecipeRepository>()

        assertEquals(Unit.right(), recipes.saveRecipe(full))
        assertEquals(Unit.right(), recipes.deleteRecipe(full.id))

        assertEquals(listOf(HttpMethod.Put, HttpMethod.Delete), writes.map { it.method })
        val sent = Json.parseToJsonElement(writes.first().body.toByteArray().decodeToString())
        val steps =
            listOf("bloom", "pour", "wait", "stir", "press", "pre_infuse", "extract", "stop")
                .withIndex()
                .joinToString { (at, type) ->
                    """{"type":"$type","at_s":$at.0,"to_g":45.0,"note":"slow"}"""
                }
        val expected =
            """
            {"name":"Recipe 1","method_id":"m1","dose_g":15.0,"target_g":250.0,"is_public":true,
             "bean_id":"b1","brewer_id":"w1","water_temp_c":94.0,"temp_note":"Off the boil",
             "time_s":165.0,"rest":{"from_day":7,"to_day":28},"notes":"Swirl","steps":[$steps],
             "grind_ranges":[{"grinder_id":"g1","min":22.0,"max":28.0}]}
            """
        assertEquals(Json.parseToJsonElement(expected), sent)
    }

    @Test
    fun `given one list that fails when recipes are loaded then that is returned`() = runTest {
        val koin = koin("/api/v1/recipes" to "[]")

        assertEquals(
            DomainError.NotFound.left(),
            koin.load(DataPart.Recipes) { get<RecipeRepository>().recipes() },
        )
    }

    @Test
    fun `given own methods when loaded then they are mapped`() = runTest {
        val koin =
            koin(
                "/api/v1/methods" to "[]",
                "/api/v1/me/methods" to """[{"id":"m9","name":"Moka pot","category":"other"}]""",
            )

        val expected = Method(MethodId("m9"), "Moka pot", MethodCategory.Other)
        assertEquals(
            listOf(expected).right(),
            koin.load(DataPart.Methods) { get<MethodRepository>().ownMethods() },
        )
    }

    @Test
    fun `given references when loaded then offsets may be missing`() = runTest {
        val body =
            """
            [{"method_id":"m1","grind":{"main":4.0,"fine":7.5},"set_at":"2026-12-02T08:00:00Z",
              "bean_offsets":[{"bean_id":"b1","amount":-1.5}]},
             {"method_id":"m2","grind":{"main":14.0},"set_at":"2026-12-02T08:00:00Z"}]
            """
        val grinder =
            """{"id":"g1","grinder_id":"n1","created_at":"2026-12-01T08:00:00Z",
                "updated_at":"2026-12-01T08:00:00Z"}"""
        val koin =
            koin("/api/v1/me/grinders" to "[$grinder]", "/api/v1/me/grinders/g1/references" to body)

        assertEquals(
            listOf(
                    GrindReference(
                        MethodId("m1"),
                        GrindSetting(4.0, 7.5),
                        changed,
                        mapOf(BeanId("b1") to -1.5),
                    ),
                    GrindReference(MethodId("m2"), GrindSetting(14.0), changed),
                )
                .right(),
            koin
                .load(DataPart.OwnGrinders) { get<GrinderRepository>().references() }
                .map { it[UserGrinderId("g1")] },
        )
    }

    @Test
    fun `given references when saved then they replace those of the grinder`() = runTest {
        val path = "/api/v1/me/grinders/g1/references"
        val koin = koin(path to "[]")
        val reference =
            GrindReference(MethodId("m1"), GrindSetting(14.0), changed, mapOf(BeanId("b1") to 1.0))

        val saved =
            koin.get<GrinderRepository>().saveReferences(UserGrinderId("g1"), listOf(reference))

        assertEquals(Unit.right(), saved)
    }

    @Test
    fun `given an own method when saved and deleted then it is sent`() = runTest {
        val row = """{"id":"m9","name":"Moka pot","category":"other"}"""
        val methods = koin("/api/v1/me/methods/m9" to row).get<MethodRepository>()
        val moka = Method(MethodId("m9"), "Moka pot", MethodCategory.Other)

        assertEquals(Unit.right(), methods.saveMethod(moka))
        assertEquals(Unit.right(), methods.deleteMethod(moka.id))

        assertEquals(listOf(HttpMethod.Put, HttpMethod.Delete), writes.map { it.method })
        assertEquals(
            Json.parseToJsonElement("""{"category":"other","name":"Moka pot"}"""),
            Json.parseToJsonElement(writes.first().body.toByteArray().decodeToString()),
        )
    }
}
