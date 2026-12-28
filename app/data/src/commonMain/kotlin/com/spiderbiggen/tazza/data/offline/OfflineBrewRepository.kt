package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.model.Brew as ApiBrew
import com.spiderbiggen.tazza.data.api.model.BrewFields
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Stored
import com.spiderbiggen.tazza.domain.repositories.BrewRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class OfflineBrewRepository(private val rows: OfflineRows) : BrewRepository {
    override fun brews(beanId: BeanId?): Flow<Stored<List<Brew>>> =
        rows.stored.personal(RowKind.Brews).map { stored -> stored.map { it.toBrews(beanId) } }

    override suspend fun saveBrew(brew: Brew): Either<DomainError, Unit> =
        rows.put(RowKind.Brews, brew.id.value, BrewFields.serializer(), brew.toApiFields())

    override suspend fun deleteBrew(id: BrewId): Either<DomainError, Unit> =
        rows.delete(RowKind.Brews, id.value)

    private fun List<ApiBrew>.toBrews(beanId: BeanId?): List<Brew> = filter {
        beanId == null || it.beanId == beanId.value
    }
        .sortedWith(compareBy({ it.brewedAt }, { it.id }))
        .reversed()
        .map { it.toDomain() }
}
