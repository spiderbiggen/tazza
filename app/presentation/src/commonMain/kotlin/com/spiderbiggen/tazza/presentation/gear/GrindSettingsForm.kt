package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.usecases.GrindSettings
import com.spiderbiggen.tazza.domain.usecases.MethodGrind
import com.spiderbiggen.tazza.presentation.brews.formatNumber
import com.spiderbiggen.tazza.presentation.brews.parseSetting
import com.spiderbiggen.tazza.presentation.components.show
import kotlinx.serialization.Serializable

/** What is typed for the dials of a grinder. */
@Serializable internal data class DialTexts(val main: String, val fine: String = "")

private fun GrindSetting.toTexts() =
    DialTexts(formatNumber(main), fine?.let(::formatNumber).orEmpty())

/** The usual setting for the method of [grind], which starts with [typed]: null when not set. */
@Stable
internal class UsualGrindField(
    val grind: MethodGrind,
    private val settings: GrindSettings,
    typed: DialTexts?,
) {
    val main = TextFieldState(typed?.main.orEmpty())
    val fine = TextFieldState(typed?.fine.orEmpty())

    /** Whether the method has a usual setting. */
    var isSet by mutableStateOf(typed != null)
        private set

    val typed: DialTexts?
        get() = if (isSet) DialTexts(main.text.toString(), fine.text.toString()) else null

    /** The setting that was typed, or null when a dial is empty or outside its range. */
    val setting: GrindSetting?
        get() {
            val model = settings.own.model
            val fineSetting = model.fine?.let { parseSetting(fine.text.toString(), it) }
            return parseSetting(main.text.toString(), model.main)
                ?.takeIf { model.fine == null || fineSetting != null }
                ?.let { GrindSetting(it, fineSetting) }
        }

    val isValid: Boolean
        get() = !isSet || setting != null

    /** Starts with a setting that suits the method. */
    fun set() {
        val start = settings.startFor(grind).toTexts()
        main.show(start.main)
        fine.show(start.fine)
        isSet = true
    }

    fun remove() {
        isSet = false
    }
}

/** The usual settings of a grinder. It starts with what was [typed] before, or what is stored. */
@Stable
internal class GrindSettingsForm(
    val settings: GrindSettings,
    typed: Map<String, DialTexts>? = null,
) {
    val fields: List<UsualGrindField> =
        settings.methods.map {
            val stored = it.usual?.grind?.toTexts()
            UsualGrindField(
                it,
                settings,
                if (typed == null) stored else typed[it.method.id.value],
            )
        }

    val isValid: Boolean
        get() = fields.all { it.isValid }

    /** What was typed, by the id of the method. */
    val typed: Map<String, DialTexts>
        get() = buildMap {
            fields.forEach { field -> field.typed?.let { put(field.grind.method.id.value, it) } }
        }

    val usual: Map<MethodId, GrindSetting>
        get() = buildMap {
            fields
                .filter { it.isSet }
                .forEach { field -> field.setting?.let { put(field.grind.method.id, it) } }
        }
}
