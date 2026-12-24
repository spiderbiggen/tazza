package com.spiderbiggen.tazza.presentation.beans

import com.spiderbiggen.tazza.domain.models.Origin

private const val MAX_ORIGINS = 5
private const val ACCENTED = "áãéíñóôú"
private const val PLAIN = "aaeinoou"

/** For example "Yirgacheffe, Ethiopia". */
internal val Origin.fullName: String
    get() = listOfNotNull(region, country).joinToString(", ")

/** The [origins] with every word that is typed, or none once a country is filled in. */
internal fun BeanForm.originSuggestions(origins: List<Origin>): List<Origin> {
    val typed = origin.simplified().trim()
    val isCountry = origins.any { it.country.simplified() == typed }
    if (typed.isEmpty() || isCountry) return emptyList()
    val words = typed.split(' ', ',').filter { it.isNotEmpty() }
    return origins
        .filter { origin -> words.all { it in origin.fullName.simplified() } }
        .take(MAX_ORIGINS)
}

/** In lower case and without accents. */
private fun String.simplified(): String =
    lowercase()
        .map { letter -> ACCENTED.indexOf(letter).let { if (it < 0) letter else PLAIN[it] } }
        .joinToString("")
