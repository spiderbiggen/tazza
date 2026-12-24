package com.spiderbiggen.tazza.presentation.components

/** What was typed, or null when that is nothing. */
internal fun String.trimmedOrNull(): String? = trim().ifEmpty { null }

/** The items of a list that was typed with commas. */
internal fun String.commaSeparated(): List<String> =
    split(',').map(String::trim).filter(String::isNotEmpty)
