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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import com.quare.bibleplanner.feature.inappupdate.presentation.InAppUpdateDownloadViewModel
import com.quare.bibleplanner.feature.inappupdate.presentation.model.InAppUpdateDownloadUiAction
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import java.text.NumberFormat

private const val PERCENT_MAX = 100f

/*
 * Why: the download keeps going after the update sheet closes, so its progress card floats over
 * every screen of the root rather than living in the sheet's entry. It copies the behavior of the shared
 * Compose root's InAppUpdateDownloadOverlay and UpdateProgressSnackbar (feature/in_app_update) until that
 * root goes: apply a behavior fix to both. The card's look is the native redesign's and is meant to differ.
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
        ExpressiveTheme {
            DownloadProgressCard(
                progress = progress,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun DownloadProgressCard(
    progress: Int,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val percentFormat = remember(locale) { NumberFormat.getPercentInstance(locale) }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        // Why: it floats over any screen like the study generation card, so it is drawn as that card is.
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 6.dp,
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
                    text = percentFormat.format(progress / PERCENT_MAX),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progress / PERCENT_MAX },
                modifier = Modifier.fillMaxWidth(),
                trackColor = MaterialTheme.colorScheme.outlineVariant,
            )
        }
    }
}
