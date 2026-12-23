package com.spiderbiggen.tazza.presentation.beans

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Stable
import com.spiderbiggen.tazza.presentation.components.show

/**
 * The text fields of the bean form, starting with the texts of [form]. They hold what is being
 * typed; the view model copies it into its [AddBeanForm].
 */
@Stable
internal class AddBeanTexts(form: AddBeanForm = AddBeanForm()) {
    val name = TextFieldState(form.name)
    val roaster = TextFieldState(form.roaster)
    val origin = TextFieldState(form.origin)
    val process = TextFieldState(form.process)
    val variety = TextFieldState(form.variety)
    val flavorNotes = TextFieldState(form.flavorNotes)

    /** The [form] with the texts that are in the fields now. */
    fun copyInto(form: AddBeanForm): AddBeanForm =
        form.copy(
            name = name.text.toString(),
            roaster = roaster.text.toString(),
            origin = origin.text.toString(),
            process = process.text.toString(),
            variety = variety.text.toString(),
            flavorNotes = flavorNotes.text.toString(),
        )

    /** Puts the texts of [form] in the fields. */
    fun show(form: AddBeanForm) {
        name.show(form.name)
        roaster.show(form.roaster)
        origin.show(form.origin)
        process.show(form.process)
        variety.show(form.variety)
        flavorNotes.show(form.flavorNotes)
    }
}
