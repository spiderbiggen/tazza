package com.spiderbiggen.tazza.presentation

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** An id for a new row: a UUIDv7, like the API expects. */
@OptIn(ExperimentalUuidApi::class) internal fun newId(): String = Uuid.generateV7().toString()
