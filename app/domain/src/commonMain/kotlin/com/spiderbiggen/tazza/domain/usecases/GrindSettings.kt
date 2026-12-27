package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.GrindSettings
import com.spiderbiggen.tazza.domain.models.Home
import com.spiderbiggen.tazza.domain.models.MethodGrind
import com.spiderbiggen.tazza.domain.models.UserGrinderId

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
