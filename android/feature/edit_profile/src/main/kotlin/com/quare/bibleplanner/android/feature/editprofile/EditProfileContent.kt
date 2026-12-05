package com.quare.bibleplanner.android.feature.editprofile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.SegmentedListColumn
import com.quare.bibleplanner.android.designsystem.list.SegmentedListRow
import com.quare.bibleplanner.android.designsystem.sheet.SheetExitAnimationEffect
import com.quare.bibleplanner.android.designsystem.sheet.blockPointerInput
import com.quare.bibleplanner.android.designsystem.sheet.rememberSheetCloseGuard
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditProfileUiEvent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditProfileContent(
    onDismiss: () -> Unit,
    onEvent: (EditProfileUiEvent) -> Unit,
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
                text = stringResource(R.string.edit_profile_title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium,
            )
            // Why: each option replaces this sheet with the next screen; a second tap would replace that screen too.
            SegmentedListColumn {
                EditProfileItem(
                    icon = Icons.Rounded.Badge,
                    text = stringResource(R.string.edit_profile_change_name),
                    onClick = { sheetCloseGuard.close { onEvent(EditProfileUiEvent.OnChangeNameClick) } },
                )
                EditProfileItem(
                    icon = Icons.Rounded.AddAPhoto,
                    text = stringResource(R.string.edit_profile_change_image),
                    onClick = { sheetCloseGuard.close { onEvent(EditProfileUiEvent.OnChangeImageClick) } },
                )
            }
        }
    }
}

@Composable
private fun EditProfileItem(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
) {
    SheetOptionRow(
        icon = icon,
        text = text,
        textColor = MaterialTheme.colorScheme.onSurface,
        onClick = onClick,
    )
}

// Why: the sheet is already one step above the page, so its rows take the next one to still read as surfaces.
@Composable
internal fun SheetOptionRow(
    icon: ImageVector,
    text: String,
    textColor: Color,
    onClick: () -> Unit,
) {
    SegmentedListRow(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            text = text,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
        )
    }
}
