package com.spiderbiggen.tazza.data.api

import com.spiderbiggen.tazza.data.api.model.Roaster
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.serialization.json.Json

class GeneratedModelsTest {
    @Test
    fun `given roaster json when decoded then fields and timestamps map to the generated model`() {
        val json =
            """
            {"id":"0190-roaster","name":"Square Mile","country":null,
             "created_at":"2026-01-02T03:04:05Z","updated_at":"2026-01-02T03:04:06Z",
             "created_by":"user"}
            """
                .trimIndent()

        val roaster = Json { ignoreUnknownKeys = true }.decodeFromString<Roaster>(json)

        assertEquals("Square Mile", roaster.name)
        assertNull(roaster.country)
        assertEquals("2026-01-02T03:04:05Z", roaster.createdAt.toString())
    }
}
