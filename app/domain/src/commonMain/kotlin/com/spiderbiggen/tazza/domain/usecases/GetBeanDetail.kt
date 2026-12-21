package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.getOrElse
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/**
 * A [bean] with the names its ids refer to. [roasterName] is null when there is no roaster or its
 * name is not known, and [flavorTagNames] leaves out tags whose name is not known.
 */
data class BeanDetail(val bean: Bean, val roasterName: String?, val flavorTagNames: List<String>)

/**
 * Loads one bean with its roaster and flavour tag names. Only a failure to load the bean itself is
 * returned; names that cannot be loaded are left out.
 */
fun interface GetBeanDetail {
    suspend operator fun invoke(id: BeanId): Either<DomainError, BeanDetail>
}

/** Creates the [GetBeanDetail] that reads from the given repositories. */
fun getBeanDetail(
    beans: BeanRepository,
    roasters: RoasterRepository,
    flavorTags: FlavorTagRepository,
) = GetBeanDetail { id ->
    beans.getBean(id).map { bean ->
        coroutineScope {
            val roasterName = async {
                bean.roasterId?.let { roasters.getRoaster(it).getOrNull()?.name }
            }
            val tagNames = async {
                if (bean.flavorTags.isEmpty()) return@async emptyList()
                val names =
                    flavorTags
                        .getFlavorTags()
                        .getOrElse { emptyList() }
                        .associate { it.id to it.name }
                bean.flavorTags.mapNotNull(names::get)
            }
            BeanDetail(bean, roasterName.await(), tagNames.await())
        }
    }
}
