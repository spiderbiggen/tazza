package com.spiderbiggen.tazza.data.config

import kotlin.test.Test
import kotlin.test.assertFailsWith

class ApiBaseUrlCheckTest {
    @Test
    fun `given a blank url when checked then it fails`() {
        assertFailsWith<IllegalStateException> { checkApiBaseUrl("  ", allowHttp = true) }
    }

    @Test
    fun `given an http url when checked for release then it fails`() {
        assertFailsWith<IllegalStateException> {
            checkApiBaseUrl("http://tazza.example", allowHttp = false)
        }
    }

    @Test
    fun `given an https url when checked for release then it passes`() {
        checkApiBaseUrl("https://tazza.example", allowHttp = false)
    }

    @Test
    fun `given an http url when checked for debug then it passes`() {
        checkApiBaseUrl("http://10.0.2.2:8080", allowHttp = true)
    }
}
