package com.spiderbiggen.tazza.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.preview.PreviewSurface
import com.spiderbiggen.tazza.design.resources.Res
import com.spiderbiggen.tazza.design.resources.ic_camera
import com.spiderbiggen.tazza.design.resources.ic_delete
import com.spiderbiggen.tazza.design.resources.ic_image
import org.jetbrains.compose.resources.painterResource

/**
 * A large button to add a photo, with a [title] and a [hint]. With [progress], the description of
 * what is going on, it shows that instead of the camera and does nothing.
 */
@Composable
fun EmptyPhotoSlot(
    title: String,
    hint: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    progress: String? = null,
) {
    Card(
        onClick,
        modifier.fillMaxWidth(),
        enabled = enabled && progress == null,
        shape = MaterialTheme.shapes.medium,
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
    ) {
        Column(
            // Grows with the size of the text.
            Modifier.fillMaxWidth().heightIn(min = 132.dp).padding(TazzaTheme.spacing.md),
            verticalArrangement =
                Arrangement.spacedBy(TazzaTheme.spacing.xs, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (progress != null) {
                Progress(progress)
            } else {
                Icon(
                    painterResource(Res.drawable.ic_camera),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                title,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                hint,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** The texts of a [FilledPhotoSlot]. */
class PhotoSlotLabels(val replace: String, val remove: String)

/**
 * A [photo] with buttons to replace and remove it. With [progress], the description of what is
 * going on, it shows that and the buttons do nothing.
 */
@Composable
fun FilledPhotoSlot(
    labels: PhotoSlotLabels,
    onReplace: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    progress: String? = null,
    photo: @Composable () -> Unit,
) {
    val canChange = enabled && progress == null
    // The same in both themes, because it is on top of a photo.
    val scrim = MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f)
    Box(
        modifier
            .fillMaxWidth()
            .height(172.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.Center,
    ) {
        photo()
        if (progress != null) Progress(progress)
        Row(
            Modifier.align(Alignment.BottomEnd).padding(TazzaTheme.spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalButton(
                onReplace,
                enabled = canChange,
                colors =
                    ButtonDefaults.filledTonalButtonColors(
                        containerColor = scrim,
                        contentColor = Color.White,
                        disabledContainerColor = scrim,
                        disabledContentColor = Color.White.copy(alpha = 0.6f),
                    ),
            ) {
                Text(labels.replace)
            }
            FilledIconButton(
                onRemove,
                enabled = canChange,
                colors =
                    IconButtonDefaults.filledIconButtonColors(
                        containerColor = scrim,
                        contentColor = Color.White,
                        disabledContainerColor = scrim,
                        disabledContentColor = Color.White.copy(alpha = 0.6f),
                    ),
            ) {
                Icon(painterResource(Res.drawable.ic_delete), labels.remove)
            }
        }
    }
}

/** Where a photo can come from. */
enum class PhotoSource {
    Camera,
    Gallery,
}

/** The icon for a [source]. It has no description, so put a text next to it. */
@Composable
fun PhotoSourceIcon(source: PhotoSource, modifier: Modifier = Modifier) {
    val icon =
        when (source) {
            PhotoSource.Camera -> Res.drawable.ic_camera
            PhotoSource.Gallery -> Res.drawable.ic_image
        }
    Icon(painterResource(icon), contentDescription = null, modifier)
}

@Composable
private fun Progress(description: String) {
    CircularProgressIndicator(
        Modifier.size(24.dp).semantics { contentDescription = description },
        strokeWidth = 2.dp,
    )
}

@PreviewLightDark
@Composable
private fun PhotoSlotPreview() {
    PreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EmptyPhotoSlot("Add a photo of the bag", "One photo", onClick = {})
            EmptyPhotoSlot("Add a photo of the bag", "One photo", {}, progress = "Uploading")
            FilledPhotoSlot(PhotoSlotLabels("Replace", "Remove photo"), {}, {}) {}
        }
    }
}
