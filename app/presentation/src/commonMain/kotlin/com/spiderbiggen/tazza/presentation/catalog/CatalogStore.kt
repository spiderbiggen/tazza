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
import com.spiderbiggen.tazza.domain.repositories.BrewerRepository
import com.spiderbiggen.tazza.domain.repositories.GrinderRepository
import com.spiderbiggen.tazza.domain.repositories.ImageRepository
import com.spiderbiggen.tazza.domain.repositories.ModelRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import com.spiderbiggen.tazza.presentation.photos.PhotoForm
import com.spiderbiggen.tazza.presentation.photos.deleteReplaced

/** Where the catalog form reads and writes, so it is the same for every kind. */
internal interface CatalogStore {
    /** What the form for a new row starts with. */
    val newForm: CatalogForm

    /** The values of the row with this [id], or [DomainError.NotFound]. */
    suspend fun load(id: String): Either<DomainError, CatalogForm>

    /** True when the [form] can be stored. */
    fun isComplete(form: CatalogForm): Boolean

    /** Stores a complete [form] under this [id]. */
    suspend fun save(id: String, form: CatalogForm): Either<DomainError, Unit>

    /** Deletes the row with this [id], whose values are in the [form]. */
    suspend fun delete(id: String, form: CatalogForm): Either<DomainError, Unit>
}

internal class RoasterStore(
    private val roasters: RoasterRepository,
    private val images: ImageRepository,
) : CatalogStore {
    override val newForm = CatalogForm()

    override suspend fun load(id: String) = roasters.getRoaster(RoasterId(id)).map { it.toForm() }

    override fun isComplete(form: CatalogForm) = form.toRoaster("") != null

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

    override suspend fun load(id: String) =
        grinders.getModels().flatMap { all ->
            all.find { it.id.value == id }?.toForm()?.right() ?: DomainError.NotFound.left()
        }

    override fun isComplete(form: CatalogForm) = form.toGrinder("") != null

    override suspend fun save(id: String, form: CatalogForm) =
        form.toGrinder(id).orIncomplete().flatMap { models.saveGrinder(it) }

    override suspend fun delete(id: String, form: CatalogForm) =
        models.deleteGrinder(GrinderModelId(id))
}

internal class BrewerModelStore(
    private val brewers: BrewerRepository,
    private val models: ModelRepository,
) : CatalogStore {
    override val newForm = CatalogForm()

    override suspend fun load(id: String) =
        brewers.getModels().flatMap { all ->
            all.find { it.id.value == id }?.toForm()?.right() ?: DomainError.NotFound.left()
        }

    override fun isComplete(form: CatalogForm) = form.toBrewer("") != null

    override suspend fun save(id: String, form: CatalogForm) =
        form.toBrewer(id).orIncomplete().flatMap { models.saveBrewer(it) }

    override suspend fun delete(id: String, form: CatalogForm) =
        models.deleteBrewer(BrewerModelId(id))
}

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
