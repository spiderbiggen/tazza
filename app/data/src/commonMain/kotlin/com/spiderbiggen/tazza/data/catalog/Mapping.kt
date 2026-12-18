package com.spiderbiggen.tazza.data.catalog

import com.spiderbiggen.tazza.data.api.model.Bean as ApiBean
import com.spiderbiggen.tazza.data.api.model.FlavorTag as ApiFlavorTag
import com.spiderbiggen.tazza.data.api.model.Roaster as ApiRoaster
import com.spiderbiggen.tazza.domain.RoastLevel
import com.spiderbiggen.tazza.domain.catalog.Bean
import com.spiderbiggen.tazza.domain.catalog.BeanId
import com.spiderbiggen.tazza.domain.catalog.FlavorTag
import com.spiderbiggen.tazza.domain.catalog.FlavorTagId
import com.spiderbiggen.tazza.domain.catalog.Roaster
import com.spiderbiggen.tazza.domain.catalog.RoasterId

internal fun ApiRoaster.toDomain() =
    Roaster(id = RoasterId(id), name = name, country = country, website = website)

internal fun ApiBean.toDomain() =
    Bean(
        id = BeanId(id),
        roasterId = roasterId?.let(::RoasterId),
        name = name,
        originCountry = originCountry,
        process = process,
        variety = variety,
        roastLevel = roastLevel?.let(::parseRoastLevel),
        flavorNotes = flavorNotes.orEmpty(),
        flavorTags = flavorTags.orEmpty().map(::FlavorTagId),
        isBlend = isBlend,
        barcode = barcode,
    )

internal fun ApiFlavorTag.toDomain() = FlavorTag(id = FlavorTagId(id), name = name)

/** The API stores the roast level as free text; the app reads and writes it as snake_case. */
internal fun RoastLevel.toApiValue(): String =
    when (this) {
        RoastLevel.Light -> "light"
        RoastLevel.MediumLight -> "medium_light"
        RoastLevel.Medium -> "medium"
        RoastLevel.MediumDark -> "medium_dark"
        RoastLevel.Dark -> "dark"
    }

/** Tolerant of case, spaces and hyphens; returns null for anything that is not a known level. */
internal fun parseRoastLevel(value: String): RoastLevel? {
    val normalised = value.trim().lowercase().replace('-', '_').replace(' ', '_')
    return RoastLevel.entries.firstOrNull { it.toApiValue() == normalised }
}
