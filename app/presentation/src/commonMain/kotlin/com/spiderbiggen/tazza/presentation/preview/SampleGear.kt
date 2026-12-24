package com.spiderbiggen.tazza.presentation.preview

import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.usecases.Gear
import com.spiderbiggen.tazza.domain.usecases.OwnBrewer
import com.spiderbiggen.tazza.domain.usecases.OwnGrinder
import com.spiderbiggen.tazza.presentation.gear.GearModel
import com.spiderbiggen.tazza.presentation.gear.OwnGear
import kotlin.time.Instant
import kotlinx.collections.immutable.persistentListOf

internal val bambinoPlus =
    BrewerModel(
        id = BrewerModelId("bambino"),
        brand = "Sage",
        name = "the Bambino Plus",
        category = MethodCategory.Espresso,
        tempControl = TempControl.None,
        aliases = listOf("Breville the Bambino Plus"),
    )

internal val ownBambino = OwnBrewer(UserBrewer(UserBrewerId("mine"), bambinoPlus.id), bambinoPlus)

/** A pour-over brewer that the user chooses the temperature for. */
internal val kettle: OwnBrewer = run {
    val model =
        BrewerModel(
            BrewerModelId("v60"),
            "Hario",
            "V60 02",
            MethodCategory.Filter,
            TempControl.Adjustable,
        )
    OwnBrewer(UserBrewer(UserBrewerId("dripper"), model.id), model)
}

/** A named grinder with one dial, one with two dials, and a brewer without a nickname. */
internal val sampleGear =
    Gear(
        grinders =
            listOf(
                OwnGrinder(
                    UserGrinder(UserGrinderId("kitchen"), aliasedModel.id, "Kitchen", null),
                    aliasedModel,
                ),
                OwnGrinder(
                    UserGrinder(UserGrinderId("two"), GrinderModelId("dials"), null, null),
                    aliasedModel.copy(
                        id = GrinderModelId("dials"),
                        brand = "Two",
                        name = "Dials",
                        fine = DialRange(0.0, 9.0, 0.5),
                    ),
                ),
            ),
        brewers = listOf(ownBambino),
    )

internal val sampleGearModels =
    persistentListOf(
        GearModel(aliasedModel.id.value, aliasedModel.fullName, aliasedModel.aliases),
        GearModel("dials", "Two Dials"),
    )

/** The kitchen grinder as it is stored, with every field. */
internal val storedGrinder =
    OwnGear(
        id = "kitchen",
        modelId = aliasedModel.id.value,
        nickname = "Kitchen",
        notes = "Upper burr at 6",
        calibratedAt = Instant.parse("2026-12-02T08:00:00Z"),
    )
