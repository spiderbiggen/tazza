package com.spiderbiggen.tazza.presentation.imports

import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.ShopImport
import com.spiderbiggen.tazza.domain.models.ShopProduct
import com.spiderbiggen.tazza.presentation.ErrorMessage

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
    val chosen: Set<BeanId> = emptySet(),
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
    val products: List<ShopProduct>
        get() {
            val (coffees, others) = shop?.products.orEmpty().partition { it.isCoffee }
            return if (showsOther) coffees + others else coffees
        }

    /** How many products do not look like coffee. */
    val otherCount: Int
        get() = shop?.products.orEmpty().count { !it.isCoffee }

    /** The coffees that can be added, when that is possible at once, or else none. */
    val all: Set<BeanId>
        get() {
            val coffees = shop?.products.orEmpty().filter { it.isCoffee && !it.isInCatalog }
            return coffees.map { it.bean.id }.toSet().takeIf { it.size <= MAX_CHOSEN }.orEmpty()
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
