package com.spiderbiggen.tazza.data.offline

import com.spiderbiggen.tazza.data.api.model.Bag
import com.spiderbiggen.tazza.data.api.model.Bean
import com.spiderbiggen.tazza.data.api.model.Brew
import com.spiderbiggen.tazza.data.api.model.Brewer
import com.spiderbiggen.tazza.data.api.model.FlavorTag
import com.spiderbiggen.tazza.data.api.model.Grinder
import com.spiderbiggen.tazza.data.api.model.GrinderReferences
import com.spiderbiggen.tazza.data.api.model.Method
import com.spiderbiggen.tazza.data.api.model.Origin
import com.spiderbiggen.tazza.data.api.model.Recipe
import com.spiderbiggen.tazza.data.api.model.Roaster
import com.spiderbiggen.tazza.data.api.model.UserBrewer
import com.spiderbiggen.tazza.data.api.model.UserGrinder
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

/** How rows are written in a [LocalStore]. A newer server may send more than the app knows. */
internal val rowJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}

/**
 * Rows of one type. The [name] of the user's own rows is what a sync calls them when they are
 * deleted. Rows that the app can write have a [path], which is followed by their id and [pathEnd].
 * Others see the changes to rows that are [isShared], and only the server knows if one can go.
 */
internal class RowKind<T>(
    val name: String,
    val serializer: KSerializer<T>,
    val path: String? = null,
    val pathEnd: String = "",
    val isShared: Boolean = false,
    val id: (T) -> String,
) {
    fun pathOf(id: String): String = "$path/$id$pathEnd"

    companion object {
        val Bags = RowKind("bag", Bag.serializer(), "/api/v1/bags") { it.id }
        val Brews = RowKind("brew", Brew.serializer(), "/api/v1/brews") { it.id }
        val Recipes = RowKind("recipe", Recipe.serializer(), "/api/v1/me/recipes") { it.id }
        val Methods = RowKind("method", Method.serializer(), "/api/v1/me/methods") { it.id }
        val UserGrinders =
            RowKind("user_grinder", UserGrinder.serializer(), "/api/v1/me/grinders") { it.id }
        val UserBrewers =
            RowKind("user_brewer", UserBrewer.serializer(), "/api/v1/me/brewers") { it.id }
        val References =
            RowKind(
                "grind_references",
                GrinderReferences.serializer(),
                "/api/v1/me/grinders",
                "/references",
            ) {
                it.userGrinderId
            }

        val SharedRecipes = RowKind("shared_recipe", Recipe.serializer()) { it.id }
        val SharedMethods = RowKind("shared_method", Method.serializer()) { it.id }
        val Beans = RowKind("bean", Bean.serializer(), "/api/v1/beans", isShared = true) { it.id }
        val Roasters =
            RowKind("roaster", Roaster.serializer(), "/api/v1/roasters", isShared = true) { it.id }
        val Grinders =
            RowKind("grinder", Grinder.serializer(), "/api/v1/grinders", isShared = true) { it.id }
        val Brewers =
            RowKind("brewer", Brewer.serializer(), "/api/v1/brewers", isShared = true) { it.id }
        val FlavorTags = RowKind("flavor_tag", FlavorTag.serializer()) { it.id }
        val Origins =
            RowKind("origin", Origin.serializer()) { "${it.country}/${it.region.orEmpty()}" }

        /** The kinds that the app can write, by name. */
        val writable: Map<String, RowKind<*>> =
            listOf(
                    Bags,
                    Brews,
                    Recipes,
                    Methods,
                    UserGrinders,
                    UserBrewers,
                    References,
                    Beans,
                    Roasters,
                    Grinders,
                    Brewers,
                )
                .associateBy { it.name }
    }
}

/** The rows of this [kind]. Throws a `SerializationException` when the app cannot read one. */
internal suspend fun <T> LocalTransaction.read(kind: RowKind<T>): List<T> =
    rows(kind.name).map { rowJson.decodeFromString(kind.serializer, it) }

/** The row of this [kind] and [id]. Throws like [read]. */
internal suspend fun <T> LocalTransaction.find(kind: RowKind<T>, id: String): T? =
    row(kind.name, id)?.let { rowJson.decodeFromString(kind.serializer, it) }

/** Stores [rows], except those with an edit that waits: the device has the later version. */
internal suspend fun <T> LocalTransaction.store(kind: RowKind<T>, rows: List<T>) {
    val edited = edited(kind.name)
    rows
        .filter { kind.id(it) !in edited }
        .forEach { putRow(kind.name, kind.id(it), rowJson.encodeToString(kind.serializer, it)) }
}

/**
 * Like [store], and removes the rows that are not in [rows]. Mostly they are the same as before.
 */
internal suspend fun <T> LocalTransaction.replaceAll(kind: RowKind<T>, rows: List<T>) {
    val edited = edited(kind.name).mapNotNull { id -> row(kind.name, id)?.let { id to it } }
    if (get(StoredValue.LOADED + kind.name) == null) set(StoredValue.LOADED + kind.name, "true")
    if (get(StoredValue.UNREADABLE + kind.name) != null)
        set(StoredValue.UNREADABLE + kind.name, null)
    val json = rows.map { rowJson.encodeToString(kind.serializer, it) }
    if (edited.isEmpty() && rows(kind.name) == json) return
    removeRows(kind.name)
    store(kind, rows)
    edited.forEach { (id, json) -> putRow(kind.name, id, json) }
}

private suspend fun LocalTransaction.edited(kind: String): Set<String> =
    edits().filter { it.kind == kind }.map { it.rowId }.toSet()

/** Like the API sorts the catalog. */
internal fun <T> List<T>.sortedByName(name: (T) -> String): List<T> =
    sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER, name))
