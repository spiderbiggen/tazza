package com.spiderbiggen.tazza.data.rows

import arrow.core.Either
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.Stored
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.SerializationStrategy

/**
 * Where the repositories read and write rows. Android and the browser each have their own, and that
 * is the only difference between them for a repository.
 */
internal interface RowSource {
    /** The rows of this [kind] as they are now, and each time they change. */
    fun <T> rows(kind: RowKind<T>): Flow<Stored<List<T>>>

    /** Stores a row that the user edited. The [body] is the JSON of its fields. */
    suspend fun put(kind: RowKind<*>, id: String, body: String): Either<DomainError, Unit>

    suspend fun delete(kind: RowKind<*>, id: String): Either<DomainError, Unit>
}

/** Stores a row that the user edited, which has these [fields]. */
internal suspend fun <T> RowSource.put(
    kind: RowKind<*>,
    id: String,
    serializer: SerializationStrategy<T>,
    fields: T,
): Either<DomainError, Unit> = put(kind, id, rowJson.encodeToString(serializer, fields))
