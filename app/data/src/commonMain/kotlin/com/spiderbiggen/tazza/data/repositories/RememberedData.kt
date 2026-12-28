package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import arrow.core.raise.either
import com.spiderbiggen.tazza.data.api.client.BagsApi
import com.spiderbiggen.tazza.data.api.client.BrewsApi
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.api.client.GearApi
import com.spiderbiggen.tazza.data.api.client.RecipesApi
import com.spiderbiggen.tazza.data.api.infrastructure.HttpResponse
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrindReference
import com.spiderbiggen.tazza.domain.models.Origin
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.models.UserGrinder
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.Refresher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/** The APIs that a [RememberedData] loads from. */
internal class DataApis(
    val catalog: CatalogApi,
    val gear: GearApi,
    val bags: BagsApi,
    val brews: BrewsApi,
    val recipes: RecipesApi,
)

/** The user's grinders, with the settings they normally use. */
internal data class OwnGrinders(
    val grinders: List<UserGrinder> = emptyList(),
    val references: Map<UserGrinderId, List<GrindReference>> = emptyMap(),
)

/**
 * What an app without a store on the device loaded last. The repositories share one, and load a
 * part again after they changed it.
 */
internal class RememberedData(private val apis: DataApis) : Refresher {
    val beans = list({ apis.catalog.listBeans() }) { it.toDomain() }
    val roasters = list({ apis.catalog.listRoasters() }) { it.toDomain() }
    val grinderModels = list({ apis.catalog.listGrinders() }) { it.toDomain() }
    val brewerModels = list({ apis.catalog.listBrewers() }) { it.toDomain() }
    val flavorTags = list({ apis.catalog.listFlavorTags() }) { it.toDomain() }
    val origins = list({ apis.catalog.listOrigins() }) { Origin(it.country, it.region) }
    val builtInMethods = list({ apis.catalog.listMethods() }) { it.toDomain() }
    val ownMethods = list({ apis.recipes.listUserMethods() }) { it.toDomain() }
    val publicRecipes = list({ apis.recipes.listRecipes() }) { it.toDomain() }
    val ownRecipes = list({ apis.recipes.listUserRecipes() }) { it.toDomain() }
    val bags = list({ apis.bags.listBags() }) { it.toDomain() }
    val brews = list({ apis.brews.listBrews() }) { it.toDomain() }
    val ownBrewers = list({ apis.gear.listUserBrewers() }) { it.toDomain() }
    val ownGrinders = Remembered(OwnGrinders(), ::loadOwnGrinders)

    private val parts: Map<DataPart, List<Remembered<*>>> =
        mapOf(
            DataPart.Bags to listOf(bags),
            DataPart.Brews to listOf(brews),
            DataPart.OwnGrinders to listOf(ownGrinders),
            DataPart.OwnBrewers to listOf(ownBrewers),
            DataPart.Methods to listOf(builtInMethods, ownMethods),
            DataPart.Recipes to listOf(publicRecipes, ownRecipes),
            DataPart.Beans to listOf(beans),
            DataPart.Roasters to listOf(roasters),
            DataPart.GrinderModels to listOf(grinderModels),
            DataPart.BrewerModels to listOf(brewerModels),
            DataPart.FlavorTags to listOf(flavorTags),
            DataPart.Origins to listOf(origins),
        )

    override suspend fun refresh(parts: Set<DataPart>): Map<DataPart, DomainError> =
        coroutineScope {
            parts
                .flatMap { part -> this@RememberedData.parts.getValue(part).map { part to it } }
                .map { (part, remembered) ->
                    async { remembered.refresh().leftOrNull()?.let { part to it } }
                }
                .awaitAll()
                .filterNotNull()
                .toMap()
        }

    override suspend fun refreshBean(id: BeanId): Either<DomainError, Unit> =
        apiCall({ apis.catalog.getBean(id.value) }) { it.toDomain() }
            .onLeft { error ->
                if (error == DomainError.NotFound)
                    beans.update { all -> all.filter { it.id != id } }
            }
            .map { bean -> beans.update { all -> all.filter { it.id != id } + bean } }

    override suspend fun refreshRoaster(id: RoasterId): Either<DomainError, Unit> =
        apiCall({ apis.catalog.getRoaster(id.value) }) { it.toDomain() }
            .onLeft { error ->
                if (error == DomainError.NotFound)
                    roasters.update { all -> all.filter { it.id != id } }
            }
            .map { roaster -> roasters.update { all -> all.filter { it.id != id } + roaster } }

    /** Forgets everything, because another user may log in. */
    fun clear() = parts.values.flatten().forEach { it.clear() }

    private suspend fun loadOwnGrinders(): Either<DomainError, OwnGrinders> = coroutineScope {
        either {
            val grinders =
                apiCall(apis.gear::listUserGrinders) { list -> list.map { it.toDomain() } }.bind()
            val references =
                grinders
                    .map { grinder ->
                        async {
                            apiCall({ apis.gear.listGrindReferences(grinder.id.value) }) { list ->
                                list.map { it.toDomain() }
                            }
                        }
                    }
                    .awaitAll()
            OwnGrinders(
                grinders,
                grinders.zip(references).associate { (grinder, loaded) ->
                    grinder.id to loaded.bind()
                },
            )
        }
    }

    private fun <A, T> list(
        call: suspend () -> HttpResponse<List<A>>,
        toDomain: (A) -> T,
    ): Remembered<List<T>> =
        Remembered(emptyList()) { apiCall(call) { list -> list.map(toDomain) } }
}
