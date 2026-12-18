package com.spiderbiggen.tazza.domain.models

/**
 * How far a bean is roasted, from [Light] to [Dark]. The declaration order is the order on the
 * roast scale.
 */
enum class RoastLevel {
    Light,
    MediumLight,
    Medium,
    MediumDark,
    Dark,
}
