package com.quare.bibleplanner.android.feature.inappupdate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import com.quare.bibleplanner.feature.inappupdate.presentation.InAppUpdateDownloadViewModel
import com.quare.bibleplanner.feature.inappupdate.presentation.model.InAppUpdateDownloadUiAction
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

private const val PERCENT_MAX = 100f

/*
 * Why: the download keeps going after the update sheet closes, so its progress card floats over
 * every screen of the root rather than living in the sheet's entry.
 */
@Composable
fun InAppUpdateDownloadOverlay(modifier: Modifier = Modifier) {
    val viewModel = koinViewModel<InAppUpdateDownloadViewModel>()
    val appSnackbarController = koinInject<AppSnackbarController>()
    val context = LocalContext.current
    val downloadProgress by viewModel.downloadProgress.collectAsState()

    ActionCollector(viewModel.uiAction) { action ->
        when (action) {
            InAppUpdateDownloadUiAction.ShowDownloadFailed -> appSnackbarController.show(
                AppSnackbarMessage.Text(
                    text = context.getString(R.string.in_app_update_download_failed),
                    isDismissible = true,
                ),
            )
        }
    }

    downloadProgress?.let { progress ->
        DownloadProgressCard(
            progress = progress,
            modifier = modifier,
        )
    }
}

@Composable
private fun DownloadProgressCard(
    progress: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        tonalElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 16.dp,
                vertical = 14.dp,
            ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.in_app_update_downloading),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "$progress%",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress / PERCENT_MAX },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
