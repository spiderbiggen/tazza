package com.spiderbiggen.tazza.data.mapping

import com.spiderbiggen.tazza.data.api.model.Bean as ApiBean
import com.spiderbiggen.tazza.data.api.model.BeanFields
import com.spiderbiggen.tazza.data.api.model.FlavorTag as ApiFlavorTag
import com.spiderbiggen.tazza.data.api.model.Roaster as ApiRoaster
import com.spiderbiggen.tazza.data.api.model.RoasterFields
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.FlavorTagId
import com.spiderbiggen.tazza.domain.models.ImageId
import com.spiderbiggen.tazza.domain.models.RoastLevel
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.models.UserId

internal fun ApiRoaster.toDomain() =
    Roaster(
        id = RoasterId(id),
        name = name,
        country = country,
        website = website,
        createdBy = UserId(createdBy),
        logo = logoImageId?.let(::ImageId),
    )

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
        otherRoastLevel = roastLevel?.takeIf { parseRoastLevel(it) == null },
        createdBy = UserId(createdBy),
        photo = imageId?.let(::ImageId),
    )

internal fun Roaster.toApiFields() =
    RoasterFields(
        name = name,
        country = country,
        website = website,
        logoImageId = logo?.value,
    )

internal fun Bean.toApiFields() =
    BeanFields(
        name = name,
        barcode = barcode,
        flavorNotes = flavorNotes,
        flavorTags = flavorTags.map { it.value },
        imageId = photo?.value,
        isBlend = isBlend,
        originCountry = originCountry,
        process = process,
        roastLevel = roastLevel?.toApiValue() ?: otherRoastLevel,
        roasterId = roasterId?.value,
        variety = variety,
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
