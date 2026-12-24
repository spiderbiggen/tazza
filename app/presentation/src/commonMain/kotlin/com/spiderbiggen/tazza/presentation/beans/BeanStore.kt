package com.spiderbiggen.tazza.presentation.beans

import arrow.core.Either
import arrow.core.flatMap
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.ImageRepository
import com.spiderbiggen.tazza.domain.usecases.GetBeanDetail
import com.spiderbiggen.tazza.domain.usecases.SaveBean
import com.spiderbiggen.tazza.presentation.photos.deleteReplaced

/** Where the bean form reads and writes the bean itself, and its photo in [images]. */
internal class BeanStore(
    private val getBeanDetail: GetBeanDetail,
    private val saveBean: SaveBean,
    private val beans: BeanRepository,
    val images: ImageRepository,
) {
    /**
     * The form with the values of an existing bean. It fails when the name of the roaster is not
     * known, because saving the form would then take the roaster off the bean.
     */
    suspend fun load(id: BeanId): Either<DomainError, BeanForm> =
        getBeanDetail(id).flatMap { (bean, roasterName) ->
            if (bean.roasterId != null && roasterName == null) DomainError.Unavailable().left()
            else bean.toForm(roasterName).right()
        }

    /** Stores the bean, after its roaster when that is new. */
    suspend fun save(form: BeanForm, ids: NewBeanIds): Either<DomainError, Unit> =
        saveBean(form.toBean(ids), form.toNewRoaster(ids)).onRight {
            images.deleteReplaced(form.photo)
        }

    /** Deletes the bean, and the photos it had. */
    suspend fun delete(id: BeanId, form: BeanForm): Either<DomainError, Unit> =
        beans.deleteBean(id).onRight { images.deleteReplaced(form.photo.with(null)) }
}
