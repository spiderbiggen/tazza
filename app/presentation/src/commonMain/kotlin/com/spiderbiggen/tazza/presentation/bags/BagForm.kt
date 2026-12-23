package com.spiderbiggen.tazza.presentation.bags

import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.presentation.brews.formatNumber
import com.spiderbiggen.tazza.presentation.brews.parseAmount
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

/** The bag sizes to choose from, in grams. */
internal val BAG_SIZES = listOf(250.0, 340.0, 500.0, 1000.0)

/**
 * What the user entered. It is saved as a whole, so it survives the system ending the app.
 *
 * [id] is the id of the bag on every attempt to save it, and is set once the form has its starting
 * values. [size] is one of [BAG_SIZES], unless [isOtherSize]: then the typed [otherSize] counts.
 */
@Serializable
internal data class BagForm(
    val id: String? = null,
    val roastedOn: LocalDate? = null,
    val size: Double? = null,
    val isOtherSize: Boolean = false,
    val otherSize: String = "",
)

/** The size can be left out, but another size has to be typed once it is chosen. */
internal val BagForm.canSave: Boolean
    get() = id != null && (!isOtherSize || parseAmount(otherSize) != null)

/** Fills in the [stored] bag, or [newId] for a new one, unless that was done before. */
internal fun BagForm.startedFrom(stored: Bag?, newId: () -> String): BagForm {
    if (id != null) return this
    val weight = stored?.weightG
    val isOther = weight != null && weight !in BAG_SIZES
    return BagForm(
        id = stored?.id?.value ?: newId(),
        roastedOn = stored?.roastedOn,
        size = weight.takeUnless { isOther },
        isOtherSize = isOther,
        otherSize = weight?.takeIf { isOther }?.let(::formatNumber).orEmpty(),
    )
}

/** The bag to store. What the form does not show stays as it is in the [stored] bag. */
internal fun BagForm.toBag(beanId: BeanId, stored: Bag?): Bag? =
    id?.takeIf { canSave }
        ?.let { id ->
            (stored ?: Bag(BagId(id), beanId)).copy(
                roastedOn = roastedOn,
                weightG = if (isOtherSize) parseAmount(otherSize) else size,
            )
        }
