package com.spiderbiggen.tazza.data.repositories

import com.spiderbiggen.tazza.data.browserModule
import com.spiderbiggen.tazza.data.dataModule
import com.spiderbiggen.tazza.domain.models.AuthToken
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.TokenId
import com.spiderbiggen.tazza.domain.models.User
import com.spiderbiggen.tazza.domain.models.UserId
import com.spiderbiggen.tazza.domain.repositories.AuthRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.repositories.TokenStore
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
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
import kotlinx.io.IOException
import org.koin.dsl.koinApplication
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class BrowserAuthRepositoryTest {
    private val requests = mutableListOf<HttpRequestData>()
    private var body = ""
    /** Null when the server cannot be reached. */
    private var status: HttpStatusCode? = HttpStatusCode.NoContent

    private val engine = MockEngine { request ->
        requests += request
        respond(
            body,
            status ?: throw IOException("away"),
            headersOf(HttpHeaders.ContentType, "application/json"),
        )
    }

    private val koin = koinApplication {
        modules(
            module { single<HttpClientEngine> { engine } },
            dataModule("http://api.test"),
            browserModule("http://api.test"),
        )
    }
        .koin
    private val auth = koin.get<AuthRepository>()

    @Test
    fun `given a page that was just loaded when the cookie is still valid then it is logged in`() =
        runTest {
            status = HttpStatusCode.OK
            body = """{"id":"u1","username":"stefan","is_admin":true}"""

            assertTrue(auth.isLoggedIn(), "only the server can tell")
            val user = auth.getUser().getOrNull()

            assertEquals(User(UserId("u1"), "stefan", isAdmin = true), user)
            assertTrue(auth.isLoggedIn())
            assertFalse(HttpHeaders.Authorization in requests.single().headers)
        }

    @Test
    fun `given no login when asking for the user then it is logged out`() = runTest {
        status = HttpStatusCode.Unauthorized
        body = "{}"

        assertEquals(DomainError.Unauthorized, auth.getUser().leftOrNull())

        assertFalse(auth.isLoggedIn())
    }

    @Test
    fun `given a server that is away when asking for the user then the login may still be there`() =
        runTest {
            status = null

            assertIs<DomainError.Unavailable>(auth.getUser().leftOrNull())

            assertTrue(auth.isLoggedIn())
        }

    @Test
    fun `given a wrong and a right password when logging in then only the success is announced`() =
        runTest(UnconfinedTestDispatcher()) {
            var logins = 0
            backgroundScope.launch { auth.logins.collect { logins++ } }
            status = HttpStatusCode.Unauthorized
            auth.getUser()

            assertEquals(DomainError.Unauthorized, auth.login("a", "no", "Admin").leftOrNull())
            assertEquals(0, logins)
            assertFalse(auth.isLoggedIn())
            status = HttpStatusCode.NoContent
            assertTrue(auth.login("a", "pw", "Admin").isRight())

            assertEquals(1, logins)
            assertTrue(auth.isLoggedIn())
            assertEquals("/api/v1/auth/session", requests.last().url.encodedPath)
            assertEquals(HttpMethod.Post, requests.last().method)
        }

    @Test
    fun `given a login when logging out then only the server can end it`() = runTest {
        status = null
        assertIs<DomainError.Unavailable>(auth.logout().leftOrNull())
        assertTrue(auth.isLoggedIn())

        status = HttpStatusCode.NoContent
        assertTrue(auth.logout().isRight())

        assertFalse(auth.isLoggedIn())
        assertEquals("/api/v1/auth/session", requests.last().url.encodedPath)
        assertEquals(HttpMethod.Delete, requests.last().method)
    }

    @Test
    fun `given a login when requests are made then they have no token`() = runTest {
        assertTrue(auth.login("a", "pw", "Admin").isRight())
        // Nothing does this in a browser, and it must not matter when something does.
        koin.get<TokenStore>().save(AuthToken(TokenId("t1"), "secret"))

        auth.getUser()
        koin.get<Refresher>().refresh(setOf(DataPart.Beans))

        assertEquals(3, requests.size)
        assertTrue(requests.none { HttpHeaders.Authorization in it.headers })
        assertNull(koin.get<TokenStore>().get())
    }
}
