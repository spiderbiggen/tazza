package com.spiderbiggen.tazza.domain.models

import kotlin.jvm.JvmInline
import kotlinx.serialization.Serializable

/** Identifier of a [User]. */
@JvmInline @Serializable value class UserId(val value: String)

/** Identifier of a [Roaster]. */
@JvmInline @Serializable value class RoasterId(val value: String)

/** Identifier of a [Bean]. */
@JvmInline @Serializable value class BeanId(val value: String)

/** Stable slug of a [FlavorTag], for example `nutty_cocoa`. */
@JvmInline @Serializable value class FlavorTagId(val value: String)

/** Identifier of a brew [Method]. */
@JvmInline @Serializable value class MethodId(val value: String)

/** Identifier of a shared [GrinderModel]. */
@JvmInline @Serializable value class GrinderModelId(val value: String)

/** Identifier of a [UserGrinder]. */
@JvmInline @Serializable value class UserGrinderId(val value: String)

/** Identifier of a [Brew]. */
@JvmInline @Serializable value class BrewId(val value: String)

/** Identifier of a [Bag]. */
@JvmInline @Serializable value class BagId(val value: String)

/** Identifier of a shared [BrewerModel]. */
@JvmInline @Serializable value class BrewerModelId(val value: String)

/** Identifier of a [UserBrewer]. */
@JvmInline @Serializable value class UserBrewerId(val value: String)

/** Identifier of a [Recipe]. */
@JvmInline @Serializable value class RecipeId(val value: String)

/** Identifier of a stored photo. */
@JvmInline @Serializable value class ImageId(val value: String)
