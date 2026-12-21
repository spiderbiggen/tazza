package com.spiderbiggen.tazza.presentation.beans

import androidx.compose.runtime.Composable
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.RoastLevel
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.origin_blend
import com.spiderbiggen.tazza.presentation.resources.roast_dark
import com.spiderbiggen.tazza.presentation.resources.roast_light
import com.spiderbiggen.tazza.presentation.resources.roast_medium
import com.spiderbiggen.tazza.presentation.resources.roast_medium_dark
import com.spiderbiggen.tazza.presentation.resources.roast_medium_light
import org.jetbrains.compose.resources.stringResource

/** "Blend" for a blend, even when it has a country, and otherwise the country if there is one. */
@Composable
internal fun Bean.originText(): String? =
    if (isBlend) stringResource(Res.string.origin_blend) else originCountry

/** Name of the roast level, for example "Medium-light". */
@Composable
internal fun RoastLevel.label(): String =
    stringResource(
        when (this) {
            RoastLevel.Light -> Res.string.roast_light
            RoastLevel.MediumLight -> Res.string.roast_medium_light
            RoastLevel.Medium -> Res.string.roast_medium
            RoastLevel.MediumDark -> Res.string.roast_medium_dark
            RoastLevel.Dark -> Res.string.roast_dark
        }
    )
