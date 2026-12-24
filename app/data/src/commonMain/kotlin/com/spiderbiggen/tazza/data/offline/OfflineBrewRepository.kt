package com.spiderbiggen.tazza.data.offline

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.model.BrewFields
import com.spiderbiggen.tazza.data.mapping.toApiFields
import com.spiderbiggen.tazza.data.mapping.toDomain
import com.spiderbiggen.tazza.domain.models.BeanId
import com.spiderbiggen.tazza.domain.models.Brew
import com.spiderbiggen.tazza.domain.models.BrewId
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.repositories.BrewRepository

internal class OfflineBrewRepository(private val rows: OfflineRows) : BrewRepository {
    override suspend fun getBrews(beanId: BeanId?): Either<DomainError, List<Brew>> =
        rows.personal(RowKind.Brews).map { brews ->
            brews
                .filter { beanId == null || it.beanId == beanId.value }
                .sortedWith(compareBy({ it.brewedAt }, { it.id }))
                .reversed()
                .map { it.toDomain() }
        }

    override suspend fun saveBrew(brew: Brew): Either<DomainError, Unit> =
        rows.put(RowKind.Brews, brew.id.value, BrewFields.serializer(), brew.toApiFields())

    override suspend fun deleteBrew(id: BrewId): Either<DomainError, Unit> =
        rows.deletePersonal(RowKind.Brews, id.value)
}
