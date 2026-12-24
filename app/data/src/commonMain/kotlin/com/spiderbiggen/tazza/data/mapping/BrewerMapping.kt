package com.spiderbiggen.tazza.data.mapping

import com.spiderbiggen.tazza.data.api.model.TempControl as ApiTempControl
import com.spiderbiggen.tazza.data.api.model.UserBrewerFields
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId

private typealias ApiBrewer = com.spiderbiggen.tazza.data.api.model.Brewer

private typealias ApiUserBrewer = com.spiderbiggen.tazza.data.api.model.UserBrewer

internal fun ApiBrewer.toDomain() =
    BrewerModel(
        id = BrewerModelId(id),
        brand = brand,
        name = name,
        category = category.toDomain(),
        tempControl =
            when (tempControl) {
                ApiTempControl.none -> TempControl.None
                ApiTempControl.fixed -> TempControl.Fixed
                ApiTempControl.adjustable -> TempControl.Adjustable
            },
        aliases = aliases.orEmpty(),
    )

internal fun ApiUserBrewer.toDomain() =
    UserBrewer(
        id = UserBrewerId(id),
        modelId = BrewerModelId(brewerId),
        nickname = nickname,
        notes = notes,
    )

internal fun UserBrewer.toApiFields() =
    UserBrewerFields(brewerId = modelId.value, nickname = nickname, notes = notes)
