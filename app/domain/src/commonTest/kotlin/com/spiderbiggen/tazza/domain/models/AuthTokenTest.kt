package com.spiderbiggen.tazza.domain.models

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AuthTokenTest {
    @Test
    fun `given a token when printed then the secret is not shown`() {
        val text = AuthToken(TokenId("t1"), "s3cret-value").toString()

        assertFalse("s3cret-value" in text)
        assertTrue("t1" in text)
    }
}
