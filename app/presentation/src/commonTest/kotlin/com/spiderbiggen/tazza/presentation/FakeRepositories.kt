package com.spiderbiggen.tazza.presentation

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanFilter
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository
import com.spiderbiggen.tazza.presentation.preview.nameOnlyBean
import org.koin.dsl.module

/** Holds [beans] and counts how often the whole list is loaded. */
internal class FakeBeanRepository(private val beans: List<Bean> = listOf(nameOnlyBean)) :
    BeanRepository {
    var listLoads = 0
        private set

    override suspend fun getBeans(filter: BeanFilter): Either<DomainError, List<Bean>> {
        listLoads++
        return beans.right()
    }

    override suspend fun getBean(id: BeanId): Either<DomainError, Bean> =
        beans.find { it.id == id }?.right() ?: DomainError.NotFound.left()
}

/** Binds [beans] together with repositories that hold no roasters or flavour tags. */
internal fun fakeRepositories(beans: BeanRepository) = module {
    single<BeanRepository> { beans }
    single<RoasterRepository> {
        object : RoasterRepository {
            override suspend fun getRoasters() = emptyList<Roaster>().right()

            override suspend fun getRoaster(id: RoasterId) = DomainError.NotFound.left()
        }
    }
    single<FlavorTagRepository> {
        object : FlavorTagRepository {
            override suspend fun getFlavorTags() = emptyList<FlavorTag>().right()
        }
    }
}
