package com.spiderbiggen.tazza.presentation.brews

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Stable
import com.spiderbiggen.tazza.presentation.FormTexts
import com.spiderbiggen.tazza.presentation.components.show

/**
 * The text fields of the log form, starting with the texts of [form]. They hold what is being
 * typed; the view model copies it into its [LogBrewForm].
 */
@Stable
internal class LogBrewTexts(form: LogBrewForm = LogBrewForm()) : FormTexts<LogBrewForm> {
    val main = TextFieldState(form.main)
    val fine = TextFieldState(form.fine)
    val dose = TextFieldState(form.dose)
    val yield = TextFieldState(form.yield)
    val water = TextFieldState(form.water)
    val temperature = TextFieldState(form.temperature)
    val time = TextFieldState(form.time)
    val tasteTags = TextFieldState(form.tasteTags)
    val notes = TextFieldState(form.notes)

    /** The [form] with the texts that are in the fields now. */
    override fun copyInto(form: LogBrewForm): LogBrewForm =
        form.copy(
            main = main.text.toString(),
            fine = fine.text.toString(),
            dose = dose.text.toString(),
            yield = yield.text.toString(),
            water = water.text.toString(),
            temperature = temperature.text.toString(),
            time = time.text.toString(),
            tasteTags = tasteTags.text.toString(),
            notes = notes.text.toString(),
        )

    /** Puts the texts of [form] in the fields. A field that has its text keeps its cursor. */
    override fun show(form: LogBrewForm) {
        main.show(form.main)
        fine.show(form.fine)
        dose.show(form.dose)
        yield.show(form.yield)
        water.show(form.water)
        temperature.show(form.temperature)
        time.show(form.time)
        tasteTags.show(form.tasteTags)
        notes.show(form.notes)
    }
}
