package com.spiderbiggen.tazza.domain.models

import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil

/** One purchase of a bean by the user. Only the bean is always known. */
data class Bag(
    val id: BagId,
    val beanId: BeanId,
    val roastedOn: LocalDate? = null,
    val purchasedOn: LocalDate? = null,
    val weightG: Double? = null,
    val priceCents: Int? = null,
    val openedOn: LocalDate? = null,
    val finishedOn: LocalDate? = null,
    val notes: String? = null,
) {
    val isFinished: Boolean
        get() = finishedOn != null

    /** What is left after [brews], of which only those from this bag count. */
    fun gramsLeft(brews: List<Brew>): Double? = weightG?.let { weight ->
        (weight - brews.filter { it.bagId == id }.sumOf { it.doseG }).coerceAtLeast(0.0)
    }
}

/** How long after roasting a coffee is at its best. */
sealed interface RestStatus {
    /** Too fresh for another [daysLeft] days. */
    data class Resting(val daysLeft: Int) : RestStatus

    data object Peak : RestStatus

    data object PastPeak : RestStatus

    companion object {
        /**
         * The days after roasting on which a coffee is at its best, unless a recipe says otherwise.
         */
        val PEAK_DAYS: IntRange = 7..28

        /** The status on [today] of a coffee that was [roastedOn] a day. */
        fun of(
            roastedOn: LocalDate,
            today: LocalDate,
            peakDays: IntRange = PEAK_DAYS,
        ): RestStatus {
            val days = roastedOn.daysUntil(today)
            return when {
                days < peakDays.first -> Resting(peakDays.first - days)
                days <= peakDays.last -> Peak
                else -> PastPeak
            }
        }
    }
}
