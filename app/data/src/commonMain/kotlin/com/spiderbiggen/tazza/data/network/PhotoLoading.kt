package com.spiderbiggen.tazza.data.network

import coil3.ComponentRegistry
import coil3.map.Mapper
import coil3.network.ktor3.KtorNetworkFetcherFactory
import com.spiderbiggen.tazza.domain.models.Photo
import com.spiderbiggen.tazza.domain.models.PhotoSize
import io.ktor.client.HttpClient

/**
 * Teaches Coil to load a [Photo] from the API at [baseUrl]. The [client] adds the token, which a
 * photo needs until a bean or roaster shows it.
 */
internal fun photoComponents(baseUrl: String, client: HttpClient): ComponentRegistry =
    ComponentRegistry.Builder()
        .add(Mapper<Photo, String> { photo, _ -> photo.url(baseUrl) }, Photo::class)
        .add(KtorNetworkFetcherFactory(client))
        .build()

/** Where the API at [baseUrl] has this photo. */
internal fun Photo.url(baseUrl: String): String {
    val name =
        when (size) {
            PhotoSize.Thumb -> "thumb"
            PhotoSize.Full -> "full"
        }
    return "${baseUrl.trimEnd('/')}/v1/images/${id.value}?size=$name"
}
