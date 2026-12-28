package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import arrow.core.flatMap
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.api.client.RecipesApi
import com.spiderbiggen.tazza.data.rows.RowKind
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.Refresher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * Brings what the server has to the device. One sync does all of the user's own rows; the catalog
 * is not in it and is loaded as a whole.
 */
internal class OfflineRefresher(
    private val synchronizer: Synchronizer,
    private val rows: OfflineRows,
    private val catalog: CatalogApi,
    private val recipes: RecipesApi,
) : Refresher {
    override suspend fun refresh(parts: Set<DataPart>): Map<DataPart, DomainError> =
        coroutineScope {
            parts
                .map { part -> async { refresh(part).leftOrNull()?.let { part to it } } }
                .awaitAll()
                .filterNotNull()
                .toMap()
        }

    override suspend fun refreshBean(id: BeanId): Either<DomainError, Unit> =
        rows.refreshRow(RowKind.Beans, id.value) { catalog.getBean(id.value) }

    override suspend fun refreshRoaster(id: RoasterId): Either<DomainError, Unit> =
        rows.refreshRow(RowKind.Roasters, id.value) { catalog.getRoaster(id.value) }

    private suspend fun refresh(part: DataPart): Either<DomainError, Unit> =
        when (part) {
            DataPart.Bags,
            DataPart.Brews,
            DataPart.OwnGrinders,
            DataPart.OwnBrewers -> synchronizer.sync()
            // A sync brings new built-in ones, but does not say which are gone.
            DataPart.Methods ->
                synchronizer.sync().flatMap {
                    rows.refresh(RowKind.SharedMethods) { catalog.listMethods() }
                }
            DataPart.Recipes ->
                synchronizer.sync().flatMap {
                    rows.refresh(RowKind.SharedRecipes) { recipes.listRecipes() }
                }
            DataPart.Beans -> rows.refresh(RowKind.Beans) { catalog.listBeans() }
            DataPart.Roasters -> rows.refresh(RowKind.Roasters) { catalog.listRoasters() }
            DataPart.GrinderModels -> rows.refresh(RowKind.Grinders) { catalog.listGrinders() }
            DataPart.BrewerModels -> rows.refresh(RowKind.Brewers) { catalog.listBrewers() }
            DataPart.FlavorTags -> rows.refresh(RowKind.FlavorTags) { catalog.listFlavorTags() }
            DataPart.Origins -> rows.refresh(RowKind.Origins) { catalog.listOrigins() }
        }
}
