package com.quare.bibleplanner.android.feature.bibleversion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.language.toNameRes
import com.quare.bibleplanner.android.designsystem.list.createSegmentedListItemShape
import com.quare.bibleplanner.android.designsystem.list.segmentedListGap
import com.quare.bibleplanner.android.designsystem.sheet.AppModalBottomSheet
import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionUiEvent
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionsUiState

@Composable
internal fun BibleVersionContent(
    uiState: BibleVersionsUiState,
    onEvent: (BibleVersionUiEvent) -> Unit,
) {
    AppModalBottomSheet(
        title = stringResource(R.string.bible_version_title),
        subtitle = stringResource(R.string.bible_version_description),
        onDismiss = { onEvent(BibleVersionUiEvent.OnDismiss) },
    ) {
        when (uiState) {
            BibleVersionsUiState.Loading -> BibleVersionsLoadingIndicator()

            BibleVersionsUiState.Error -> BibleVersionsErrorContent(
                onRetry = { onEvent(BibleVersionUiEvent.TryToDownloadBibleVersionsAgain) },
            )

            is BibleVersionsUiState.Success -> BibleVersionGroupsList(
                versionsByLanguage = uiState.data,
                onEvent = onEvent,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BibleVersionsLoadingIndicator() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        LoadingIndicator()
    }
}

@Composable
private fun BibleVersionsErrorContent(onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.bible_version_load_error),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        FilledTonalButton(
            modifier = Modifier.padding(top = 16.dp),
            onClick = onRetry,
        ) {
            Text(text = stringResource(R.string.bible_version_try_again))
        }
    }
}

@Composable
private fun BibleVersionGroupsList(
    versionsByLanguage: Map<Language, List<BibleModel>>,
    onEvent: (BibleVersionUiEvent) -> Unit,
) {
    Column(
        modifier = Modifier.selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        versionsByLanguage.forEach { (language, versions) ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .semantics { heading() },
                    text = stringResource(language.toNameRes()),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(verticalArrangement = Arrangement.spacedBy(segmentedListGap)) {
                    versions.forEachIndexed { index, version ->
                        BibleVersionItem(
                            model = version,
                            shape = createSegmentedListItemShape(
                                index = index,
                                count = versions.size,
                            ),
                            onEvent = onEvent,
                        )
                    }
                }
            }
        }
    }
}
