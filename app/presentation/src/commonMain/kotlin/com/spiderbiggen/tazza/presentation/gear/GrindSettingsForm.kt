package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.usecases.GrindSettings
import com.spiderbiggen.tazza.domain.usecases.MethodGrind
import com.spiderbiggen.tazza.domain.usecases.UsualGrind
import com.spiderbiggen.tazza.presentation.brews.formatNumber
import com.spiderbiggen.tazza.presentation.brews.parseSetting
import com.spiderbiggen.tazza.presentation.components.show
import kotlinx.serialization.Serializable

/** What is typed for the dials of a grinder, and the offsets by the id of the bean. */
@Serializable
internal data class DialTexts(
    val main: String,
    val fine: String = "",
    val offsets: Map<String, Double> = emptyMap(),
)

private fun GrindSetting.toTexts(offsets: Map<BeanId, Double> = emptyMap()) =
    DialTexts(
        formatNumber(main),
        fine?.let(::formatNumber).orEmpty(),
        offsets.mapKeys { it.key.value },
    )

/** The usual setting for the method of [grind], which starts with [typed]: null when not set. */
@Stable
internal class UsualGrindField(
    val grind: MethodGrind,
    private val settings: GrindSettings,
    typed: DialTexts?,
) {
    val main = TextFieldState(typed?.main.orEmpty())
    val fine = TextFieldState(typed?.fine.orEmpty())

    private var offsets by mutableStateOf(typed?.offsets.orEmpty())

    /** Whether the method has a usual setting. */
    var isSet by mutableStateOf(typed != null)
        private set

    val typed: DialTexts?
        get() = if (isSet) DialTexts(main.text.toString(), fine.text.toString(), offsets) else null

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
        offsets = emptyMap()
    }

    /** The setting with the offsets, or null when it is not set or wrong. */
    val usual: UsualGrind?
        get() =
            setting
                ?.takeIf { isSet }
                ?.let { UsualGrind(it, offsets.mapKeys { (bean) -> BeanId(bean) }) }

    /** How far [bean] is from the setting. */
    fun offset(bean: BeanId): Double = offsets[bean.value] ?: 0.0

    /** The offset one [step] of the dial that a nudge moves further, or null past its end. */
    fun nextOffset(bean: BeanId, step: Int): Double? {
        val model = settings.own.model
        val dial = model.fine ?: model.main
        val base = setting?.let { if (model.fine == null) it.main else it.fine } ?: return null
        val next = offset(bean) + step * dial.step
        return next.takeIf { base + it in dial }
    }

    fun setOffset(bean: BeanId, offset: Double) {
        offsets = if (offset == 0.0) offsets - bean.value else offsets + (bean.value to offset)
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
            val stored = it.usual?.let { usual -> usual.grind.toTexts(usual.beanOffsets) }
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

    val usual: Map<MethodId, UsualGrind>
        get() = buildMap {
            fields.forEach { field -> field.usual?.let { put(field.grind.method.id, it) } }
        }
}
