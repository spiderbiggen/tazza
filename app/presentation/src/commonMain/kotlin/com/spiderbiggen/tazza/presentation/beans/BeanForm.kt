package com.spiderbiggen.tazza.presentation.beans

import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.FlavorTagId
import com.spiderbiggen.tazza.domain.models.RoastLevel
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.presentation.PersistentSetSerializer
import com.spiderbiggen.tazza.presentation.components.commaSeparated
import com.spiderbiggen.tazza.presentation.components.trimmedOrNull
import com.spiderbiggen.tazza.presentation.photos.PhotoForm
import com.spiderbiggen.tazza.presentation.toggle
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.serialization.Serializable

/**
 * What the user entered, as typed. It is saved as a whole, so it survives the system ending the
 * app.
 *
 * [lastChoice] is the roaster chosen last, which counts only while [roaster] still has its name.
 * [otherRoastLevel] is a stored level that the app does not know, which counts while no other is
 * chosen. [ids] is set by the first attempt to save, and [isStarted] once the values of an existing
 * bean are filled in.
 */
@Serializable
internal data class BeanForm(
    val name: String = "",
    val roaster: String = "",
    val lastChoice: RoasterChoice? = null,
    val origin: String = "",
    val process: String = "",
    val variety: String = "",
    val roastLevel: RoastLevel? = null,
    @Serializable(with = PersistentSetSerializer::class)
    val flavorTags: PersistentSet<FlavorTagId> = persistentSetOf(),
    val flavorNotes: String = "",
    val isBlend: Boolean = false,
    val barcode: String = "",
    val otherRoastLevel: String? = null,
    val ids: NewBeanIds? = null,
    val isStarted: Boolean = false,
    val photo: PhotoForm = PhotoForm(),
)

/** A roaster the user chose by [name]. Its [id] is null when it has to be added. */
@Serializable internal data class RoasterChoice(val name: String, val id: RoasterId?)

/** The ids for the bean and a new roaster, the same on every attempt to save them. */
@Serializable internal data class NewBeanIds(val bean: BeanId, val roaster: RoasterId)

/** What to offer for the typed roaster: [existing] ones, and adding it when [canAdd]. */
internal data class RoasterSuggestions(val existing: List<Roaster>, val canAdd: Boolean)

/** The chosen roaster, or null when none is chosen or the text was changed since. */
internal val BeanForm.chosenRoaster: RoasterChoice?
    get() = lastChoice?.takeIf { it.name.trim() == roaster.trim() }

/** True when there is text for which no roaster was chosen. */
internal val BeanForm.needsRoasterChoice: Boolean
    get() = roaster.isNotBlank() && chosenRoaster == null

internal val BeanForm.canSave: Boolean
    get() = name.isNotBlank() && !needsRoasterChoice

/** Chooses a [choice], and shows its name as the text. */
internal fun BeanForm.withRoaster(choice: RoasterChoice): BeanForm =
    copy(roaster = choice.name, lastChoice = choice)

/** Adds or removes the flavour tag with this [id]. */
internal fun BeanForm.toggleTag(id: FlavorTagId): BeanForm =
    copy(flavorTags = flavorTags.toggle(id))

/** Matches what is typed against [roasters], with an equal name first. */
internal fun BeanForm.roasterSuggestions(roasters: List<Roaster>): RoasterSuggestions {
    if (!needsRoasterChoice) return RoasterSuggestions(emptyList(), canAdd = false)
    val typed = roaster.trim()
    val (equal, others) =
        roasters
            .filter { it.name.contains(typed, ignoreCase = true) }
            .partition { it.name.trim().equals(typed, ignoreCase = true) }
    return RoasterSuggestions((equal + others).take(MAX_SUGGESTIONS), canAdd = equal.isEmpty())
}

/** The bean to store under these [ids]. The id of a new roaster is not in it yet. */
internal fun BeanForm.toBean(ids: NewBeanIds): Bean =
    Bean(
        id = ids.bean,
        roasterId = chosenRoaster?.id,
        name = name.trim(),
        originCountry = origin.trimmedOrNull(),
        process = process.trimmedOrNull(),
        variety = variety.trimmedOrNull(),
        roastLevel = roastLevel,
        flavorNotes = flavorNotes.commaSeparated(),
        flavorTags = flavorTags.toList(),
        isBlend = isBlend,
        barcode = barcode.trimmedOrNull(),
        otherRoastLevel = otherRoastLevel,
        photo = photo.image,
    )

/** The form with the values of this bean, whose roaster has the name [roasterName]. */
internal fun Bean.toForm(roasterName: String?): BeanForm =
    BeanForm(
        name = name,
        roaster = roasterName.orEmpty(),
        lastChoice = roasterName?.let { RoasterChoice(it, roasterId) },
        origin = originCountry.orEmpty(),
        process = process.orEmpty(),
        variety = variety.orEmpty(),
        roastLevel = roastLevel,
        flavorTags = flavorTags.toPersistentSet(),
        flavorNotes = flavorNotes.joinToString(", "),
        isBlend = isBlend,
        barcode = barcode.orEmpty(),
        otherRoastLevel = otherRoastLevel,
        isStarted = true,
        photo = PhotoForm(photo?.value),
    )

/** The roaster to store before the bean, or null when none has to be added. */
internal fun BeanForm.toNewRoaster(ids: NewBeanIds): Roaster? =
    chosenRoaster
        ?.takeIf { it.id == null }
        ?.let { Roaster(ids.roaster, it.name, country = null, website = null) }

private const val MAX_SUGGESTIONS = 5
