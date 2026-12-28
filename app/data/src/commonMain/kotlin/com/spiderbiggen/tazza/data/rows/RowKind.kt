package com.spiderbiggen.tazza.data.rows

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

/** How rows are kept and sent. A newer server may send more than the app knows. */
internal val rowJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}

/** Whose rows those of a kind are. */
internal enum class RowOwner {
    /** Of the user. */
    User,
    /** Of everyone. Others see a change, and only the server knows if a row can go. */
    Everyone,
    /** Of the app, so nobody can write them. */
    App,
}

/**
 * Rows of one type, of this [owner]. The [name] of the user's own rows is what a sync calls them
 * when they are deleted. Rows that the app can write have a [path], which is followed by their id
 * and [pathEnd].
 */
internal class RowKind<T>(
    val name: String,
    val serializer: KSerializer<T>,
    val path: String? = null,
    val pathEnd: String = "",
    val owner: RowOwner = RowOwner.User,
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

        val SharedRecipes =
            RowKind("shared_recipe", Recipe.serializer(), owner = RowOwner.App) { it.id }
        val SharedMethods =
            RowKind("shared_method", Method.serializer(), owner = RowOwner.App) { it.id }
        val Beans =
            RowKind("bean", Bean.serializer(), "/api/v1/beans", owner = RowOwner.Everyone) { it.id }
        val Roasters =
            RowKind(
                "roaster",
                Roaster.serializer(),
                "/api/v1/roasters",
                owner = RowOwner.Everyone,
            ) {
                it.id
            }
        val Grinders =
            RowKind(
                "grinder",
                Grinder.serializer(),
                "/api/v1/grinders",
                owner = RowOwner.Everyone,
            ) {
                it.id
            }
        val Brewers =
            RowKind("brewer", Brewer.serializer(), "/api/v1/brewers", owner = RowOwner.Everyone) {
                it.id
            }
        val FlavorTags =
            RowKind("flavor_tag", FlavorTag.serializer(), owner = RowOwner.Everyone) { it.id }
        val Origins =
            RowKind("origin", Origin.serializer(), owner = RowOwner.Everyone) {
                "${it.country}/${it.region.orEmpty()}"
            }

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
