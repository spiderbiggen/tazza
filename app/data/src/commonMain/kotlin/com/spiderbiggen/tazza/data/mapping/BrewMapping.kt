package com.spiderbiggen.tazza.data.mapping

import com.spiderbiggen.tazza.data.api.model.BrewFields
import com.spiderbiggen.tazza.data.api.model.FinerIs as ApiFinerIs
import com.spiderbiggen.tazza.data.api.model.MethodCategory as ApiMethodCategory
import com.spiderbiggen.tazza.data.api.model.Rating as ApiRating
import com.spiderbiggen.tazza.data.api.model.UserGrinderFields
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewRating
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.FinerIs
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodCategory
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.UserBrewerId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId

private typealias ApiBrew = com.spiderbiggen.tazza.data.api.model.Brew

private typealias ApiDialRange = com.spiderbiggen.tazza.data.api.model.DialRange

private typealias ApiGrindSetting = com.spiderbiggen.tazza.data.api.model.GrindSetting

private typealias ApiGrinder = com.spiderbiggen.tazza.data.api.model.Grinder

private typealias ApiMethod = com.spiderbiggen.tazza.data.api.model.Method

private typealias ApiUserGrinder = com.spiderbiggen.tazza.data.api.model.UserGrinder

internal fun ApiMethod.toDomain() =
    Method(
        id = MethodId(id),
        name = name,
        category = category.toDomain(),
    )

internal fun ApiMethodCategory.toDomain() =
    when (this) {
        ApiMethodCategory.espresso -> MethodCategory.Espresso
        ApiMethodCategory.filter -> MethodCategory.Filter
        ApiMethodCategory.immersion -> MethodCategory.Immersion
        ApiMethodCategory.other -> MethodCategory.Other
    }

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
    )

private fun ApiDialRange.toDomain() = DialRange(min = min, max = max, step = step)

internal fun ApiUserGrinder.toDomain() =
    UserGrinder(
        id = UserGrinderId(id),
        modelId = GrinderModelId(grinderId),
        nickname = nickname,
        calibratedAt = calibratedAt,
        notes = notes,
    )

internal fun UserGrinder.toApiFields() =
    UserGrinderFields(
        grinderId = modelId.value,
        calibratedAt = calibratedAt,
        nickname = nickname,
        notes = notes,
    )

internal fun ApiBrew.toDomain() =
    Brew(
        id = BrewId(id),
        brewedAt = brewedAt,
        beanId = BeanId(beanId),
        grinderId = UserGrinderId(userGrinderId),
        methodId = MethodId(methodId),
        grind = GrindSetting(main = grind.main, fine = grind.fine),
        doseG = doseG,
        yieldG = yieldG,
        timeS = timeS,
        rating =
            when (rating) {
                ApiRating.sour -> BrewRating.Sour
                ApiRating.balanced -> BrewRating.Balanced
                ApiRating.bitter -> BrewRating.Bitter
                null -> null
            },
        score = score,
        tasteTags = tasteTags.orEmpty(),
        notes = notes,
        bagId = bagId?.let(::BagId),
        waterG = waterG,
        waterTempC = waterTempC,
        brewerId = userBrewerId?.let(::UserBrewerId),
        recipeId = recipeId?.let(::RecipeId),
    )

internal fun Brew.toApiFields() =
    BrewFields(
        beanId = beanId.value,
        brewedAt = brewedAt,
        doseG = doseG,
        grind = ApiGrindSetting(main = grind.main, fine = grind.fine),
        methodId = methodId.value,
        userGrinderId = grinderId.value,
        bagId = bagId?.value,
        notes = notes,
        rating =
            when (rating) {
                BrewRating.Sour -> ApiRating.sour
                BrewRating.Balanced -> ApiRating.balanced
                BrewRating.Bitter -> ApiRating.bitter
                null -> null
            },
        score = score,
        tasteTags = tasteTags,
        timeS = timeS,
        yieldG = yieldG,
        recipeId = recipeId?.value,
        userBrewerId = brewerId?.value,
        waterG = waterG,
        waterTempC = waterTempC,
    )
