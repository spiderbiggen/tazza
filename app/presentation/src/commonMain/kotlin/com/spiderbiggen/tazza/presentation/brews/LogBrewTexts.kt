package com.spiderbiggen.tazza.presentation.brews

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Stable

/**
 * The text fields of the log form, starting with the texts of [form]. They hold what is being
 * typed; the view model copies it into its [LogBrewForm].
 */
@Stable
internal class LogBrewTexts(form: LogBrewForm = LogBrewForm()) {
    val main = TextFieldState(form.main)
    val fine = TextFieldState(form.fine)
    val dose = TextFieldState(form.dose)
    val yield = TextFieldState(form.yield)
    val time = TextFieldState(form.time)
    val tasteTags = TextFieldState(form.tasteTags)
    val notes = TextFieldState(form.notes)

    /** The [form] with the texts that are in the fields now. */
    fun copyInto(form: LogBrewForm): LogBrewForm =
        form.copy(
            main = main.text.toString(),
            fine = fine.text.toString(),
            dose = dose.text.toString(),
            yield = yield.text.toString(),
            time = time.text.toString(),
            tasteTags = tasteTags.text.toString(),
            notes = notes.text.toString(),
        )

    /** Puts the texts of [form] in the fields. A field that has its text keeps its cursor. */
    fun show(form: LogBrewForm) {
        main.show(form.main)
        fine.show(form.fine)
        dose.show(form.dose)
        yield.show(form.yield)
        time.show(form.time)
        tasteTags.show(form.tasteTags)
        notes.show(form.notes)
    }
}

private fun TextFieldState.show(shown: String) {
    if (!text.contentEquals(shown)) setTextAndPlaceCursorAtEnd(shown)
}
