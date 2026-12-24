package com.spiderbiggen.tazza.domain.models

import kotlin.jvm.JvmInline

/** Identifier of a [User]. */
@JvmInline value class UserId(val value: String)

/** Identifier of a [Roaster]. */
@JvmInline value class RoasterId(val value: String)

/** Identifier of a [Bean]. */
@JvmInline value class BeanId(val value: String)

/** Stable slug of a [FlavorTag], for example `nutty_cocoa`. */
@JvmInline value class FlavorTagId(val value: String)

/** Identifier of a brew [Method]. */
@JvmInline value class MethodId(val value: String)

/** Identifier of a shared [GrinderModel]. */
@JvmInline value class GrinderModelId(val value: String)

/** Identifier of a [UserGrinder]. */
@JvmInline value class UserGrinderId(val value: String)

/** Identifier of a [Brew]. */
@JvmInline value class BrewId(val value: String)

/** Identifier of a [Bag]. */
@JvmInline value class BagId(val value: String)

/** Identifier of a shared [BrewerModel]. */
@JvmInline value class BrewerModelId(val value: String)

/** Identifier of a [UserBrewer]. */
@JvmInline value class UserBrewerId(val value: String)

/** Identifier of a [Recipe]. */
@JvmInline value class RecipeId(val value: String)

/** Identifier of a stored photo. */
@JvmInline value class ImageId(val value: String)
