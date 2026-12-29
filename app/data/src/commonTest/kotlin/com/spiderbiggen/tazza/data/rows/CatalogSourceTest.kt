package com.spiderbiggen.tazza.data.rows

import arrow.core.Either
import arrow.core.right
import com.spiderbiggen.tazza.data.dataModule
import com.spiderbiggen.tazza.data.network.InMemoryTokenStore
import com.spiderbiggen.tazza.data.offline.InMemoryLocalStore
import com.spiderbiggen.tazza.data.offline.InMemoryPhotoFiles
import com.spiderbiggen.tazza.data.offline.LocalStore
import com.spiderbiggen.tazza.data.offline.PhotoFiles
import com.spiderbiggen.tazza.data.offline.SendLater
import com.spiderbiggen.tazza.data.offlineModule
import com.spiderbiggen.tazza.data.platformModule
import com.spiderbiggen.tazza.data.testKoin
import com.spiderbiggen.tazza.domain.models.AuthToken
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.models.TokenId
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.ModelRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import org.koin.dsl.module

/** What each source of rows does with the catalog. */
abstract class CatalogSourceTest {
    internal abstract fun koin(engine: HttpClientEngine): Koin

    /** The rows of the server by their kind and id. */
    private val rows = mutableMapOf<String, LinkedHashMap<String, String>>()
    private var refusal: HttpStatusCode? = null

    /** The login of the user, which a browser has in a cookie. */
    internal val tokens = InMemoryTokenStore()

    @BeforeTest fun logIn() = runTest { tokens.save(AuthToken(TokenId("t1"), "secret")) }

    private val koin by lazy {
        koin(
            MockEngine { request ->
                val path = request.url.encodedPath.removePrefix("/api/v1/")
                val kind = path.substringBefore('/')
                val id = path.substringAfter('/', "")
                val stored = rows.getOrPut(kind) { linkedMapOf() }
                val answer =
                    when {
                        kind == "me" -> """{"id":"u1","username":"anna","is_admin":true}"""
                        refusal != null -> """{"error":"no"}"""
                        request.method == HttpMethod.Get -> stored.values.toString()
                        request.method == HttpMethod.Delete -> "".also { stored.remove(id) }
                        else -> {
                            val body = request.body.toByteArray().decodeToString()
                            row(id, body).also { stored[id] = it }
                        }
                    }
                val status = refusal.takeIf { kind != "me" } ?: HttpStatusCode.OK
                respond(answer, status, headersOf(HttpHeaders.ContentType, "application/json"))
            }
        )
    }

    private fun row(id: String, fields: String): String {
        val made =
            """{"id":"$id","created_by":"u1","created_at":"2026-12-01T08:00:00Z",
                "updated_at":"2026-12-01T08:00:00Z"}"""
        return JsonObject(
                Json.parseToJsonElement(fields).jsonObject +
                    Json.parseToJsonElement(made).jsonObject
            )
            .toString()
    }

    /** What can be done with the rows of one kind, which all have an id and a name. */
    private inner class Kind(
        val path: String,
        val part: DataPart,
        val fields: (String) -> String,
        val names: Flow<Stored<List<String>>>,
        val save: suspend (String, String) -> Either<DomainError, Unit>,
        val delete: suspend (String) -> Either<DomainError, Unit>,
    ) {
        fun onServer(vararg names: Pair<String, String>) {
            val stored =
                names.associateTo(linkedMapOf()) { (id, name) -> id to row(id, fields(name)) }
            rows[path] = stored
        }
    }

