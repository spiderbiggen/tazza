package com.spiderbiggen.tazza.presentation.imports

import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.ShopImport
import com.spiderbiggen.tazza.domain.models.ShopProduct
import com.spiderbiggen.tazza.presentation.ErrorMessage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet

/** The most beans that the server adds at once. */
internal const val MAX_CHOSEN = 50

/**
 * What the import shows. [shop] is null until one is read. [readError] says why that failed, and
 * [addError] why the [chosen] beans were not added.
 */
internal data class ShopImportUiState(
    val hasAddress: Boolean = false,
    val shop: ShopImport? = null,
    val hasRoasterName: Boolean = false,
    val chosen: ImmutableSet<BeanId> = persistentSetOf(),
    val showsOther: Boolean = false,
    val isReading: Boolean = false,
    val readError: ErrorMessage? = null,
    val isAdding: Boolean = false,
    val addError: ErrorMessage? = null,
    val isDone: Boolean = false,
) {
    private val isBusy: Boolean
        get() = isReading || isAdding || isDone

    /** The products to show. Coffee comes first, as the shop has it. */
    val products: ImmutableList<ShopProduct>
        get() {
            val (coffees, others) = shop?.products.orEmpty().partition { it.isCoffee }
            return (if (showsOther) coffees + others else coffees).toImmutableList()
        }

    /** How many products do not look like coffee. */
    val otherCount: Int
        get() = shop?.products.orEmpty().count { !it.isCoffee }

    /** The coffees that can be added, when that is possible at once, or else none. */
    val all: ImmutableSet<BeanId>
        get() {
            val coffees = shop?.products.orEmpty().filter { it.isCoffee && !it.isInCatalog }
            val ids = coffees.map { it.bean.id }.toImmutableSet()
            return if (ids.size <= MAX_CHOSEN) ids else persistentSetOf()
        }

    val canRead: Boolean
        get() = hasAddress && !isBusy

    val canEdit: Boolean
        get() = !isBusy

    val canAdd: Boolean
        get() = canEdit && hasRoasterName && chosen.isNotEmpty()

    fun canChoose(product: ShopProduct): Boolean =
        canEdit && !product.isInCatalog && (product.bean.id in chosen || chosen.size < MAX_CHOSEN)
}
