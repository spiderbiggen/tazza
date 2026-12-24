package com.spiderbiggen.tazza.presentation.home

import androidx.compose.runtime.Composable
import com.spiderbiggen.tazza.domain.models.BrewRating
import com.spiderbiggen.tazza.domain.usecases.GrindSource
import com.spiderbiggen.tazza.domain.usecases.StartingGrind
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.home_grind_at_end
import com.spiderbiggen.tazza.presentation.resources.home_grind_coarser
import com.spiderbiggen.tazza.presentation.resources.home_grind_finer
import com.spiderbiggen.tazza.presentation.resources.home_grind_range
import com.spiderbiggen.tazza.presentation.resources.home_grind_reference
import com.spiderbiggen.tazza.presentation.resources.home_grind_same
import org.jetbrains.compose.resources.stringResource

/** Where the setting comes from, for example "Finer, because the last brew was sour". */
@Composable
internal fun StartingGrind.reason(): String {
    val nudge = nudge
    return stringResource(
        when {
            source == GrindSource.Reference -> Res.string.home_grind_reference
            source == GrindSource.RecipeRange -> Res.string.home_grind_range
            nudge == null || nudge.rating == BrewRating.Balanced -> Res.string.home_grind_same
            nudge.isAtEnd -> Res.string.home_grind_at_end
            nudge.rating == BrewRating.Sour -> Res.string.home_grind_finer
            else -> Res.string.home_grind_coarser
        }
    )
}
