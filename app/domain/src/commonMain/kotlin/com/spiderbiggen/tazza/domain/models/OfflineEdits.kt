package com.spiderbiggen.tazza.domain.models

/**
 * What became of the edits that the user made without the server: how many are still [waiting] to
 * be sent, and how many it [refused] since the user last looked.
 */
data class OfflineEdits(val waiting: Int = 0, val refused: Int = 0)
