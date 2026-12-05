package com.quare.bibleplanner.android.feature.editprofile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.SegmentedListColumn
import com.quare.bibleplanner.android.designsystem.sheet.SheetExitAnimationEffect
import com.quare.bibleplanner.android.designsystem.sheet.blockPointerInput
import com.quare.bibleplanner.android.designsystem.sheet.rememberSheetCloseGuard
import com.quare.bibleplanner.core.profile.domain.model.UserProfile
import com.quare.bibleplanner.feature.editprofile.presentation.model.ProfilePhotoUiEvent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditPhotoSourceContent(
    profile: UserProfile?,
    isCameraAvailable: Boolean,
    onDismiss: () -> Unit,
    onEvent: (ProfilePhotoUiEvent) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetCloseGuard = rememberSheetCloseGuard()
    SheetExitAnimationEffect(
        animateOut = sheetState::hide,
        animateBackIn = sheetState::show,
    )
    ModalBottomSheet(
        onDismissRequest = { sheetCloseGuard.close(onDismiss) },
        sheetState = sheetState,
        sheetGesturesEnabled = !sheetCloseGuard.isClosing,
    ) {
        Column(
            modifier = Modifier
                .blockPointerInput(isBlocked = sheetCloseGuard.isClosing)
                .fillMaxWidth()
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    bottom = 16.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.edit_profile_photo_title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium,
            )
            SegmentedListColumn {
                if (profile?.hasProviderPhoto == true && !profile.isUsingProviderPhoto) {
                    PhotoSourceItem(
                        icon = Icons.Rounded.AccountCircle,
                        text = stringResource(R.string.edit_profile_photo_use_provider),
                        // Why: the ViewModel pops the sheet when the photo changes; a second tap would pop the screen below.
                        onClick = { sheetCloseGuard.close { onEvent(ProfilePhotoUiEvent.OnUseProviderPhotoClick) } },
                    )
                }
                PhotoSourceItem(
                    icon = Icons.Rounded.PhotoLibrary,
                    text = stringResource(R.string.edit_profile_photo_gallery),
                    onClick = { onEvent(ProfilePhotoUiEvent.OnPickFromGalleryClick) },
                )
                if (isCameraAvailable) {
                    PhotoSourceItem(
                        icon = Icons.Rounded.PhotoCamera,
                        text = stringResource(R.string.edit_profile_photo_camera),
                        onClick = { onEvent(ProfilePhotoUiEvent.OnTakePhotoClick) },
                    )
                }
                if (profile?.hasVisiblePhoto == true) {
                    PhotoSourceItem(
                        icon = Icons.Rounded.Delete,
                        text = stringResource(R.string.edit_profile_photo_remove),
                        onClick = { sheetCloseGuard.close { onEvent(ProfilePhotoUiEvent.OnRemovePhotoClick) } },
                        // Why: this one removes the photo at once, with no dialog in between, so its label stays red.
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoSourceItem(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    color: Color? = null,
) {
    SheetOptionRow(
        icon = icon,
        text = text,
        textColor = color ?: MaterialTheme.colorScheme.onSurface,
        onClick = onClick,
    )
}
