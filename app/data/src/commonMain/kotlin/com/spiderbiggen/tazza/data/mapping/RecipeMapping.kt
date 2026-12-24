package com.spiderbiggen.tazza.data.mapping

import com.spiderbiggen.tazza.data.api.model.BeanOffset
import com.spiderbiggen.tazza.data.api.model.RecipeFields
import com.spiderbiggen.tazza.data.api.model.RestWindow
import com.spiderbiggen.tazza.data.api.model.StepType as ApiStepType
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.GrindRange
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.Recipe
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.RecipeStep
import com.spiderbiggen.tazza.domain.models.StepType

private typealias ApiGrindReference = com.spiderbiggen.tazza.data.api.model.GrindReference

private typealias ApiGrindRange = com.spiderbiggen.tazza.data.api.model.GrindRange

private typealias ApiRecipe = com.spiderbiggen.tazza.data.api.model.Recipe

private typealias ApiRecipeStep = com.spiderbiggen.tazza.data.api.model.RecipeStep

internal fun ApiRecipe.toDomain() =
    Recipe(
        id = RecipeId(id),
        name = name,
        methodId = MethodId(methodId),
        doseG = doseG,
        targetG = targetG,
        updatedAt = updatedAt,
        isBuiltIn = isBuiltin,
        beanId = beanId?.let(::BeanId),
        brewerId = brewerId?.let(::BrewerModelId),
        waterTempC = waterTempC,
        tempNote = tempNote,
        timeS = timeS,
        restDays = rest?.let { it.fromDay..it.toDay },
        steps = steps.orEmpty().map { it.toDomain() },
        grindRanges =
            grindRanges.orEmpty().map { GrindRange(GrinderModelId(it.grinderId), it.min, it.max) },
        notes = notes,
        isPublic = isPublic,
    )

internal fun Recipe.toApiFields() =
    RecipeFields(
        doseG = doseG,
        methodId = methodId.value,
        name = name,
        targetG = targetG,
        beanId = beanId?.value,
        brewerId = brewerId?.value,
        grindRanges = grindRanges.map { ApiGrindRange(it.grinderId.value, it.max, it.min) },
        isPublic = isPublic,
        notes = notes,
        rest = restDays?.let { RestWindow(it.first, it.last) },
        steps = steps.map { ApiRecipeStep(it.atS, it.type.toApi(), it.note, it.toG) },
        tempNote = tempNote,
        timeS = timeS,
        waterTempC = waterTempC,
    )

private fun ApiRecipeStep.toDomain() =
    RecipeStep(type = type.toDomain(), atS = atS, toG = toG, note = note)

private fun ApiStepType.toDomain() =
    when (this) {
        ApiStepType.bloom -> StepType.Bloom
        ApiStepType.pour -> StepType.Pour
        ApiStepType.wait -> StepType.Wait
        ApiStepType.stir -> StepType.Stir
        ApiStepType.press -> StepType.Press
        ApiStepType.pre_infuse -> StepType.PreInfuse
        ApiStepType.extract -> StepType.Extract
        ApiStepType.stop -> StepType.Stop
    }

private fun StepType.toApi() =
    when (this) {
        StepType.Bloom -> ApiStepType.bloom
        StepType.Pour -> ApiStepType.pour
        StepType.Wait -> ApiStepType.wait
        StepType.Stir -> ApiStepType.stir
        StepType.Press -> ApiStepType.press
        StepType.PreInfuse -> ApiStepType.pre_infuse
        StepType.Extract -> ApiStepType.extract
        StepType.Stop -> ApiStepType.stop
    }

internal fun ApiGrindReference.toDomain() =
    GrindReference(
        methodId = MethodId(methodId),
        grind = GrindSetting(main = grind.main, fine = grind.fine),
        setAt = setAt,
        beanOffsets = beanOffsets.orEmpty().associate { BeanId(it.beanId) to it.amount },
    )

internal fun GrindReference.toApi() =
    ApiGrindReference(
        methodId = methodId.value,
        grind = ApiGrindSetting(main = grind.main, fine = grind.fine),
        setAt = setAt,
        beanOffsets = beanOffsets.map { (bean, amount) -> BeanOffset(amount, bean.value) },
    )
