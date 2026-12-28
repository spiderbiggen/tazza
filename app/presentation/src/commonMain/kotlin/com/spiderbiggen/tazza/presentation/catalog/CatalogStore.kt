package com.spiderbiggen.tazza.presentation.catalog

import arrow.core.Either
import arrow.core.flatMap
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BrewerModel
import com.spiderbiggen.tazza.domain.models.BrewerModelId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.GrinderModel
import com.spiderbiggen.tazza.domain.models.GrinderModelId
import com.spiderbiggen.tazza.domain.models.GrinderScale
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.ImageRepository
import com.spiderbiggen.tazza.domain.repositories.ModelRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import com.spiderbiggen.tazza.presentation.photos.PhotoForm
import com.spiderbiggen.tazza.presentation.photos.deleteReplaced
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Where the catalog form reads and writes, so it is the same for every kind. */
internal interface CatalogStore {
    /** What the form for a new row starts with. */
    val newForm: CatalogForm

    /** The values of the row with this [id], or null when it is not there. */
    fun observe(id: String): Flow<Stored<CatalogForm?>>

    /** Asks the server for newer values, and gives why it could not give those. */
    suspend fun refresh(id: String): Map<DataPart, DomainError>

    /** Stores a complete [form] under this [id]. */
    suspend fun save(id: String, form: CatalogForm): Either<DomainError, Unit>

    /** Deletes the row with this [id], whose values are in the [form]. */
    suspend fun delete(id: String, form: CatalogForm): Either<DomainError, Unit>
}

internal class RoasterStore(
    private val roasters: RoasterRepository,
    private val images: ImageRepository,
    private val refresher: Refresher,
) : CatalogStore {
    override val newForm = CatalogForm()

    override fun observe(id: String) =
        roasters.roasters().map { all -> all.formOf({ it.id.value == id }) { it.toForm() } }

    override suspend fun refresh(id: String) =
        refresher
            .refreshRoaster(RoasterId(id))
            .fold({ mapOf(DataPart.Roasters to it) }, { mapOf() })

    override suspend fun save(id: String, form: CatalogForm) =
        form
            .toRoaster(id)
            .orIncomplete()
            .flatMap { roasters.saveRoaster(it) }
            .onRight { images.deleteReplaced(form.photo) }

    override suspend fun delete(id: String, form: CatalogForm) =
        roasters.deleteRoaster(RoasterId(id)).onRight {
            images.deleteReplaced(form.photo.with(null))
        }
}

internal class GrinderModelStore(
    private val grinders: GrinderRepository,
    private val models: ModelRepository,
    private val refresher: Refresher,
) : CatalogStore {
    /** The values that fit most grinders. */
    override val newForm =
        CatalogForm(
            mapOf(
                CatalogField.MainMin to "0",
                CatalogField.MainStep to "1",
                CatalogField.FineMin to "0",
                CatalogField.FineStep to "1",
            )
        )

    override fun observe(id: String) =
        grinders.models().map { all -> all.formOf({ it.id.value == id }) { it.toForm() } }

    override suspend fun refresh(id: String) = refresher.refresh(setOf(DataPart.GrinderModels))

    override suspend fun save(id: String, form: CatalogForm) =
        form.toGrinder(id).orIncomplete().flatMap { models.saveGrinder(it) }

    override suspend fun delete(id: String, form: CatalogForm) =
        models.deleteGrinder(GrinderModelId(id))
}

internal class BrewerModelStore(
    private val brewers: BrewerRepository,
    private val models: ModelRepository,
    private val refresher: Refresher,
) : CatalogStore {
    override val newForm = CatalogForm()

    override fun observe(id: String) =
        brewers.models().map { all -> all.formOf({ it.id.value == id }) { it.toForm() } }

    override suspend fun refresh(id: String) = refresher.refresh(setOf(DataPart.BrewerModels))

    override suspend fun save(id: String, form: CatalogForm) =
        form.toBrewer(id).orIncomplete().flatMap { models.saveBrewer(it) }

    override suspend fun delete(id: String, form: CatalogForm) =
        models.deleteBrewer(BrewerModelId(id))
}

