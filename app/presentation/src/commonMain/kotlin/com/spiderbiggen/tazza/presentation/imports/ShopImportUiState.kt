package com.spiderbiggen.tazza.presentation.imports

import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.ShopImport
import com.spiderbiggen.tazza.domain.models.ShopProduct
import com.spiderbiggen.tazza.presentation.ErrorMessage
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf

/**
 * What the import shows, made by [MapShopImportUiState]. [shop] is null until one is read.
 * [products] are the ones to show, and [otherCount] is how many do not look like coffee. [all] are
 * the coffees that can be added, when that is possible at once, or else none. [readError] says why
 * reading failed, and [addError] why the [chosen] beans were not added.
 */
internal data class ShopImportUiState(
    val shop: ShopImport? = null,
    val products: ImmutableList<ShopProductRow> = persistentListOf(),
    val otherCount: Int = 0,
    val all: PersistentSet<BeanId> = persistentSetOf(),
    val chosen: PersistentSet<BeanId> = persistentSetOf(),
    val showsOther: Boolean = false,
    val canRead: Boolean = false,
    val canEdit: Boolean = true,
    val canAdd: Boolean = false,
    val isReading: Boolean = false,
    val readError: ErrorMessage? = null,
    val isAdding: Boolean = false,
    val addError: ErrorMessage? = null,
    val isDone: Boolean = false,
)

/** A [product] to show. With [canToggle] the user can choose it, or undo that. */
internal data class ShopProductRow(
    val product: ShopProduct,
    val isChosen: Boolean,
    val canToggle: Boolean,
)
