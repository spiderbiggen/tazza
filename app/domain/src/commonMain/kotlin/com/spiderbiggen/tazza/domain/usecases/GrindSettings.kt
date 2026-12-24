package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.GrindSetting
import com.spiderbiggen.tazza.domain.models.Method
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.UserGrinderId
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

/** The settings of the user's grinder with this [id], or null when it is not theirs. */
fun Home.grindSettings(id: UserGrinderId): GrindSettings? {
    val own = gear.grinders.find { it.grinder.id == id } ?: return null
    val usual = references[id].orEmpty().filter { own.grinder.countsSince(it.setAt) }
    return GrindSettings(
        own,
        methods.map { method ->
            val ranges =
                recipes
                    .filter { it.methodId == method.id }
                    .flatMap { it.grindRanges }
                    .filter { it.grinderId == own.model.id }
            MethodGrind(
                method,
                if (ranges.isEmpty()) null else ranges.minOf { it.min }..ranges.maxOf { it.max },
                usual.find { it.methodId == method.id },
            )
        },
        bags.map { it.bean.bean }.distinctBy { it.id },
    )
}
