package com.spiderbiggen.tazza.presentation.brews

import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.usecases.BrewStart
import com.spiderbiggen.tazza.domain.usecases.toCorrect

/** What the form for [source] starts from, or null when the brew to correct is gone. */
internal fun BrewStart.forSource(source: BrewSource): BrewStart? =
    if (source.brewId == null) this else brewOf(source)?.let { toCorrect(it) }

/** Fills in the values to start with for [source], unless it was done before. */
internal fun LogBrewForm.startedFrom(start: BrewStart, source: BrewSource): LogBrewForm {
    val brew = start.brewOf(source)
    return if (brew == null) startedFrom(start, source.plan) else startedFrom(brew)
}

private fun BrewStart.brewOf(source: BrewSource): Brew? = brews.find { it.id == source.brewId }

/** Fills in the values of [brew] to correct them, unless that was done before. */
private fun LogBrewForm.startedFrom(brew: Brew): LogBrewForm =
    if (isStarted) this
    else
        LogBrewForm(
            grinderId = brew.grinderId.value,
            main = brew.grind.main.toText(),
            fine = brew.grind.fine.toText(),
            dose = brew.doseG.toText(),
            yield = brew.yieldG.toText(),
            time = brew.timeS.toText(),
            rating = brew.rating,
            score = brew.score,
            tasteTags = brew.tasteTags.joinToString(", "),
            notes = brew.notes.orEmpty(),
            isStarted = true,
            attempt = SaveAttempt(brew.id.value, brew.brewedAt),
            bagId = brew.bagId?.value,
            methodId = brew.methodId.value,
            brewerId = brew.brewerId?.value,
            water = brew.waterG.toText(),
            temperature = brew.waterTempC.toText(),
            recipeId = brew.recipeId?.value,
        )
