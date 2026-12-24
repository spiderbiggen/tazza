package com.spiderbiggen.tazza.domain.models

/**
 * True when both texts are the same barcode. Leading zeros do not count: a code of 12 digits is the
 * same as one of 13 that starts with a zero.
 */
fun isSameBarcode(first: String, second: String): Boolean =
    first.trim().trimStart('0') == second.trim().trimStart('0')
