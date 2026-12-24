package com.spiderbiggen.tazza.presentation.beans

import com.spiderbiggen.tazza.domain.models.Origin
import com.spiderbiggen.tazza.presentation.preview.sampleOrigins
import kotlin.test.Test
import kotlin.test.assertEquals

class OriginSuggestionsTest {
    private fun suggestions(typed: String, origins: List<Origin> = sampleOrigins) =
        BeanForm(origin = typed).originSuggestions(origins).map { it.fullName }

    @Test
    fun `given a typed text when matched then countries and regions are suggested`() {
        val narino = listOf("Nariño, Colombia")
        val expected =
            mapOf(
                "yirga" to listOf("Yirgacheffe, Ethiopia"),
                "colo" to listOf("Colombia") + narino,
                "narino" to narino,
                " NARIÑO, colombia" to narino,
                "ethiopia" to emptyList(),
                "Yemen" to emptyList(),
                "  " to emptyList(),
            )
        assertEquals(expected, expected.mapValues { (typed, _) -> suggestions(typed) })
    }

    @Test
    fun `given many matches when matched then a few are suggested`() {
        val origins = List(9) { Origin("Mexico", "Region $it") }
        assertEquals(5, suggestions("region", origins).size)
    }
}
