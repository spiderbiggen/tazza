package com.spiderbiggen.tazza.presentation.photos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.spiderbiggen.tazza.design.TazzaTheme
import com.spiderbiggen.tazza.design.components.EmptyPhotoSlot
import com.spiderbiggen.tazza.design.components.FilledPhotoSlot
import com.spiderbiggen.tazza.design.components.PhotoSlotLabels
import com.spiderbiggen.tazza.design.components.PhotoSource
import com.spiderbiggen.tazza.design.components.PhotoSourceIcon
import com.spiderbiggen.tazza.domain.models.ImageId
import com.spiderbiggen.tazza.domain.models.Photo
import com.spiderbiggen.tazza.domain.models.PhotoSize
import com.spiderbiggen.tazza.presentation.ErrorMessage
import com.spiderbiggen.tazza.presentation.components.ErrorText
import com.spiderbiggen.tazza.presentation.components.Muted
import com.spiderbiggen.tazza.presentation.resources.Res
import com.spiderbiggen.tazza.presentation.resources.log_in
import com.spiderbiggen.tazza.presentation.resources.logo_add
import com.spiderbiggen.tazza.presentation.resources.logo_description
import com.spiderbiggen.tazza.presentation.resources.logo_hint
import com.spiderbiggen.tazza.presentation.resources.photo_add
import com.spiderbiggen.tazza.presentation.resources.photo_choose
import com.spiderbiggen.tazza.presentation.resources.photo_description
import com.spiderbiggen.tazza.presentation.resources.photo_hint
import com.spiderbiggen.tazza.presentation.resources.photo_remove
import com.spiderbiggen.tazza.presentation.resources.photo_replace
import com.spiderbiggen.tazza.presentation.resources.photo_sheet_title
import com.spiderbiggen.tazza.presentation.resources.photo_size_hint
import com.spiderbiggen.tazza.presentation.resources.photo_take
import com.spiderbiggen.tazza.presentation.resources.photo_uploading
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** What the photo is of, with the texts for it. */
internal enum class PhotoSubject(
    val add: StringResource,
    val hint: StringResource,
    val description: StringResource,
    val contentScale: ContentScale,
) {
    Bag(
        Res.string.photo_add,
        Res.string.photo_hint,
        Res.string.photo_description,
        ContentScale.Crop,
    ),
    Logo(
        Res.string.logo_add,
        Res.string.logo_hint,
        Res.string.logo_description,
        ContentScale.Fit,
    ),
}

/** What the photo in a form can ask for. */
internal class PhotoActions(
    val picker: PhotoPicker = PhotoPicker(),
    val onRemove: () -> Unit = {},
    val onLogin: () -> Unit = {},
)

/** The photo with this [id] in a form, or the offer to add one when that is null. */
@Composable
internal fun PhotoField(
    subject: PhotoSubject,
    id: ImageId?,
    status: PhotoStatus,
    enabled: Boolean,
    actions: PhotoActions,
) {
    // Saved, because the system can end the app while the camera is open.
    var isChoosing by rememberSaveable { mutableStateOf(false) }
    val add = { if (actions.picker.take == null) actions.picker.choose() else isChoosing = true }
    val progress =
        if (status == PhotoStatus.Uploading) stringResource(Res.string.photo_uploading) else null
    Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.xs)) {
        if (id == null) {
            EmptyPhotoSlot(
                stringResource(subject.add),
                stringResource(subject.hint),
                add,
                enabled = enabled,
                progress = progress,
            )
        } else {
            FilledPhotoSlot(
                PhotoSlotLabels(
                    stringResource(Res.string.photo_replace),
                    stringResource(Res.string.photo_remove),
                ),
                onReplace = add,
                onRemove = actions.onRemove,
                enabled = enabled,
                progress = progress,
            ) {
                StoredPhoto(
                    Photo(id, PhotoSize.Full),
                    stringResource(subject.description),
                    Modifier.fillMaxSize(),
                    subject.contentScale,
                )
            }
        }
        if (status is PhotoStatus.Failed) PhotoError(status.message, actions.onLogin)
    }
    val take = actions.picker.take
    if (isChoosing && take != null) {
        PhotoSourceSheet(take, actions.picker.choose, onDismiss = { isChoosing = false })
    }
}

@Composable
private fun PhotoError(message: ErrorMessage, onLogin: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ErrorText(message, Modifier.weight(1f))
        if (message == ErrorMessage.LoginExpired) {
            TextButton(onLogin) { Text(stringResource(Res.string.log_in)) }
        }
    }
}

/** Asks whether to [take] or [choose] a photo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhotoSourceSheet(take: () -> Unit, choose: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismiss, sheetState = rememberModalBottomSheetState(true)) {
        Column(
            Modifier.fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = TazzaTheme.spacing.lg)
        ) {
            Text(
                stringResource(Res.string.photo_sheet_title),
                Modifier.padding(horizontal = TazzaTheme.spacing.lg).semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
            SourceRow(PhotoSource.Camera, Res.string.photo_take) {
                onDismiss()
                take()
            }
            SourceRow(PhotoSource.Gallery, Res.string.photo_choose) {
                onDismiss()
                choose()
            }
            Column(Modifier.padding(horizontal = TazzaTheme.spacing.lg)) {
                Muted(stringResource(Res.string.photo_size_hint))
            }
        }
    }
}

@Composable
private fun SourceRow(source: PhotoSource, label: StringResource, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(TazzaTheme.spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PhotoSourceIcon(source)
        Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
    }
}

@PreviewLightDark
@Composable
private fun PhotoFieldPreview() {
    TazzaTheme {
        Column(verticalArrangement = Arrangement.spacedBy(TazzaTheme.spacing.md)) {
            PhotoField(PhotoSubject.Bag, null, PhotoStatus.Idle, true, PhotoActions())
            val failed = PhotoStatus.Failed(ErrorMessage.LoginExpired)
            PhotoField(PhotoSubject.Logo, null, failed, true, PhotoActions())
            val id = ImageId("photo")
            PhotoField(PhotoSubject.Bag, id, PhotoStatus.Uploading, true, PhotoActions())
        }
    }
}
