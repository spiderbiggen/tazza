package com.spiderbiggen.tazza.domain.catalog

import kotlin.jvm.JvmInline

/** Identifier of a [Roaster]. */
@JvmInline value class RoasterId(val value: String)

/** Identifier of a [Bean]. */
@JvmInline value class BeanId(val value: String)

/** Stable slug of a [FlavorTag], for example `nutty_cocoa`. */
@JvmInline value class FlavorTagId(val value: String)
