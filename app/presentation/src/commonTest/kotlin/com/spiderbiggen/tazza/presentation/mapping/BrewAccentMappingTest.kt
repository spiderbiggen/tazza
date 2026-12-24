package com.spiderbiggen.tazza.presentation.mapping

import com.spiderbiggen.tazza.design.BrewAccent
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import kotlin.test.Test
import kotlin.test.assertEquals

class BrewAccentMappingTest {
    @Test
    fun `given the built-in methods when mapped then each has its own accent`() {
        val methods =
            listOf(
                MethodCategory.Espresso,
                MethodCategory.Filter,
                MethodCategory.Immersion,
                MethodCategory.Immersion,
            )
        val accents = methods.mapIndexed { index, category ->
            val id = MethodId("019b4300-0000-7000-8000-00000000000${index + 1}")
            Method(id, "Method", category).toBrewAccent()
        }

        assertEquals(
            listOf(BrewAccent.Orange, BrewAccent.Amber, BrewAccent.Rose, BrewAccent.Sage),
            accents,
        )
        val own = Method(MethodId("own"), "Moka pot", MethodCategory.Other)
        assertEquals(BrewAccent.Sage, own.toBrewAccent())
    }
}
