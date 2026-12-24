package com.spiderbiggen.tazza.presentation.bags

import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.presentation.brews.formatNumber
import com.spiderbiggen.tazza.presentation.brews.parseAmount
import com.spiderbiggen.tazza.presentation.brews.parseNumber
import com.spiderbiggen.tazza.presentation.components.trimmedOrNull
import kotlin.math.roundToLong
import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

private const val CENTS = 100

/** The bag sizes to choose from, in grams. */
internal val BAG_SIZES = listOf(250.0, 340.0, 500.0, 1000.0)

/**
 * What the user entered. It is saved as a whole, so it survives the system ending the app.
 *
 * [id] is the id of the bag on every attempt to save it, and is set once the form has its starting
 * values. [size] is one of [BAG_SIZES], unless [isOtherSize]: then the typed [otherSize] counts.
 * [price] and [notes] are as typed.
 */
@Serializable
internal data class BagForm(
    val id: String? = null,
    val roastedOn: LocalDate? = null,
    val size: Double? = null,
    val isOtherSize: Boolean = false,
    val otherSize: String = "",
    val purchasedOn: LocalDate? = null,
    val openedOn: LocalDate? = null,
    val price: String = "",
    val notes: String = "",
)

/** The typed [BagForm.price] in cents, or null when it is not a price. */
private val BagForm.priceCents: Int?
    get() =
        parseNumber(price)
            ?.let { (it * CENTS).roundToLong() }
            ?.takeIf { it <= Int.MAX_VALUE }
            ?.toInt()

internal val BagForm.isPriceWrong: Boolean
    get() = price.isNotBlank() && priceCents == null

/** The size can be left out, but another size has to be typed once it is chosen. */
internal val BagForm.canSave: Boolean
    get() = id != null && (!isOtherSize || parseAmount(otherSize) != null) && !isPriceWrong

/** Writes [cents] with two decimals, for example "14.50". */
internal fun formatPrice(cents: Int): String =
    "${cents / CENTS}.${(cents % CENTS).toString().padStart(2, '0')}"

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
        purchasedOn = stored?.purchasedOn,
        openedOn = stored?.openedOn,
        price = stored?.priceCents?.let(::formatPrice).orEmpty(),
        notes = stored?.notes.orEmpty(),
    )
}

/** The bag to store. What the form does not show stays as it is in the [stored] bag. */
internal fun BagForm.toBag(beanId: BeanId, stored: Bag?): Bag? =
    id?.takeIf { canSave }
        ?.let { id ->
            (stored ?: Bag(BagId(id), beanId)).copy(
                roastedOn = roastedOn,
                purchasedOn = purchasedOn,
                weightG = if (isOtherSize) parseAmount(otherSize) else size,
                priceCents = priceCents,
                openedOn = openedOn,
                notes = notes.trimmedOrNull(),
            )
        }
