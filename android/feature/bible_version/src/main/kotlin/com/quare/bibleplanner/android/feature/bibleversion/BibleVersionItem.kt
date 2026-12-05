package com.quare.bibleplanner.android.feature.bibleversion

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.text.megabytesText
import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionUiEvent

private val rowMinHeight = 64.dp

// Why: one accent per screen: the radio alone marks the default, so no row is tinted and every action stays neutral.
@Composable
internal fun BibleVersionItem(
    model: BibleModel,
    shape: Shape,
    onEvent: (BibleVersionUiEvent) -> Unit,
) {
    val versionId = model.version.id
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .selectable(
                    selected = model.isSelected,
                    role = Role.RadioButton,
                    onClick = { onEvent(BibleVersionUiEvent.OnSelect(versionId)) },
                ).heightIn(min = rowMinHeight)
                .padding(
                    start = 16.dp,
                    end = 4.dp,
                    top = 8.dp,
                    bottom = 8.dp,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Why: the action buttons bring their own touch-target padding, so only the radio needs a gap.
            RadioButton(
                selected = model.isSelected,
                onClick = null,
                modifier = Modifier.padding(end = 14.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = model.version.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                BibleVersionStatusText(
                    // Why: the whole id, as the reader's version chip shows it.
                    abbreviation = versionId.uppercase(),
                    downloadStatus = model.downloadStatus,
                    hasPendingUpdate = model.hasPendingUpdate,
                    size = model.version.size,
                )
                val downloadStatus = model.downloadStatus
                if (downloadStatus is DownloadStatusModel.InProgress) {
                    LinearProgressIndicator(
                        progress = { downloadStatus.progress },
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .fillMaxWidth(),
                        color = if (downloadStatus is DownloadStatusModel.InProgress.Downloading) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        trackColor = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
            }
            BibleVersionActionsComponent(
                status = model.downloadStatus,
                hasPendingUpdate = model.hasPendingUpdate,
                onAction = { createEvent -> onEvent(createEvent(versionId)) },
            )
        }
    }
}

@Composable
private fun BibleVersionActionsComponent(
    status: DownloadStatusModel,
    hasPendingUpdate: Boolean,
    onAction: ((versionId: String) -> BibleVersionUiEvent) -> Unit,
) {
    when (status) {
        DownloadStatusModel.NotStarted -> ActionButton(
            imageVector = Icons.Rounded.Download,
            contentDescription = stringResource(R.string.bible_version_download),
            onClick = { onAction(BibleVersionUiEvent::OnDownload) },
        )

        DownloadStatusModel.Downloaded -> if (hasPendingUpdate) {
            ActionButton(
                imageVector = Icons.Rounded.Update,
                contentDescription = stringResource(R.string.bible_version_update),
                onClick = { onAction(BibleVersionUiEvent::OnUpdate) },
            )
        } else {
            DeleteButton(onAction = onAction)
        }

        is DownloadStatusModel.InProgress -> Row(verticalAlignment = Alignment.CenterVertically) {
            DeleteButton(onAction = onAction)
            if (status is DownloadStatusModel.InProgress.Downloading) {
                ActionButton(
                    imageVector = Icons.Rounded.Pause,
                    contentDescription = stringResource(R.string.bible_version_pause),
                    onClick = { onAction(BibleVersionUiEvent::OnPause) },
                )
            } else {
                ActionButton(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(R.string.bible_version_resume),
                    onClick = { onAction(BibleVersionUiEvent::OnResume) },
                )
            }
        }
    }
}

@Composable
private fun DeleteButton(onAction: ((versionId: String) -> BibleVersionUiEvent) -> Unit) {
    ActionButton(
        imageVector = Icons.Rounded.Delete,
        contentDescription = stringResource(R.string.bible_version_delete),
        onClick = { onAction(BibleVersionUiEvent::OnDelete) },
    )
}

@Composable
private fun ActionButton(
    imageVector: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
        )
    }
}

@Composable
private fun BibleVersionStatusText(
    abbreviation: String,
    downloadStatus: DownloadStatusModel,
    hasPendingUpdate: Boolean,
    size: Long?,
) {
    val text = when (downloadStatus) {
        DownloadStatusModel.Downloaded -> withSize(
            status = stringResource(
                if (hasPendingUpdate) R.string.bible_version_update_available else R.string.bible_version_downloaded,
            ),
            size = size,
        )

        is DownloadStatusModel.InProgress.Downloading -> withDownloadedSize(
            status = stringResource(
                R.string.bible_version_downloading_progress,
                downloadStatus.progressStr,
            ),
            progress = downloadStatus.progress,
            size = size,
        )

        is DownloadStatusModel.InProgress.Paused -> withDownloadedSize(
            status = stringResource(
                R.string.bible_version_paused_progress,
                downloadStatus.progressStr,
            ),
            progress = downloadStatus.progress,
            size = size,
        )

        DownloadStatusModel.NotStarted -> if (size == null) {
            stringResource(R.string.bible_version_tap_to_download)
        } else {
            megabytesText(size)
        }
    }
    Text(
        text = stringResource(
            R.string.bible_version_id_with_status,
            abbreviation,
            text,
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        // Why: the numbers of a running download change width, and a wrapping line would make the row jump.
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun withSize(
    status: String,
    size: Long?,
): String = if (size == null) {
    status
} else {
    stringResource(
        R.string.bible_version_status_with_size,
        status,
        megabytesText(size),
    )
}

@Composable
private fun withDownloadedSize(
    status: String,
    progress: Float,
    size: Long?,
): String = if (size == null) {
    status
} else {
    stringResource(
        R.string.bible_version_status_with_size,
        status,
        stringResource(
            R.string.bible_version_size_progress,
            megabytesText((size * progress).toLong()),
            megabytesText(size),
        ),
    )
}
