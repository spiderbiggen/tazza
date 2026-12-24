package com.spiderbiggen.tazza.domain.usecases

import arrow.core.Either
import arrow.core.left
import arrow.core.right
import com.spiderbiggen.tazza.domain.models.Bag
import com.spiderbiggen.tazza.domain.models.BagId
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.BeanFilter
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.FlavorTag
import com.spiderbiggen.tazza.domain.models.FlavorTagId
import com.spiderbiggen.tazza.domain.models.Roaster
import com.spiderbiggen.tazza.domain.models.RoasterId
import com.spiderbiggen.tazza.domain.repositories.BagRepository
import com.spiderbiggen.tazza.domain.repositories.BeanRepository
import com.spiderbiggen.tazza.domain.repositories.FlavorTagRepository
import com.spiderbiggen.tazza.domain.repositories.RoasterRepository

internal fun bean(id: String, roaster: String? = null, tags: List<String> = emptyList()) =
    Bean(
        id = BeanId(id),
        roasterId = roaster?.let(::RoasterId),
        name = "Bean $id",
        originCountry = null,
        process = null,
        variety = null,
        roastLevel = null,
        flavorNotes = emptyList(),
        flavorTags = tags.map(::FlavorTagId),
        isBlend = false,
        barcode = null,
    )

internal fun roaster(id: String, name: String) = Roaster(RoasterId(id), name, null, null)

internal class FakeBeans(private val result: Either<DomainError, List<Bean>>) : BeanRepository {
    var saveResult: Either<DomainError, Unit> = Unit.right()
    val saved = mutableListOf<Bean>()

    override suspend fun getBeans(filter: BeanFilter) = result

    override suspend fun getBean(id: BeanId): Either<DomainError, Bean> =
        when (result) {
            is Either.Left -> result
            is Either.Right ->
                result.value.find { it.id == id }?.right() ?: DomainError.NotFound.left()
        }

    override suspend fun saveBean(bean: Bean) = saveResult.also { saved += bean }

    override suspend fun deleteBean(id: BeanId) = Unit.right()
}

internal class FakeRoasters(private val result: suspend () -> Either<DomainError, List<Roaster>>) :
    RoasterRepository {
    var saveResult: Either<DomainError, Unit> = Unit.right()
    val saved = mutableListOf<Roaster>()

    override suspend fun getRoasters() = result()

    override suspend fun getRoaster(id: RoasterId): Either<DomainError, Roaster> =
        when (val all = result()) {
            is Either.Left -> all
            is Either.Right ->
                all.value.find { it.id == id }?.right() ?: DomainError.NotFound.left()
        }

    override suspend fun saveRoaster(roaster: Roaster) = saveResult.also { saved += roaster }

    override suspend fun deleteRoaster(id: RoasterId) = Unit.right()
}

internal class FakeFlavorTags(private val result: Either<DomainError, List<FlavorTag>>) :
    FlavorTagRepository {
    override suspend fun getFlavorTags() = result
}

internal class FakeBags(private val result: Either<DomainError, List<Bag>>) : BagRepository {
    override suspend fun getBags(beanId: BeanId?) = result.map { all ->
        all.filter { beanId == null || it.beanId == beanId }
    }

    override suspend fun saveBag(bag: Bag) = Unit.right()

    override suspend fun deleteBag(id: BagId) = Unit.right()
}
