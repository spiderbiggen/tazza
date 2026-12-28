package com.spiderbiggen.tazza.domain.usecases

import com.spiderbiggen.tazza.domain.models.BeanDetail
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.DataPart
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * One bean with its roaster and flavour tag names, or null while it is not there. Names that are
 * not there are left out.
 */
fun interface ObserveBeanDetail {
    operator fun invoke(id: BeanId): Flow<Stored<BeanDetail?>>

    companion object {
        /** What to refresh for it, next to the bean itself. */
        val parts = setOf(DataPart.Roasters, DataPart.FlavorTags)
    }
}

/** The [ObserveBeanDetail] that reads from the repositories. */
class ObserveBeanDetailInRepositories(
    private val beans: BeanRepository,
    private val roasters: RoasterRepository,
    private val flavorTags: FlavorTagRepository,
) : ObserveBeanDetail {
    override fun invoke(id: BeanId): Flow<Stored<BeanDetail?>> =
        combine(beans.beans(), roasters.roasters(), flavorTags.flavorTags()) { beans, roasters, tags
            ->
            val bean = beans.value.find { it.id == id }
            val tagNames = tags.value.associate { it.id to it.name }
            val detail = bean?.let {
                BeanDetail(
                    bean,
                    roasters.value.find { it.id == bean.roasterId }?.name,
                    bean.flavorTags.mapNotNull(tagNames::get),
                )
            }
            Stored(detail, isComplete = detail != null || beans.isComplete)
        }
}
