package com.spiderbiggen.tazza.domain.models

import kotlin.math.roundToInt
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

/** A [bag] with its bean, what is left of it, and how many brews it gave with which [scores]. */
data class BagOverview(
    val bag: Bag,
    val bean: BeanWithRoaster,
    val gramsLeft: Double?,
    val brewCount: Int,
    val scores: List<Int>,
) {
    val averageScore: Int?
        get() = averageScore(scores)
}

/** The finished [bags] of one bean, of which there is at least one. */
data class FinishedBean(val bean: BeanWithRoaster, val bags: List<BagOverview>) {
    val brewCount: Int
        get() = bags.sumOf { it.brewCount }

    /** The average over all brews, so a bag with more brews counts for more. */
    val averageScore: Int?
        get() = averageScore(bags.flatMap { it.scores })
}

/** The user's bags: each open one, and the finished ones per bean. */
data class Bags(val open: List<BagOverview>, val finished: List<FinishedBean>)

/**
 * A [bag] with the facts of its [bean] and all [brews] of that bean, also those from other bags.
 * [recipes] are the ways to brew it, none when it is finished.
 */
data class BagDetail(
    val bag: Bag,
    val bean: BeanDetail,
    val brews: BeanBrews,
    val recipes: List<Recommendation> = emptyList(),
) {
    val gramsLeft: Double?
        get() = bag.gramsLeft(brews.brews)

    /** How often the latest dose of the bean still fits in what is left. */
    val brewsLeft: Int?
        get() = gramsLeft?.let { left ->
            brews.brews.firstOrNull()?.let { (left / it.doseG).toInt() }
        }
}

private fun averageScore(scores: List<Int>): Int? =
    if (scores.isEmpty()) null else scores.average().roundToInt()
