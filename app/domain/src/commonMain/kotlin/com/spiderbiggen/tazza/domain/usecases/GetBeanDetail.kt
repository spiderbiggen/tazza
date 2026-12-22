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

/** The [GetBeanDetail] that reads from the repositories. */
class GetBeanDetailFromRepositories(
    private val beans: BeanRepository,
    private val roasters: RoasterRepository,
    private val flavorTags: FlavorTagRepository,
) : GetBeanDetail {
    override suspend fun invoke(id: BeanId): Either<DomainError, BeanDetail> =
        beans.getBean(id).map { bean ->
            coroutineScope {
                val roasterName = async { roasterName(bean) }
                val tagNames = async { flavorTagNames(bean) }
                BeanDetail(bean, roasterName.await(), tagNames.await())
            }
        }

    private suspend fun roasterName(bean: Bean): String? =
        bean.roasterId?.let { roasters.getRoaster(it).getOrNull()?.name }

    private suspend fun flavorTagNames(bean: Bean): List<String> {
        if (bean.flavorTags.isEmpty()) return emptyList()
        val tags = flavorTags.getFlavorTags().getOrElse { emptyList() }
        val names = tags.associate { it.id to it.name }
        return bean.flavorTags.mapNotNull(names::get)
    }
}
