package com.spiderbiggen.tazza.data.network

import com.spiderbiggen.tazza.domain.models.AuthToken
import com.spiderbiggen.tazza.domain.models.TokenId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class InMemoryTokenStoreTest {
    @Test
    fun `given a login and a logout when observed then the token is there in between`() = runTest {
        val store = InMemoryTokenStore()
        val token = AuthToken(TokenId("t1"), "secret")
        assertNull(store.tokens.first())

        store.save(token)
        assertEquals(token, store.tokens.first())

        store.clear()
        assertNull(store.tokens.first())
    }
}
