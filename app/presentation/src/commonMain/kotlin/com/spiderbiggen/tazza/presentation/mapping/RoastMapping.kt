package com.spiderbiggen.tazza.presentation.mapping

import com.spiderbiggen.tazza.design.RoastTone
import com.spiderbiggen.tazza.domain.models.RoastLevel

/** The design layer knows no domain types, so screens map a roast level before showing it. */
fun RoastLevel.toRoastTone(): RoastTone =
    when (this) {
        RoastLevel.Light -> RoastTone.Light
        RoastLevel.MediumLight -> RoastTone.MediumLight
        RoastLevel.Medium -> RoastTone.Medium
        RoastLevel.MediumDark -> RoastTone.MediumDark
        RoastLevel.Dark -> RoastTone.Dark
    }
