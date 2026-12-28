package com.spiderbiggen.tazza.presentation.gear

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.GrindSettings
import com.spiderbiggen.tazza.domain.models.MethodGrind
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.UsualGrind
import com.spiderbiggen.tazza.presentation.brews.formatNumber
import com.spiderbiggen.tazza.presentation.brews.parseSetting
import com.spiderbiggen.tazza.presentation.components.show
import kotlinx.serialization.Serializable

/** What is typed for the dials of a grinder, and the offsets by the id of the bean. */
@Serializable
internal data class DialTexts(
    val main: String,
    val fine: String = "",
    val offsets: Map<BeanId, Double> = emptyMap(),
)

private fun GrindSetting.toTexts(offsets: Map<BeanId, Double> = emptyMap()) =
    DialTexts(
        formatNumber(main),
        fine?.let(::formatNumber).orEmpty(),
        offsets,
    )

/** The usual setting for the method of [grind], which starts with [typed]: null when not set. */
@Stable
internal class UsualGrindField(grind: MethodGrind, settings: GrindSettings, typed: DialTexts?) {
    var grind by mutableStateOf(grind)
        private set

    private var settings by mutableStateOf(settings)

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

    /** Takes over what is known now, and keeps what was typed. */
    fun update(grind: MethodGrind, settings: GrindSettings) {
        this.grind = grind
        this.settings = settings
    }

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
        get() = setting?.takeIf { isSet }?.let { UsualGrind(it, offsets) }

    /** How far [bean] is from the setting. */
    fun offset(bean: BeanId): Double = offsets[bean] ?: 0.0

    /** The offset one [step] of the dial that a nudge moves further, or null past its end. */
    fun nextOffset(bean: BeanId, step: Int): Double? {
        val model = settings.own.model
        val dial = model.fine ?: model.main
        val base = setting?.let { if (model.fine == null) it.main else it.fine } ?: return null
        val next = offset(bean) + step * dial.step
        return next.takeIf { base + it in dial }
    }

    fun setOffset(bean: BeanId, offset: Double) {
        offsets = if (offset == 0.0) offsets - bean else offsets + (bean to offset)
    }
}

/** The usual settings of a grinder. It starts with what was [typed] before, or what is stored. */
@Stable
internal class GrindSettingsForm(
    settings: GrindSettings,
    typed: Map<MethodId, DialTexts>? = null,
) {
    var settings by mutableStateOf(settings)
        private set

    var fields: List<UsualGrindField> by
        mutableStateOf(
            settings.methods.map {
                UsualGrindField(
                    it,
                    settings,
                    if (typed == null) it.stored() else typed[it.method.id],
                )
            }
        )
        private set

    /** Takes over the methods and beans that there are now, and keeps what was typed. */
    fun update(settings: GrindSettings) {
        val old = fields.associateBy { it.grind.method.id }
        fields =
            settings.methods.map { grind ->
                old[grind.method.id]?.also { it.update(grind, settings) }
                    ?: UsualGrindField(grind, settings, grind.stored())
            }
        this.settings = settings
    }

    private fun MethodGrind.stored(): DialTexts? = usual?.let { it.grind.toTexts(it.beanOffsets) }

    val isValid: Boolean
        get() = fields.all { it.isValid }

    /** What was typed, by the id of the method. */
    val typed: Map<MethodId, DialTexts>
        get() = buildMap {
            fields.forEach { field -> field.typed?.let { put(field.grind.method.id, it) } }
        }

    val usual: Map<MethodId, UsualGrind>
        get() = buildMap {
            fields.forEach { field -> field.usual?.let { put(field.grind.method.id, it) } }
        }
}
