package com.spiderbiggen.tazza.data.repositories

import arrow.core.Either
import com.spiderbiggen.tazza.data.api.client.ImagesApi
import com.spiderbiggen.tazza.data.network.apiCall
import com.spiderbiggen.tazza.domain.models.DomainError
import com.spiderbiggen.tazza.domain.models.ImageId
import com.spiderbiggen.tazza.domain.repositories.ImageRepository
import io.ktor.client.request.forms.FormPart
import io.ktor.client.request.forms.InputProvider
import io.ktor.http.HttpHeaders
import io.ktor.http.headersOf
import io.ktor.utils.io.core.buildPacket
import io.ktor.utils.io.core.writeFully

internal class ApiImageRepository(private val api: ImagesApi) : ImageRepository {
    override suspend fun upload(file: ByteArray): Either<DomainError, ImageId> {
        val content = InputProvider(file.size.toLong()) { buildPacket { writeFully(file) } }
        // The server looks at the content for the type, so the name says nothing about it.
        val headers = headersOf(HttpHeaders.ContentDisposition, "filename=\"photo\"")
        return apiCall({ api.createImage(FormPart("file", content, headers)) }) { ImageId(it.id) }
    }

    override suspend fun delete(id: ImageId): Either<DomainError, Unit> =
        apiCall({ api.deleteImage(id.value) }) {}
}
