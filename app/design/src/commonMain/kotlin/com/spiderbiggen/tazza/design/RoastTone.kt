package com.spiderbiggen.tazza.design

/**
 * Position on the roast scale as the design layer sees it, from [Light] to [Dark]. The declaration
 * order is the order on the scale. Presentation maps the domain roast level to this.
 */
enum class RoastTone {
    Light,
    MediumLight,
    Medium,
    MediumDark,
    Dark,
}
