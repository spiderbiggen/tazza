package com.spiderbiggen.tazza.data.offline

import com.spiderbiggen.tazza.data.dataModule
import com.spiderbiggen.tazza.data.network.InMemoryTokenStore
import com.spiderbiggen.tazza.data.offlineModule
import com.spiderbiggen.tazza.data.platformModule
import com.spiderbiggen.tazza.data.repositories.ApiImageRepository
import com.spiderbiggen.tazza.domain.models.AuthToken
import com.spiderbiggen.tazza.domain.models.TokenId
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.toByteArray
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.time.Clock
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.time.TestTimeSource
import kotlinx.coroutines.CompletableDeferred
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.koin.core.Koin
import org.koin.dsl.koinApplication
import org.koin.dsl.module

internal const val TIMES =
    """"created_at":"2026-12-01T08:00:00Z","updated_at":"2026-12-01T08:00:00Z""""

/** A request that a [FakeServer] got. */
internal data class Sent(val method: HttpMethod, val path: String, val editedAt: String?) {
    override fun toString() = "${method.value} $path"
}

/** Keeps an answer on its way. */
internal class Hold {
    /** Completes once an answer waits. */
    val reached = CompletableDeferred<Unit>()
    private val released = CompletableDeferred<Unit>()

    fun release() = released.complete(Unit)

    suspend fun await() {
        reached.complete(Unit)
        released.await()
    }
}

/** A server that can be unreachable, with an app that keeps its rows on the device. */
internal class FakeServer {
    var isDown = false
    var userId = "u1"

    /** The answers to a GET of these paths are made at once, but wait until they are released. */
    val held = mutableMapOf<String, Hold>()

    /** The paths that give 404. */
    val missing = mutableSetOf<String>()

    /** The rows of the user, or what changed in them, by their name in a sync. */
    var changes = mapOf<String, String>()

    /** What a GET of these paths returns; other lists are empty. */
    val responses = mutableMapOf<String, String>()

    /** The statuses that writes to these paths get, one after the other; others succeed. */
    val refusals = mutableMapOf<String, List<HttpStatusCode>>()
    /** Whether something in front of the server gives the [refusals], with a page of its own. */
    var isRefusedByProxy = false
    var syncStatus = HttpStatusCode.OK

    val sent = mutableListOf<Sent>()
    val cursors = mutableListOf<String?>()

    /** What the PUT requests that succeeded had in them. */
    val bodies = mutableListOf<String>()
    val writes
        get() = sent.filter { it.method in setOf(HttpMethod.Put, HttpMethod.Delete) }

    val tokens = InMemoryTokenStore()
    val store = InMemoryLocalStore()
    val files = InMemoryPhotoFiles { now }
    var scheduled = 0
    var now = Instant.parse("2026-12-24T08:00:00Z")
    private val timeSource = TestTimeSource()
    private val clock =
        object : Clock {
            override fun now() = now
        }

    val koin: Koin = koinApplication {
        modules(
            platformModule(MockEngine { answer(it) }, tokens),
            dataModule("http://api.test"),
            offlineModule("http://api.test"),
            module {
                single<LocalStore> { store }
                single<PhotoFiles> { files }
                single<SendLater> { SendLater { scheduled++ } }
                single { WaitingPhotos(get(), get(), ApiImageRepository(get()), clock) }
                single {
                    val time = SyncTime(clock, timeSource)
                    Synchronizer(get(), get(), get(), get(), time)
                }
            },
        )
    }
        .koin

    suspend fun login(token: String = "t1") = tokens.save(AuthToken(TokenId(token), "secret"))

    /** Lets time pass, so the next read syncs again. */
    fun later() {
        now += 1.minutes
        timeSource += 1.minutes
    }

    private suspend fun MockRequestHandleScope.answer(request: HttpRequestData): HttpResponseData {
        if (isDown) throw IOException("unreachable")
        val path = request.url.encodedPath
        sent += Sent(request.method, path, request.headers["Edited-At"])
        return when {
            path in missing -> json("""{"error":"no"}""", HttpStatusCode.NotFound)
            request.method == HttpMethod.Get -> read(request, path).also { held[path]?.await() }
            else -> write(request, path)
        }
    }

    private fun MockRequestHandleScope.read(request: HttpRequestData, path: String) =
        when (path) {
            "/api/v1/me" -> json("""{"id":"$userId","username":"anna","is_admin":false}""")
            "/api/v1/sync" -> {
                cursors += request.url.parameters["since"]
                json(syncBody(), syncStatus)
            }
            else -> json(responses[path] ?: "[]")
        }

    private suspend fun MockRequestHandleScope.write(
        request: HttpRequestData,
        path: String,
    ): HttpResponseData {
        val refusal = refusals[path]?.firstOrNull()
        return when {
            refusal != null -> {
                refusals[path] = refusals.getValue(path).drop(1)
                if (isRefusedByProxy) respond("<html>no</html>", refusal)
                else json("""{"error":"no"}""", refusal)
            }
            path == "/api/v1/images" ->
                json("""{"id":"photo${sent.size}","width":1,"height":1,"created_by":"u1",$TIMES}""")
            request.method == HttpMethod.Delete -> json("", HttpStatusCode.NoContent)
            else -> json(storedRow(request, path))
        }
    }

    private suspend fun storedRow(request: HttpRequestData, path: String): String {
        val body = request.body.toByteArray().decodeToString()
        bodies += body
        val fields = Json.parseToJsonElement(body)
        if (fields is JsonArray) return body
        val made = """{"id":"${path.substringAfterLast('/')}","created_by":"u1",$TIMES}"""
        return JsonObject(fields.asObject() + Json.parseToJsonElement(made).asObject()).toString()
    }

    private fun syncBody(): String {
        val names =
            "bags brews recipes methods user_grinders grind_references user_brewers beans " +
                "roasters grinders brewers shared_recipes shared_methods deleted"
        val lists = names.split(' ').joinToString { "\"$it\":${changes[it] ?: "[]"}" }
        return """{"cursor":"$now",$lists}"""
    }

    private fun JsonElement.asObject() = this as JsonObject

    private fun MockRequestHandleScope.json(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ) = respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))
}
