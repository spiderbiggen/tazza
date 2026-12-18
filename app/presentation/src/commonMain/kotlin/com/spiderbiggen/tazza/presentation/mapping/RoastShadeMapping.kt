package com.spiderbiggen.tazza.presentation.mapping

import com.spiderbiggen.tazza.design.RoastShade
import com.spiderbiggen.tazza.domain.models.RoastLevel

/** The design layer knows no domain types, so screens map a roast level before showing it. */
fun RoastLevel.toRoastShade(): RoastShade =
    when (this) {
        RoastLevel.Light -> RoastShade.Light
        RoastLevel.MediumLight -> RoastShade.MediumLight
        RoastLevel.Medium -> RoastShade.Medium
        RoastLevel.MediumDark -> RoastShade.MediumDark
        RoastLevel.Dark -> RoastShade.Dark
    }
