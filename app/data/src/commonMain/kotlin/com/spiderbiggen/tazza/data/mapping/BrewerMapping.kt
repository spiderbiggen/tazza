package com.spiderbiggen.tazza.data.mapping

import com.spiderbiggen.tazza.data.api.model.BrewerFields
import com.spiderbiggen.tazza.data.api.model.TempControl as ApiTempControl
import com.spiderbiggen.tazza.data.api.model.UserBrewerFields
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.TempControl
import com.spiderbiggen.tazza.domain.models.UserBrewer
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserId

private typealias ApiMethodCategory = com.spiderbiggen.tazza.data.api.model.MethodCategory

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
        notes = notes,
        createdBy = createdBy?.let(::UserId),
    )

internal fun BrewerModel.toApiFields() =
    BrewerFields(
        brand = brand,
        name = name,
        category = category.toApi(),
        tempControl =
            when (tempControl) {
                TempControl.None -> ApiTempControl.none
                TempControl.Fixed -> ApiTempControl.fixed
                TempControl.Adjustable -> ApiTempControl.adjustable
            },
        aliases = aliases,
        notes = notes,
    )

internal fun MethodCategory.toApi() =
    when (this) {
        MethodCategory.Espresso -> ApiMethodCategory.espresso
        MethodCategory.Filter -> ApiMethodCategory.filter
        MethodCategory.Immersion -> ApiMethodCategory.immersion
        MethodCategory.Other -> ApiMethodCategory.other
    }

internal fun ApiUserBrewer.toDomain() =
    UserBrewer(
        id = UserBrewerId(id),
        modelId = BrewerModelId(brewerId),
        nickname = nickname,
        notes = notes,
    )

internal fun UserBrewer.toApiFields() =
    UserBrewerFields(brewerId = modelId.value, nickname = nickname, notes = notes)
