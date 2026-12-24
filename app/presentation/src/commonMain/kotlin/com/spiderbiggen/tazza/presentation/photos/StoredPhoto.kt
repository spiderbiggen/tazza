package com.spiderbiggen.tazza.presentation.photos

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.spiderbiggen.tazza.design.components.BeanThumb
import com.spiderbiggen.tazza.domain.models.Bean
import com.spiderbiggen.tazza.domain.models.ImageId
import com.spiderbiggen.tazza.domain.models.Photo
import com.spiderbiggen.tazza.domain.models.PhotoSize
import com.spiderbiggen.tazza.presentation.mapping.toRoastShade

/** A stored [photo], with the [fallback] in its place while it is not there. */
@Composable
internal fun StoredPhoto(
    photo: Photo,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fallback: @Composable () -> Unit = {},
) {
    var isShown by remember(photo) { mutableStateOf(false) }
    Box(modifier, contentAlignment = Alignment.Center) {
        // Not behind the photo, because that can be transparent.
        if (!isShown) fallback()
        AsyncImage(
            model = photo,
            contentDescription = contentDescription,
            modifier = Modifier.matchParentSize(),
            onSuccess = { isShown = true },
            contentScale = contentScale,
        )
    }
}

/** The photo of a [bean], or the glyph in the colour of its roast. */
@Composable
internal fun BeanPicture(bean: Bean, size: Dp = 48.dp) {
    BeanThumb(
        roast = bean.roastLevel?.toRoastShade(),
        size = size,
        photo =
            bean.photo?.let { id ->
                { glyph ->
                    // The name of the bean is always next to it.
                    val photo = Photo(id, PhotoSize.Thumb)
                    StoredPhoto(photo, null, Modifier.size(size), fallback = glyph)
                }
            },
    )
}

/** The whole logo of a roaster, whose name is next to it. */
@Composable
internal fun RoasterLogo(id: ImageId) {
    StoredPhoto(
        Photo(id, PhotoSize.Thumb),
        contentDescription = null,
        Modifier.size(48.dp).clip(MaterialTheme.shapes.medium),
        ContentScale.Fit,
    )
}
