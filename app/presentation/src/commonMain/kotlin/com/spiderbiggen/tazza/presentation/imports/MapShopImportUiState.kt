package com.spiderbiggen.tazza.presentation.imports

import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.ShopImport
import com.spiderbiggen.tazza.presentation.ErrorMessage
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentSet

/** The most beans that the server adds at once. */
internal const val MAX_CHOSEN = 50

/** The beans that are [chosen], and whether what does not look like coffee is shown. */
internal data class ShopSelection(
    val chosen: PersistentSet<BeanId> = persistentSetOf(),
    val showsOther: Boolean = false,
)

/** Which of the text fields have something in them. */
internal data class FilledFields(
    val hasAddress: Boolean = false,
    val hasRoasterName: Boolean = false,
)

/** How far the last request is. Only one runs at a time. */
internal sealed interface ImportRequest {
    data object Idle : ImportRequest

    data object Reading : ImportRequest

    data class ReadFailed(val message: ErrorMessage) : ImportRequest

    data object Adding : ImportRequest

    data class AddFailed(val message: ErrorMessage) : ImportRequest

    /** The beans are added. */
    data object Done : ImportRequest

    /** What is left of it after a login, which solves [ErrorMessage.LoginExpired]. */
    fun afterLogin(): ImportRequest =
        when (this) {
            ReadFailed(ErrorMessage.LoginExpired),
            AddFailed(ErrorMessage.LoginExpired) -> Idle
            else -> this
        }
}

/** Works out what the import screen shows. */
internal class MapShopImportUiState {
    operator fun invoke(
        shop: ShopImport?,
        selection: ShopSelection,
        fields: FilledFields,
        request: ImportRequest,
    ): ShopImportUiState {
        val (chosen, showsOther) = selection
        val canEdit =
            when (request) {
                ImportRequest.Reading,
                ImportRequest.Adding,
                ImportRequest.Done -> false
                ImportRequest.Idle,
                is ImportRequest.ReadFailed,
                is ImportRequest.AddFailed -> true
            }
        val hasRoom = chosen.size < MAX_CHOSEN
        val (coffees, others) = shop?.products.orEmpty().partition { it.isCoffee }
        val new = coffees.filter { !it.isInCatalog }.map { it.bean.id }
        return ShopImportUiState(
            shop = shop,
            // Coffee comes first, as the shop has it.
            products =
                (if (showsOther) coffees + others else coffees)
                    .map {
                        val isChosen = it.bean.id in chosen
                        val canToggle = canEdit && !it.isInCatalog && (isChosen || hasRoom)
                        ShopProductRow(it, isChosen, canToggle)
                    }
                    .toImmutableList(),
            otherCount = others.size,
            all = if (new.size <= MAX_CHOSEN) new.toPersistentSet() else persistentSetOf(),
            chosen = chosen,
            showsOther = showsOther,
            canRead = canEdit && fields.hasAddress,
            canEdit = canEdit,
            canAdd = canEdit && fields.hasRoasterName && chosen.isNotEmpty(),
            isReading = request == ImportRequest.Reading,
            readError = (request as? ImportRequest.ReadFailed)?.message,
            isAdding = request == ImportRequest.Adding,
            addError = (request as? ImportRequest.AddFailed)?.message,
            isDone = request == ImportRequest.Done,
        )
    }
}
