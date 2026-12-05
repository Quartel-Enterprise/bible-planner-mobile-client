package com.quare.bibleplanner.android.designsystem.sheet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.R
import com.quare.bibleplanner.android.designsystem.fold.rememberFoldHalfSheetModifier
import com.quare.bibleplanner.android.designsystem.sheet.SheetCloseGuard
import com.quare.bibleplanner.android.designsystem.sheet.SheetExitAnimationEffect
import com.quare.bibleplanner.android.designsystem.sheet.blockPointerInput
import com.quare.bibleplanner.android.designsystem.sheet.rememberSheetCloseGuard

private val horizontalPadding = 16.dp

/*
 * Why: the content gets the close guard so an action that makes the ViewModel pop the sheet can go
 * through it too, and a second tap while the sheet leaves does not pop the screen below.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppModalBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    sheetMaxWidth: Dp = BottomSheetDefaults.SheetMaxWidth,
    snackbarHostState: SnackbarHostState? = null,
    content: @Composable ColumnScope.(sheetCloseGuard: SheetCloseGuard) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetCloseGuard = rememberSheetCloseGuard()
    val onClose = { sheetCloseGuard.close(onDismiss) }
    SheetExitAnimationEffect(
        animateOut = sheetState::hide,
        animateBackIn = sheetState::show,
    )
    ModalBottomSheet(
        modifier = rememberFoldHalfSheetModifier(),
        onDismissRequest = onClose,
        sheetState = sheetState,
        sheetMaxWidth = sheetMaxWidth,
        sheetGesturesEnabled = !sheetCloseGuard.isClosing,
    ) {
        // Why: the sheet is a window over the app, so a message shown while it is open needs a host inside it.
        Box {
            Column(
                modifier = Modifier
                    .blockPointerInput(isBlocked = sheetCloseGuard.isClosing)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = horizontalPadding,
                        end = horizontalPadding,
                        bottom = 16.dp,
                    ),
            ) {
                SheetHeader(
                    title = title,
                    subtitle = subtitle,
                    onClose = onClose,
                )
                content(sheetCloseGuard)
            }
            snackbarHostState?.let { safeSnackbarHostState ->
                SnackbarHost(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    hostState = safeSnackbarHostState,
                )
            }
        }
    }
}

@Composable
private fun SheetHeader(
    title: String,
    subtitle: String?,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(top = 8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium,
            )
            if (subtitle != null) {
                Text(
                    modifier = Modifier.padding(top = 4.dp),
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.sheet_close),
            )
        }
    }
}
