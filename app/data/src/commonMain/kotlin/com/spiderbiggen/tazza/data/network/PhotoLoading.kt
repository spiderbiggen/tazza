package com.spiderbiggen.tazza.data.network

import coil3.ComponentRegistry
import coil3.map.Mapper
import coil3.network.ktor3.KtorNetworkFetcherFactory
import com.spiderbiggen.tazza.data.offline.PhotoFiles
import com.spiderbiggen.tazza.data.offline.isWaiting
import com.spiderbiggen.tazza.domain.models.Photo
import com.spiderbiggen.tazza.domain.models.PhotoSize
import io.ktor.client.HttpClient

/**
 * Teaches Coil to load a [Photo] from the API at [baseUrl]. The [client] adds the token, which a
 * photo needs until a bean or roaster shows it. One that waits to be uploaded is in [files].
 */
internal fun photoComponents(
    baseUrl: String,
    client: HttpClient,
    files: PhotoFiles? = null,
): ComponentRegistry =
    ComponentRegistry.Builder()
        .add(Mapper<Photo, String> { photo, _ -> photo.url(baseUrl, files) }, Photo::class)
        .add(KtorNetworkFetcherFactory(client))
        .build()

/** Where the API at [baseUrl] has this photo. */
internal fun Photo.url(baseUrl: String, files: PhotoFiles? = null): String {
    if (files != null && id.isWaiting) return files.url(id.value)
    val name =
        when (size) {
            PhotoSize.Thumb -> "thumb"
            PhotoSize.Full -> "full"
        }
    return "${baseUrl.trimEnd('/')}/api/v1/images/${id.value}?size=$name"
}
