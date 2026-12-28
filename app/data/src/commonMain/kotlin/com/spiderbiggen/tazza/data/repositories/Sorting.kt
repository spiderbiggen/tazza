package com.spiderbiggen.tazza.data.repositories

/** Like the API sorts the catalog. */
internal fun <T> List<T>.sortedByName(name: (T) -> String): List<T> =
    sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER, name))
