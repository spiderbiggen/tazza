package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import com.spiderbiggen.tazza.domain.repositories.MethodRepository
import com.spiderbiggen.tazza.domain.repositories.RecipeRepository

/** The repositories with what the user brews. */
class Brewing(
    val bags: BagRepository,
    val brews: BrewRepository,
    val methods: MethodRepository,
    val recipes: RecipeRepository,
)
