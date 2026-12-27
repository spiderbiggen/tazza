package com.spiderbiggen.tazza.domain.models

/** A coffee roaster in the shared catalog, added by [createdBy]. */
data class Roaster(
    val id: RoasterId,
    val name: String,
    val country: String?,
    val website: String?,
    val createdBy: UserId? = null,
    val logo: ImageId? = null,
)