/** The form of the row that [isWanted], for which the other rows do not have to be there. */
private fun <T> Stored<List<T>>.formOf(
    isWanted: (T) -> Boolean,
    toForm: (T) -> CatalogForm,
): Stored<CatalogForm?> {
    val form = value.find(isWanted)?.let(toForm)
    return Stored(form, isComplete || form != null)
}

/** True when the form can be stored as a row of this [kind]. */
internal fun CatalogForm.isComplete(kind: CatalogKind): Boolean =
    when (kind) {
        CatalogKind.Roaster -> toRoaster("")
        CatalogKind.Grinder -> toGrinder("")
        CatalogKind.Brewer -> toBrewer("")
    } != null

private fun <T : Any> T?.orIncomplete(): Either<DomainError, T> =
    this?.right() ?: DomainError.Invalid("The form is not complete").left()

private fun CatalogForm.toRoaster(id: String): Roaster? =
    optional(CatalogField.Name)?.let {
        Roaster(
            RoasterId(id),
            it,
            optional(CatalogField.Country),
            optional(CatalogField.Website),
            logo = photo.image,
        )
    }

private fun CatalogForm.toGrinder(id: String): GrinderModel? {
    val brand = optional(CatalogField.Brand)
    val name = optional(CatalogField.Name)
    val main = dial(CatalogField.MainMin, CatalogField.MainMax, CatalogField.MainStep)
    val fine =
        if (scale == GrinderScale.CoarseFine)
            dial(CatalogField.FineMin, CatalogField.FineMax, CatalogField.FineStep)
        else null
    val hasDials = main != null && (scale != GrinderScale.CoarseFine || fine != null)
    return if (brand == null || name == null || !hasDials) null
    else
        GrinderModel(
            GrinderModelId(id),
            brand,
            name,
            finerIs,
            main,
            fine,
            aliases,
            scale,
            burrTag,
        )
}

private fun CatalogForm.toBrewer(id: String): BrewerModel? {
    val brand = optional(CatalogField.Brand)
    val name = optional(CatalogField.Name)
    val isNamed = brand != null && name != null
    return if (!isNamed || category == null || tempControl == null) null
    else
        BrewerModel(
            BrewerModelId(id),
            brand,
            name,
            category,
            tempControl,
            aliases,
            optional(CatalogField.Notes),
        )
}

private fun Roaster.toForm() =
    startedForm(
            CatalogField.Name to name,
            CatalogField.Country to country,
            CatalogField.Website to website,
        )
        .copy(photo = PhotoForm(logo?.value))

private fun GrinderModel.toForm() =
    startedForm(
            CatalogField.Brand to brand,
            CatalogField.Name to name,
            CatalogField.Aliases to aliases.joinToString(", "),
            CatalogField.MainMin to main.min.toText(),
            CatalogField.MainMax to main.max.toText(),
            CatalogField.MainStep to main.step.toText(),
            CatalogField.FineMin to fine?.min?.toText(),
            CatalogField.FineMax to fine?.max?.toText(),
            CatalogField.FineStep to fine?.step?.toText(),
        )
        .copy(scale = scale, finerIs = finerIs, burrTag = burrTag)

private fun BrewerModel.toForm() =
    startedForm(
            CatalogField.Brand to brand,
            CatalogField.Name to name,
            CatalogField.Aliases to aliases.joinToString(", "),
            CatalogField.Notes to notes,
        )
        .copy(category = category, tempControl = tempControl)

private fun startedForm(vararg texts: Pair<CatalogField, String?>) =
    CatalogForm(
        texts.mapNotNull { (field, text) -> text?.let { field to it } }.toMap(),
        isStarted = true,
    )

/** With every decimal, so a setting that is not changed is stored again as it was. */
private fun Double.toText(): String = toString().removeSuffix(".0")
