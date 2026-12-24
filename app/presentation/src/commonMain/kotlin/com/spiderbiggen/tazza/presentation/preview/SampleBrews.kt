package com.spiderbiggen.tazza.presentation.preview

import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.BrewRating
import com.spiderbiggen.tazza.domain.models.DialRange
import com.spiderbiggen.tazza.domain.models.GrindNudge
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.usecases.BrewStart
import com.spiderbiggen.tazza.domain.usecases.GrinderStart
import com.spiderbiggen.tazza.domain.usecases.MethodStart
import com.spiderbiggen.tazza.presentation.brews.LogBrewForm
import kotlin.time.Instant

/** A grinder with one dial, used before at 14 with 18 g. */
internal val oneDialGrinder =
    GrinderStart(
        id = UserGrinderId("one-dial"),
        name = "Sage the Smart Grinder Pro",
        main = DialRange(1.0, 60.0, 1.0),
        fine = null,
        grind = GrindSetting(14.0),
        doseG = 18.0,
    )

/** A grinder with a coarse and a fine dial, used before at 4 and 7 with 16 g. */
internal val twoDialGrinder =
    GrinderStart(
        id = UserGrinderId("two-dial"),
        name = "Office",
        main = DialRange(1.0, 10.0, 1.0),
        fine = DialRange(0.0, 9.0, 0.5),
        grind = GrindSetting(4.0, 7.0),
        doseG = 16.0,
    )

/** One step finer than the last setting of [oneDialGrinder]. */
internal val finerNudge =
    GrindNudge(GrindSetting(14.0), BrewRating.Sour, suggested = GrindSetting(13.0))

/** One step coarser on the fine dial than the last setting of [twoDialGrinder]. */
internal val twoDialNudge =
    GrindNudge(GrindSetting(4.0, 7.0), BrewRating.Bitter, suggested = GrindSetting(4.0, 7.5))

/** Espresso on [oneDialGrinder], and pour-over on it that was not brewed before. */
internal val sampleStart =
    BrewStart(
        beanName = completeBean.name,
        methods =
            listOf(
                MethodStart(espressoMethod, listOf(oneDialGrinder), oneDialGrinder.id),
                MethodStart(
                    pourOverMethod,
                    listOf(oneDialGrinder.copy(grind = null, doseG = null)),
                    oneDialGrinder.id,
                ),
            ),
        selectedMethod = espressoMethod.id,
    )

/** The start with other [grinders] for its first method. */
internal fun BrewStart.with(
    grinders: List<GrinderStart> = methods.first().grinders,
    selectedGrinder: UserGrinderId? = methods.first().selectedGrinder,
): BrewStart {
    val first = methods.first().copy(grinders = grinders, selectedGrinder = selectedGrinder)
    return copy(methods = listOf(first) + methods.drop(1))
}

internal val twoGrindersStart = sampleStart.with(grinders = listOf(oneDialGrinder, twoDialGrinder))

/** Two grinders that each have a suggestion. */
internal val nudgedStart =
    sampleStart.with(
        grinders =
            listOf(
                oneDialGrinder.copy(nudge = finerNudge),
                twoDialGrinder.copy(nudge = twoDialNudge),
            )
    )

internal val sampleForm =
    LogBrewForm(
        grinderId = oneDialGrinder.id.value,
        main = "14",
        dose = "18",
        yield = "36",
        time = "28",
        rating = BrewRating.Balanced,
        score = 4,
    )

internal val twoDialForm =
    LogBrewForm(grinderId = twoDialGrinder.id.value, main = "4", fine = "7", dose = "16")

/** A brew with only the required fields. */
internal val minimalBrew =
    Brew(
        id = BrewId("minimal"),
        brewedAt = Instant.parse("2026-12-20T08:00:00Z"),
        beanId = completeBean.id,
        grinderId = oneDialGrinder.id,
        methodId = espressoMethod.id,
        grind = GrindSetting(15.0),
        doseG = 18.0,
    )

/** A brew with every field the history shows. */
internal val fullBrew =
    minimalBrew.copy(
        id = BrewId("full"),
        brewedAt = Instant.parse("2026-12-22T08:00:00Z"),
        grind = GrindSetting(4.0, 7.5),
        yieldG = 36.5,
        timeS = 28.0,
        rating = BrewRating.Sour,
        score = 3,
    )
