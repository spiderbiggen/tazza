package com.spiderbiggen.tazza.data.rows

import arrow.core.Either
import arrow.core.left
import com.spiderbiggen.tazza.data.api.client.CatalogApi
import com.spiderbiggen.tazza.data.api.infrastructure.HttpResponse
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.Refresher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** Rows of one kind as JSON, by their id and in the order of the server. */
private typealias JsonRows = Map<String, String>

/**
 * The catalog as an app without a store on the device loaded it last. A list is loaded again after
 * an edit in it. Rows of other kinds are not supported: there are none, and it is not known whether
 * that is right.
 */
internal class CatalogMemory(private val catalog: CatalogApi, private val sender: RowSender) :
    RowSource, Refresher {
    private val beans = list(RowKind.Beans) { catalog.listBeans() }
    private val roasters = list(RowKind.Roasters) { catalog.listRoasters() }
    private val grinders = list(RowKind.Grinders) { catalog.listGrinders() }
    private val brewers = list(RowKind.Brewers) { catalog.listBrewers() }
    private val flavorTags = list(RowKind.FlavorTags) { catalog.listFlavorTags() }
    private val origins = list(RowKind.Origins) { catalog.listOrigins() }

    private val byKind =
        mapOf(
            RowKind.Beans.name to beans,
            RowKind.Roasters.name to roasters,
            RowKind.Grinders.name to grinders,
            RowKind.Brewers.name to brewers,
            RowKind.FlavorTags.name to flavorTags,
            RowKind.Origins.name to origins,
        )

    /** Null for what is the user's own, which is never asked for. */
    private fun listOf(part: DataPart): Remembered<JsonRows>? =
        when (part) {
            DataPart.Beans -> beans
            DataPart.Roasters -> roasters
            DataPart.GrinderModels -> grinders
            DataPart.BrewerModels -> brewers
            DataPart.FlavorTags -> flavorTags
            DataPart.Origins -> origins
            DataPart.Bags,
            DataPart.Brews,
            DataPart.OwnGrinders,
            DataPart.OwnBrewers,
            DataPart.Methods,
            DataPart.Recipes -> null
        }

    override fun <T> rows(kind: RowKind<T>): Flow<Stored<List<T>>> =
        byKind[kind.name]?.stored?.map { stored ->
            stored.map { rows ->
                rows.values.map { rowJson.decodeFromString(kind.serializer, it) }
            }
        } ?: flowOf(Stored(emptyList(), isComplete = false))

    override suspend fun put(
        kind: RowKind<*>,
        id: String,
        body: String,
    ): Either<DomainError, Unit> = edit(kind) { sender.put(kind, id, body) {} }

    override suspend fun delete(kind: RowKind<*>, id: String): Either<DomainError, Unit> =
        edit(kind) { sender.delete(kind, id) }

    private suspend fun edit(
        kind: RowKind<*>,
        send: suspend () -> Either<DomainError, Unit>,
    ): Either<DomainError, Unit> {
        val edited =
            byKind[kind.name]
                ?: return DomainError.Unexpected(
                        UnsupportedOperationException("${kind.name} is not in the catalog")
                    )
                    .left()
        return send().onRight { edited.refresh() }
    }

    override suspend fun refresh(parts: Set<DataPart>): Map<DataPart, DomainError> =
        coroutineScope {
            parts
                .map { part ->
                    async { listOf(part)?.refresh()?.leftOrNull()?.let { part to it } }
                }
                .awaitAll()
                .filterNotNull()
                .toMap()
        }

    override suspend fun refreshBean(id: BeanId): Either<DomainError, Unit> =
        refreshRow(RowKind.Beans, beans, id.value) { catalog.getBean(id.value) }

    override suspend fun refreshRoaster(id: RoasterId): Either<DomainError, Unit> =
        refreshRow(RowKind.Roasters, roasters, id.value) { catalog.getRoaster(id.value) }

    /** Forgets everything, because another user may log in. */
    fun clear() = byKind.values.forEach { it.clear() }

    private suspend fun <T : Any> refreshRow(
        kind: RowKind<T>,
        rows: Remembered<JsonRows>,
        id: String,
        load: suspend () -> HttpResponse<T>,
    ): Either<DomainError, Unit> =
        apiCall(load) { kind.toJson(it) }
            .onLeft { if (it == DomainError.NotFound) rows.update { all -> all - id } }
            .map { row -> rows.update { all -> all + row } }

    private fun <T> list(
        kind: RowKind<T>,
        load: suspend () -> HttpResponse<List<T>>,
    ): Remembered<JsonRows> =
        Remembered(emptyMap()) { apiCall(load) { rows -> rows.associate(kind::toJson) } }
}

private fun <T> RowKind<T>.toJson(row: T): Pair<String, String> =
    id(row) to rowJson.encodeToString(serializer, row)
