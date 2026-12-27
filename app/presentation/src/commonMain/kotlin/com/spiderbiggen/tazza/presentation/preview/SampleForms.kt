package com.spiderbiggen.tazza.presentation.preview

import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.FlavorTagId
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.Origin
import com.spiderbiggen.tazza.domain.models.RoastLevel
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.presentation.beans.BeanForm
import com.spiderbiggen.tazza.presentation.beans.RoasterChoice
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf

internal val kiln = Roaster(RoasterId("kiln"), "Kiln & Co", "Netherlands", null)

internal val kilnRoaster = Roaster(RoasterId("kiln"), "Kiln & Co", null, null)

internal val sampleRoasters =
    persistentListOf(kilnRoaster, Roaster(RoasterId("nordlys"), "Nordlys Roasters", null, null))

internal val sampleOrigins =
    persistentListOf(
        Origin("Colombia", null),
        Origin("Colombia", "Nariño"),
        Origin("Ethiopia", null),
        Origin("Ethiopia", "Yirgacheffe"),
    )

internal val sampleFlavorTags =
    persistentListOf(
        FlavorTag(FlavorTagId("fruity"), "Fruity"),
        FlavorTag(FlavorTagId("floral"), "Floral"),
    )

/** A bean form with every field filled in, and an existing roaster. */
internal val sampleBeanForm =
    BeanForm(
        name = "Pink Bourbon",
        roaster = kilnRoaster.name,
        lastChoice = RoasterChoice(kilnRoaster.name, kilnRoaster.id),
        origin = "Colombia",
        process = "Washed",
        variety = "Bourbon",
        roastLevel = RoastLevel.MediumLight,
        flavorTags = persistentSetOf(FlavorTagId("fruity")),
        flavorNotes = "Red apple, Caramel",
    )

/** A grinder model that is sold under two brands. */
internal val aliasedModel =
    GrinderModel(
        id = GrinderModelId("smart"),
        brand = "Sage",
        name = "the Smart Grinder Pro",
        finerIs = FinerIs.Lower,
        main = DialRange(1.0, 60.0, 1.0),
        fine = null,
        aliases = listOf("Breville the Smart Grinder Pro"),
    )

internal val sampleModels =
    persistentListOf(
        aliasedModel,
        aliasedModel.copy(
            id = GrinderModelId("dials"),
            brand = "Two",
            name = "Dials",
            aliases = emptyList(),
        ),
    )
