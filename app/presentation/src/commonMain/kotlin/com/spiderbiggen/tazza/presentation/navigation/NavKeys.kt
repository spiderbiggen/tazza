package com.spiderbiggen.tazza.presentation.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.MethodId
import com.spiderbiggen.tazza.domain.models.RecipeId
import com.spiderbiggen.tazza.domain.models.UserGrinderId
import com.spiderbiggen.tazza.presentation.brews.BrewPlan
import com.spiderbiggen.tazza.presentation.catalog.CatalogKind
import com.spiderbiggen.tazza.presentation.gear.GearKind
import com.spiderbiggen.tazza.presentation.timer.TimerSetup
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

/** What to brew now and how, where the app starts. */
@Serializable internal data object HomeKey : NavKey

/** The shared catalog. */
@Serializable internal data object CatalogKey : NavKey

/** The detail screen of the bean with this [id]. */
@Serializable internal data class BeanDetailKey(val id: BeanId) : NavKey

/**
 * The form to log a brew with the bean with this [beanId], from the bag with this [bagId]. It
 * starts with [plan] if there is one. With a [brewId] it is to correct that brew.
 */
@Serializable
internal data class LogBrewKey(
    val beanId: BeanId,
    val bagId: BagId? = null,
    val plan: BrewPlan? = null,
    val brewId: BrewId? = null,
) : NavKey

/** What was logged of the brew with this [brewId], which is of the bean with this [beanId]. */
@Serializable internal data class BrewDetailKey(val beanId: BeanId, val brewId: BrewId) : NavKey

/** The timer for [setup], with the bean and bag that the brew is logged for. */
@Serializable
internal data class TimerKey(val beanId: BeanId, val bagId: BagId, val setup: TimerSetup) : NavKey

/** The user's own bags. */
@Serializable internal data object BagListKey : NavKey

/** The screen of the bag with this [id]. */
@Serializable internal data class BagDetailKey(val id: BagId) : NavKey

/** The choice of the bean to add a bag of. */
@Serializable internal data object ChooseBeanKey : NavKey

/** The form for a new bag of the bean with this [beanId], or to correct the one with [bagId]. */
@Serializable internal data class BagFormKey(val beanId: BeanId, val bagId: BagId? = null) : NavKey

/** The login of the user, with the export and the logout. */
@Serializable internal data object AccountKey : NavKey

/** The choice of what to add to the shared catalog. */
@Serializable internal data object AddToCatalogKey : NavKey

/** The form for the shared row of this [kind] with this [id], which [isNew] or exists. */
@Serializable
internal data class CatalogFormKey(val kind: CatalogKind, val id: String, val isNew: Boolean) :
    NavKey

/** Adding the beans of a shop to the shared catalog. */
@Serializable internal data object ShopImportKey : NavKey

/**
 * The form for the bean with this [id], or for a new one when that is null. A new one starts with
 * the [barcode] of a scanned bag or the [name] that was searched for, if there is one.
 */
@Serializable
internal data class BeanFormKey(
    val id: BeanId? = null,
    val barcode: String? = null,
    val name: String? = null,
) : NavKey

/** The user's own grinders and brewers. */
@Serializable internal data object GearKey : NavKey

/**
 * The form for the user's own grinder or brewer with this [id], which [isNew] or exists. A new one
 * starts with the model with this [modelId] if there is one.
 */
@Serializable
internal data class GearFormKey(
    val kind: GearKind,
    val id: String,
    val isNew: Boolean,
    val modelId: String? = null,
) : NavKey

/** The usual settings of the user's grinder with this [id]. */
@Serializable internal data class GrindSettingsKey(val id: UserGrinderId) : NavKey

/** The user's own recipes and the built-in ones. */
@Serializable internal data object RecipeListKey : NavKey

/**
 * The form for the user's own recipe with this [id], which [isNew] or exists. A new one starts with
 * the values of the recipe [copyOf], or else with the method with this [methodId].
 */
@Serializable
internal data class RecipeFormKey(
    val id: RecipeId,
    val isNew: Boolean,
    val copyOf: RecipeId? = null,
    val methodId: MethodId? = null,
) : NavKey

/** The form for the user's own brew method with this [id], which [isNew] or exists. */
@Serializable internal data class MethodFormKey(val id: MethodId, val isNew: Boolean) : NavKey

/**
 * The login screen. After a login it makes place for [continueTo], or for the screen below it when
 * that is null.
 */
@Serializable internal data class LoginKey(val continueTo: NavKey? = null) : NavKey

/**
 * How the back stack is saved. Every key must be registered here: Wasm has no reflection to find
 * its serializer.
 */
internal val navConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(HomeKey::class)
            subclass(CatalogKey::class)
            subclass(BeanDetailKey::class)
            subclass(LogBrewKey::class)
            subclass(BrewDetailKey::class)
            subclass(TimerKey::class)
            subclass(BagListKey::class)
            subclass(BagDetailKey::class)
            subclass(ChooseBeanKey::class)
            subclass(BagFormKey::class)
            subclass(AddToCatalogKey::class)
            subclass(CatalogFormKey::class)
            subclass(ShopImportKey::class)
            subclass(BeanFormKey::class)
            subclass(GearKey::class)
            subclass(GearFormKey::class)
            subclass(GrindSettingsKey::class)
            subclass(RecipeListKey::class)
            subclass(RecipeFormKey::class)
            subclass(MethodFormKey::class)
            subclass(AccountKey::class)
            subclass(LoginKey::class)
        }
    }
}
