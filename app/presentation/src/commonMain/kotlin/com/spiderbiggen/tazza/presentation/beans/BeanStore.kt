package com.spiderbiggen.tazza.presentation.beans

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.ImageRepository
import com.spiderbiggen.tazza.domain.repositories.Refresher
import com.spiderbiggen.tazza.domain.usecases.ObserveBeanDetail
import com.spiderbiggen.tazza.domain.usecases.SaveBean
import com.spiderbiggen.tazza.presentation.photos.deleteReplaced
import com.spiderbiggen.tazza.presentation.refreshWithBean
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Where the bean form reads and writes the bean itself, and its photo in [images]. */
internal class BeanStore(
    private val observeBeanDetail: ObserveBeanDetail,
    private val refresher: Refresher,
    private val saveBean: SaveBean,
    private val beans: BeanRepository,
    val images: ImageRepository,
) {
    /**
     * The form with the values of an existing bean. It is null while the name of the roaster is not
     * there, because saving the form would then take the roaster off the bean.
     */
    fun observe(id: BeanId): Flow<Stored<BeanForm?>> =
        observeBeanDetail(id).map { stored ->
            val detail = stored.value
            if (detail?.bean?.roasterId != null && detail.roasterName == null)
                Stored(null, isComplete = false)
            else stored.map { it?.bean?.toForm(it.roasterName) }
        }

    /** Asks the server for newer values, and gives why it could not give those. */
    suspend fun refresh(id: BeanId): Map<DataPart, DomainError> =
        refresher.refreshWithBean(id, setOf(DataPart.Roasters))

    /** Stores the bean, after its roaster when that is new. */
    suspend fun save(form: BeanForm, ids: NewBeanIds): Either<DomainError, Unit> =
        saveBean(form.toBean(ids), form.toNewRoaster(ids)).onRight {
            images.deleteReplaced(form.photo)
        }

    /** Deletes the bean, and the photos it had. */
    suspend fun delete(id: BeanId, form: BeanForm): Either<DomainError, Unit> =
        beans.deleteBean(id).onRight { images.deleteReplaced(form.photo.with(null)) }
}
