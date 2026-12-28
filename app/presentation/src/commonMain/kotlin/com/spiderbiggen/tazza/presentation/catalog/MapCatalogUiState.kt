package com.spiderbiggen.tazza.presentation.catalog

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Catalog
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.User
import com.spiderbiggen.tazza.presentation.toErrorMessage

/** The filter options follow from the whole [catalog], so not from what is typed. */
internal data class LoadedCatalog(val catalog: Catalog) {
    val options = catalog.beanFilterOptions()
}

/** What belongs to the user. Everything is null when they are logged out or it is not known. */
internal data class PersonalPart(val openBagBeans: Set<BeanId>? = null, val user: User? = null)

/** Works out what the catalog screen shows. A catalog that is null is still loading. */
internal class MapCatalogUiState {
    operator fun invoke(
        selection: CatalogSelection,
        loaded: Either<DomainError, LoadedCatalog>?,
        personal: PersonalPart,
    ): CatalogUiState =
        CatalogUiState(
            selection,
            loaded?.fold(
                { CatalogContent.Failed(it.toErrorMessage()) },
                {
                    CatalogContent.Loaded(
                        matches = selection.applyTo(it.catalog, personal.openBagBeans),
                        options = it.options,
                        hasBags = personal.openBagBeans != null,
                        hasBeanFilter = selection != selection.withoutBeanFilters(),
                        isIncomplete = it.catalog.isIncomplete,
                        user = personal.user,
                    )
                },
            ) ?: CatalogContent.Loading,
        )
}