    private val kinds by lazy {
        val roasters = koin.get<RoasterRepository>()
        val beans = koin.get<BeanRepository>()
        val models = koin.get<ModelRepository>()
        listOf(
            Kind(
                "roasters",
                DataPart.Roasters,
                { """{"name":"$it"}""" },
                roasters.roasters().map { stored -> stored.map { all -> all.map { it.name } } },
                { id, name -> roasters.saveRoaster(Roaster(RoasterId(id), name, null, null)) },
                { roasters.deleteRoaster(RoasterId(it)) },
            ),
            Kind(
                "beans",
                DataPart.Beans,
                { """{"name":"$it","is_blend":false}""" },
                beans.beans().map { stored -> stored.map { all -> all.map { it.name } } },
                { id, name ->
                    val bean = beans.beans().first().value.first()
                    beans.saveBean(bean.copy(id = BeanId(id), name = name))
                },
                { beans.deleteBean(BeanId(it)) },
            ),
            Kind(
                "grinders",
                DataPart.GrinderModels,
                {
                    """{"brand":"X","name":"$it","finer_is":"lower","setting_type":"single",
                        "main":{"min":0.0,"max":40.0,"step":1.0}}"""
                },
                koin.get<GrinderRepository>().models().map { stored ->
                    stored.map { all -> all.map(GrinderModel::name) }
                },
                { id, name ->
                    val model = koin.get<GrinderRepository>().models().first().value.first()
                    models.saveGrinder(model.copy(id = GrinderModelId(id), name = name))
                },
                { models.deleteGrinder(GrinderModelId(it)) },
            ),
            Kind(
                "brewers",
                DataPart.BrewerModels,
                { """{"brand":"X","name":"$it","category":"filter","temp_control":"none"}""" },
                koin.get<BrewerRepository>().models().map { stored ->
                    stored.map { all -> all.map(BrewerModel::name) }
                },
                { id, name ->
                    val model = koin.get<BrewerRepository>().models().first().value.first()
                    models.saveBrewer(model.copy(id = BrewerModelId(id), name = name))
                },
                { models.deleteBrewer(BrewerModelId(it)) },
            ),
        )
    }

    /** Runs [check] for each kind after its rows "a" and "b" were loaded. */
    private fun forEachKind(check: suspend (Kind) -> Unit) = runTest {
        kinds.forEach { kind ->
            refusal = null
            kind.onServer("b" to "beta", "a" to "Alfa")
            assertEquals(emptyMap(), koin.get<Refresher>().refresh(setOf(kind.part)))
            check(kind)
        }
    }

    @Test
    fun `given rows on the server when loaded then they are complete and in order`() = runTest {
        kinds.forEach { kind ->
            kind.onServer("c" to "Charlie", "b" to "beta", "a" to "Alfa")
            assertEquals(Stored(emptyList(), isComplete = false), kind.names.first())

            koin.get<Refresher>().refresh(setOf(kind.part))

            val names = listOf("Alfa", "beta", "Charlie")
            assertEquals(Stored(names, isComplete = true), kind.names.first(), kind.path)
        }
    }

    @Test
    fun `given loaded rows when one is added or changed then it shows`() = forEachKind { kind ->
        assertEquals(Unit.right(), kind.save("c", "aardvark"))
        assertEquals(Unit.right(), kind.save("a", "zulu"))

        assertEquals(listOf("aardvark", "beta", "zulu"), kind.names.first().value, kind.path)
        assertEquals(setOf("a", "b", "c"), rows.getValue(kind.path).keys.toSet())
    }

    @Test
    fun `given loaded rows when one is deleted then it is gone`() = forEachKind { kind ->
        assertEquals(Unit.right(), kind.delete("a"))

        assertEquals(listOf("beta"), kind.names.first().value, kind.path)
        assertEquals(setOf("b"), rows.getValue(kind.path).keys.toSet())
    }

    @Test
    fun `given a server that refuses when written then that is told and the rows stay`() =
        forEachKind { kind ->
            refusal = HttpStatusCode.Forbidden
            assertEquals(DomainError.Forbidden, kind.save("a", "zulu").leftOrNull())
            refusal = HttpStatusCode.UnprocessableEntity
            assertEquals(DomainError.Invalid("HTTP 422"), kind.save("a", "zulu").leftOrNull())
            refusal = HttpStatusCode.NotFound
            assertEquals(DomainError.NotFound, kind.delete("a").leftOrNull())

            assertEquals(listOf("Alfa", "beta"), kind.names.first().value, kind.path)
        }

    @Test
    fun `given a server that fails when loaded again then that is told and the rows stay`() =
        forEachKind { kind ->
            refusal = HttpStatusCode.InternalServerError

            val failures = koin.get<Refresher>().refresh(setOf(kind.part))

            assertEquals(mapOf(kind.part to DomainError.Unavailable()), failures)
            val names = listOf("Alfa", "beta")
            assertEquals(Stored(names, isComplete = true), kind.names.first(), kind.path)
        }
}

class BrowserCatalogSourceTest : CatalogSourceTest() {
    override fun koin(engine: HttpClientEngine): Koin = testKoin(engine)
}

class OfflineCatalogSourceTest : CatalogSourceTest() {
    override fun koin(engine: HttpClientEngine): Koin = koinApplication {
        modules(
            platformModule(engine, tokens),
            dataModule("http://api.test"),
            offlineModule("http://api.test"),
            module {
                single<LocalStore> { InMemoryLocalStore() }
                single<PhotoFiles> { InMemoryPhotoFiles { Clock.System.now() } }
                single<SendLater> { SendLater {} }
            },
        )
    }
        .koin
}
