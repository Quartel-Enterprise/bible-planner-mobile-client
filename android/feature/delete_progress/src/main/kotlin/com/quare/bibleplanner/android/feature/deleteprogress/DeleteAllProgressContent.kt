package com.quare.bibleplanner.android.feature.deleteprogress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.quare.bibleplanner.android.designsystem.dialog.DialogConsequenceRow
import com.quare.bibleplanner.android.designsystem.dialog.DialogConsequenceType
import com.quare.bibleplanner.android.designsystem.dialog.FoldHalfDialogEffect
import com.quare.bibleplanner.android.designsystem.dialog.HideSceneDialogScrimEffect
import com.quare.bibleplanner.android.designsystem.dialog.rememberAlertDialogResolution
import com.quare.bibleplanner.android.designsystem.dialog.rememberFoldHalfDialogModifier
import com.quare.bibleplanner.android.designsystem.theme.success
import com.quare.bibleplanner.feature.deleteprogress.presentation.model.DeleteAllProgressUiEvent
import com.quare.bibleplanner.feature.deleteprogress.presentation.model.DeleteAllProgressUiState

private val consequenceSpacing = 10.dp
private val progressIconSize = 44.dp
private val progressSpacing = 18.dp

@Composable
internal fun DeleteAllProgressContent(
    uiState: DeleteAllProgressUiState,
    errorCount: Int,
    onEvent: (DeleteAllProgressUiEvent) -> Unit,
) {
    val isIdle = uiState is DeleteAllProgressUiState.Idle
    /*
     * Why: a failed reset returns to Idle, where the user may confirm again. One that fails within a frame never
     * reports Loading, so the count of failures reopens the dialog too.
     */
    val resolution = rememberAlertDialogResolution(
        isIdle,
        errorCount,
    )
    HideSceneDialogScrimEffect()
    AlertDialog(
        modifier = rememberFoldHalfDialogModifier(),
        onDismissRequest = { resolution.resolve { onEvent(DeleteAllProgressUiEvent.OnCancel) } },
        properties = DialogProperties(
            dismissOnBackPress = isIdle,
            dismissOnClickOutside = isIdle,
        ),
        icon = if (isIdle) {
            {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = null,
                    // Why: red is kept for the button that confirms, so the icon stays neutral.
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            null
        },
        title = if (isIdle) {
            {
                Text(
                    text = stringResource(R.string.delete_all_progress_title),
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            null
        },
        text = {
            FoldHalfDialogEffect()
            if (uiState is DeleteAllProgressUiState.Idle) {
                ConsequencesColumn(
                    isSignedIn = uiState.isSignedIn,
                    hasError = errorCount > 0,
                )
            } else {
                StatusColumn(isDeleted = uiState == DeleteAllProgressUiState.Success)
            }
        },
        confirmButton = {
            if (isIdle) {
                TextButton(onClick = { resolution.resolve { onEvent(DeleteAllProgressUiEvent.OnConfirmDelete) } }) {
                    Text(
                        text = stringResource(R.string.delete_all_progress_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        dismissButton = {
            if (isIdle) {
                TextButton(onClick = { resolution.resolve { onEvent(DeleteAllProgressUiEvent.OnCancel) } }) {
                    Text(text = stringResource(R.string.delete_all_progress_cancel))
                }
            }
        },
    )
}

@Composable
private fun ConsequencesColumn(
    isSignedIn: Boolean,
    hasError: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(consequenceSpacing),
    ) {
        // Why: first in the column, so a dialog that has to scroll still opens on the failure.
        if (hasError) {
            Text(
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                text = stringResource(R.string.delete_all_progress_error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Text(
            text = stringResource(
                if (isSignedIn) {
                    R.string.delete_all_progress_message
                } else {
                    R.string.delete_all_progress_message_signed_out
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DialogConsequenceRow(
            type = DialogConsequenceType.REMOVED,
            text = stringResource(R.string.delete_all_progress_removes_chapters),
        )
        DialogConsequenceRow(
            type = DialogConsequenceType.REMOVED,
            text = stringResource(R.string.delete_all_progress_removes_plans),
        )
        DialogConsequenceRow(
            type = DialogConsequenceType.KEPT,
            text = stringResource(
                if (isSignedIn) {
                    R.string.delete_all_progress_keeps_account
                } else {
                    R.string.delete_all_progress_keeps_preferences
                },
            ),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StatusColumn(isDeleted: Boolean) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(progressSpacing),
    ) {
        if (isDeleted) {
            Icon(
                modifier = Modifier.size(progressIconSize),
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.success,
            )
        } else {
            LoadingIndicator(modifier = Modifier.size(progressIconSize))
        }
        Text(
            text = stringResource(
                if (isDeleted) R.string.delete_all_progress_deleted else R.string.delete_all_progress_deleting,
            ),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
}
