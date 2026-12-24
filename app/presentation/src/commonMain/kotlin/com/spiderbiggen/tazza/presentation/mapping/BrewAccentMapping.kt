package com.spiderbiggen.tazza.presentation.mapping

import com.spiderbiggen.tazza.design.BrewAccent
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId

private val FRENCH_PRESS = MethodId("019b4300-0000-7000-8000-000000000004")

/** The accent of a method. The built-in French press has its own among the immersion methods. */
internal fun Method.toBrewAccent(): BrewAccent =
    when (category) {
        MethodCategory.Espresso -> BrewAccent.Orange
        MethodCategory.Filter -> BrewAccent.Amber
        MethodCategory.Immersion -> if (id == FRENCH_PRESS) BrewAccent.Sage else BrewAccent.Rose
        MethodCategory.Other -> BrewAccent.Sage
    }
