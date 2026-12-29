package com.spiderbiggen.tazza.data.repositories

import com.spiderbiggen.tazza.data.network.InMemoryTokenStore
import com.spiderbiggen.tazza.data.testKoin
import com.spiderbiggen.tazza.domain.models.AuthToken
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.TokenId
import com.spiderbiggen.tazza.domain.models.User
import com.spiderbiggen.tazza.domain.models.UserId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class AuthRepositoryTest {
    private val requests = mutableListOf<HttpRequestData>()
    private val store = InMemoryTokenStore()

    private fun koin(handler: MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        testKoin(
            MockEngine { request ->
                requests += request
                handler(request)
            },
            module {
                single<TokenStore> { store }
                single<AuthRepository> { ApiAuthRepository(get(), get()) }
            },
        )

    private fun MockRequestHandleScope.json(
        body: String,
        status: HttpStatusCode = HttpStatusCode.OK,
    ) = respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

    private val issued = """{"id":"t1","device_name":"Pixel","token":"s3cret-token"}"""

    @Test
    fun `given too many attempts when logging in then that is the error`() = runTest {
        val koin = koin { json("{}", HttpStatusCode.TooManyRequests) }

        val result = koin.get<AuthRepository>().login("user", "pw", "Pixel")

        assertEquals(DomainError.TooManyRequests, result.leftOrNull())
        assertNull(store.get())
    }

    @Test
    fun `given valid credentials when logging in then the token is stored and the next request carries it`() =
        runTest {
            val koin = koin { request ->
                if (request.method == HttpMethod.Post) json(issued, HttpStatusCode.Created)
                else json("[]")
            }

            val result = koin.get<AuthRepository>().login("user", "pw", "Pixel")
            koin.get<Refresher>().refresh(setOf(DataPart.Roasters))

            assertTrue(result.isRight())
            assertEquals(AuthToken(TokenId("t1"), "s3cret-token"), store.get())
            assertEquals("Bearer s3cret-token", requests.last().headers[HttpHeaders.Authorization])
            assertEquals("/api/v1/auth/tokens", requests.first().url.encodedPath)
        }

    @Test
    fun `given a wrong password when logging in then Unauthorized is returned and nothing is stored`() =
        runTest {
            val koin = koin { json("""{"error":"bad"}""", HttpStatusCode.Unauthorized) }

            val result = koin.get<AuthRepository>().login("user", "wrong", "Pixel")

            assertEquals(DomainError.Unauthorized, result.leftOrNull())
            assertNull(store.get())
        }

    @Test
    fun `given no token when reading the catalog then the request has no Authorization header`() =
        runTest {
            val koin = koin { json("[]") }

            koin.get<Refresher>().refresh(setOf(DataPart.Roasters))

            assertNull(requests.single().headers[HttpHeaders.Authorization])
        }

    @Test
    fun `given a malformed token response when logging in then Unexpected is returned without the token`() =
        runTest {
            // The id is an object, so decoding fails with the token in the input.
            val koin = koin {
                json(
                    """{"id":{"nested":1},"device_name":"Pixel","token":"s3cret-token"}""",
                    HttpStatusCode.Created,
                )
            }

            val error = koin.get<AuthRepository>().login("user", "pw", "Pixel").leftOrNull()

            val unexpected = assertIs<DomainError.Unexpected>(error)
            var cause: Throwable? = unexpected.cause
            while (cause != null) {
                assertFalse("s3cret-token" in cause.message.orEmpty())
                cause = cause.cause
            }
            assertNull(store.get())
        }

    @Test
    fun `given a stored token when logging out then it is revoked with the bearer header and cleared`() =
        runTest {
            store.save(AuthToken(TokenId("t1"), "s3cret-token"))
            val koin = koin { json("", HttpStatusCode.NoContent) }

            val result = koin.get<AuthRepository>().logout()

            assertTrue(result.isRight())
            val request = requests.single()
            assertEquals(HttpMethod.Delete, request.method)
            assertEquals("/api/v1/auth/tokens/t1", request.url.encodedPath)
            assertEquals("Bearer s3cret-token", request.headers[HttpHeaders.Authorization])
            assertNull(store.get())
        }

    @Test
    fun `given the server is down when logging out then the token is still cleared and the error returned`() =
        runTest {
            store.save(AuthToken(TokenId("t1"), "s3cret-token"))
            val koin = koin { json("", HttpStatusCode.InternalServerError) }

            val result = koin.get<AuthRepository>().logout()

            assertEquals(DomainError.Unavailable(), result.leftOrNull())
            assertNull(store.get())
        }

    @Test
    fun `given a token the server no longer knows when logging out then it counts as revoked`() =
        runTest {
            for (status in listOf(HttpStatusCode.Unauthorized, HttpStatusCode.NotFound)) {
                store.save(AuthToken(TokenId("t1"), "s3cret-token"))
                val koin = koin { json("""{"error":"gone"}""", status) }

                val result = koin.get<AuthRepository>().logout()

                assertTrue(result.isRight(), "status $status")
                assertNull(store.get())
            }
        }

    @Test
    fun `given no token when logging out then nothing is sent`() = runTest {
        val koin = koin { json("") }

        val result = koin.get<AuthRepository>().logout()

        assertTrue(result.isRight())
        assertTrue(requests.isEmpty())
    }

    @Test
    fun `given a stored token when asking if logged in then it is true until logout`() = runTest {
        val koin = koin { json("", HttpStatusCode.NoContent) }
        val auth = koin.get<AuthRepository>()
        assertFalse(auth.isLoggedIn())

        store.save(AuthToken(TokenId("t1"), "s3cret-token"))
        assertTrue(auth.isLoggedIn())

        auth.logout()
        assertFalse(auth.isLoggedIn())
    }

    @Test
    fun `given a wrong and a right password when logging in then only the success is announced`() =
        runTest(UnconfinedTestDispatcher()) {
            var status = HttpStatusCode.Unauthorized
            val auth = koin { json(issued, status) }.get<AuthRepository>()
            var logins = 0
            backgroundScope.launch { auth.logins.collect { logins++ } }

            auth.login("user", "wrong", "Pixel")
            assertEquals(0, logins)
            status = HttpStatusCode.Created
            auth.login("user", "pw", "Pixel")

            assertEquals(1, logins)
        }

    @Test
    fun `given a login when the user is read then who it is and their role are returned`() =
        runTest {
            val koin = koin { json("""{"id":"u1","username":"barista","is_admin":true}""") }

            val user = koin.get<AuthRepository>().getUser()

            assertEquals(User(UserId("u1"), "barista", isAdmin = true), user.getOrNull())
            assertEquals("/api/v1/me", requests.single().url.encodedPath)
        }
}
