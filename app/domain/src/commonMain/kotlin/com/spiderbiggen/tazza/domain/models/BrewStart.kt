package com.spiderbiggen.tazza.domain.models

/**
 * What logging a brew starts from, for each of the [methods]. [selectedMethod] is the one of the
 * latest brew with the bean, or else one the user has a brewer for. [bags] are the open bags of the
 * bean, and [selectedBag] the one the coffee probably comes from. [brews] are those with the bean,
 * newest first, [finishedBags] its other bags and [brewers] all of the user, for `toCorrect`, which
 * also fills in [deleted].
 */
data class BrewStart(
    val beanName: String,
    val methods: List<MethodStart>,
    val selectedMethod: MethodId,
    val bags: List<Bag> = emptyList(),
    val selectedBag: BagId? = null,
    val brews: List<Brew> = emptyList(),
    val finishedBags: List<Bag> = emptyList(),
    val brewers: List<OwnBrewer> = emptyList(),
    val deleted: DeletedReferences = DeletedReferences(),
)

/**
 * What a brew with one [method] starts from. [selectedGrinder] is the grinder of the latest such
 * brew with the bean, or the user's only one; it is null when the user has to choose or has no
 * grinder. [brewers] are the user's own for this method, and [selectedBrewer] is the one of the
 * latest such brew, or the only one.
 */
data class MethodStart(
    val method: Method,
    val grinders: List<GrinderStart>,
    val selectedGrinder: UserGrinderId?,
    val brewers: List<OwnBrewer> = emptyList(),
    val selectedBrewer: UserBrewerId? = null,
)

/**
 * One of the user's grinders, with the [grind] and [doseG] of the latest brew with the bean, method
 * and this grinder, or with another bean when there is none. Brews from before the last calibration
 * do not count for [grind], because their number no longer means the same. [fine] is set when the
 * grinder has a fine dial. [nudge] is for this bean only and leaves [grind] as it is.
 */
data class GrinderStart(
    val id: UserGrinderId,
    val name: String,
    val main: DialRange,
    val fine: DialRange?,
    val grind: GrindSetting?,
    val doseG: Double?,
    val nudge: GrindNudge? = null,
)

/**
 * What a brew refers to that the user no longer has. Only its id is known, so the [BrewStart] has a
 * nameless one in its place, which the brew can keep.
 */
data class DeletedReferences(
    val grinder: UserGrinderId? = null,
    val bag: BagId? = null,
    val brewer: UserBrewerId? = null,
    val method: MethodId? = null,
)
