package com.spiderbiggen.tazza.data.mapping

import com.spiderbiggen.tazza.data.api.model.GrinderFields
import com.spiderbiggen.tazza.data.api.model.SettingType
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.GrinderScale
import com.spiderbiggen.tazza.domain.models.UserId

private typealias ApiGrinder = com.spiderbiggen.tazza.data.api.model.Grinder

private typealias ApiDialRange = com.spiderbiggen.tazza.data.api.model.DialRange

private typealias ApiFinerIs = com.spiderbiggen.tazza.data.api.model.FinerIs

internal fun ApiGrinder.toDomain() =
    GrinderModel(
        id = GrinderModelId(id),
        brand = brand,
        name = name,
        finerIs =
            when (finerIs) {
                ApiFinerIs.lower -> FinerIs.Lower
                ApiFinerIs.higher -> FinerIs.Higher
            },
        main = main.toDomain(),
        fine = fine?.toDomain(),
        aliases = aliases.orEmpty(),
        scale =
            when (settingType) {
                SettingType.single -> GrinderScale.Single
                SettingType.clicks -> GrinderScale.Clicks
                SettingType.coarse_fine -> GrinderScale.CoarseFine
            },
        burrTag = burrTag,
        createdBy = createdBy?.let(::UserId),
    )

internal fun GrinderModel.toApiFields() =
    GrinderFields(
        brand = brand,
        name = name,
        finerIs =
            when (finerIs) {
                FinerIs.Lower -> ApiFinerIs.lower
                FinerIs.Higher -> ApiFinerIs.higher
            },
        main = main.toApi(),
        fine = fine?.toApi(),
        aliases = aliases,
        settingType =
            when (scale) {
                GrinderScale.Single -> SettingType.single
                GrinderScale.Clicks -> SettingType.clicks
                GrinderScale.CoarseFine -> SettingType.coarse_fine
            },
        burrTag = burrTag,
    )

private fun ApiDialRange.toDomain() = DialRange(min = min, max = max, step = step)

private fun DialRange.toApi() = ApiDialRange(min = min, max = max, step = step)
