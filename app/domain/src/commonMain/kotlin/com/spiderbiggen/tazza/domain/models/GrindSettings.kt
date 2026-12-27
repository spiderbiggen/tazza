package com.spiderbiggen.tazza.domain.models

import kotlin.time.Instant

/**
 * How a grinder is set for a [method]: the [range] that recipes give for its model, on the main
 * dial, and the user's [usual] setting. Each is null when there is none.
 */
data class MethodGrind(
    val method: Method,
    val range: ClosedRange<Double>?,
    val usual: GrindReference?,
)

/** A usual [setting] the user entered, and how far some beans are from it. */
data class UsualGrind(
    val setting: GrindSetting,
    val beanOffsets: Map<BeanId, Double> = emptyMap(),
)

/** How [own] is set for each method, and the [beans] of the user's open bags. */
data class GrindSettings(
    val own: OwnGrinder,
    val methods: List<MethodGrind>,
    val beans: List<Bean> = emptyList(),
) {
    /** Where the user can start to look for their usual setting for [grind]. */
    fun startFor(grind: MethodGrind): GrindSetting {
        val (main, fine) = own.model.main to own.model.fine
        val start = grind.range?.let { main.middle(it.start, it.endInclusive) } ?: main.middle()
        return GrindSetting(start, fine?.middle())
    }

    /**
     * The references to store when these are the [usual] settings. One that is new or changed is
     * set at [now].
     */
    fun referencesFor(usual: Map<MethodId, UsualGrind>, now: Instant): List<GrindReference> =
        methods.mapNotNull { (method, _, stored) ->
            usual[method.id]?.let { (setting, offsets) ->
                val setAt = stored?.takeIf { it.grind == setting }?.setAt ?: now
                GrindReference(method.id, setting, setAt, offsets)
            }
        }
}
