package com.quare.bibleplanner.android.feature.applanguage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.language.toNameRes
import com.quare.bibleplanner.android.designsystem.list.SegmentedListColumn
import com.quare.bibleplanner.android.designsystem.list.SegmentedListDefaults
import com.quare.bibleplanner.android.designsystem.list.SegmentedListRow
import com.quare.bibleplanner.android.designsystem.list.segmentedListInnerCorner
import com.quare.bibleplanner.android.designsystem.sheet.AppModalBottomSheet
import com.quare.bibleplanner.android.designsystem.sync.SyncAcrossDevicesRow
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.applanguage.presentation.model.AppLanguageUiEvent
import com.quare.bibleplanner.feature.applanguage.presentation.model.AppLanguageUiState

@Composable
internal fun AppLanguageContent(
    uiState: AppLanguageUiState,
    onEvent: (AppLanguageUiEvent) -> Unit,
) {
    val languageNames = uiState.languages.associateWith { language -> stringResource(language.toNameRes()) }
    val sortedLanguages = uiState.languages.sortedWith(
        compareByDescending<Language> { it == uiState.selectedLanguage }.thenBy { languageNames[it] },
    )
    AppModalBottomSheet(
        title = stringResource(R.string.app_language_title),
        onDismiss = { onEvent(AppLanguageUiEvent.OnDismiss) },
    ) { sheetCloseGuard ->
        SegmentedListColumn(modifier = Modifier.selectableGroup()) {
            sortedLanguages.forEach { language ->
                LanguageItem(
                    language = language,
                    name = languageNames[language].orEmpty(),
                    isSelected = language == uiState.selectedLanguage,
                    // Why: the ViewModel pops the sheet once the language is saved; a second tap would pop the screen below.
                    onClick = { sheetCloseGuard.close { onEvent(AppLanguageUiEvent.OnLanguageSelected(language)) } },
                )
            }
        }
        SyncAcrossDevicesRow(
            modifier = Modifier.padding(top = 16.dp),
            description = stringResource(R.string.app_language_sync_description),
            isChecked = uiState.isSyncEnabled,
            isLoggedIn = uiState.isLoggedIn,
            onToggle = { onEvent(AppLanguageUiEvent.SyncToggleClicked(it)) },
            onBlockedClick = { onEvent(AppLanguageUiEvent.SyncToggleBlockedClicked) },
        )
    }
}

@Composable
private fun LanguageItem(
    language: Language,
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    // Why: the radio alone says which language is chosen, so the row and its code chip stay neutral.
    SegmentedListRow(
        // Why: clipped first, so the press ripple follows the row's own corners.
        modifier = Modifier
            .clip(RoundedCornerShape(segmentedListInnerCorner))
            .selectable(
                selected = isSelected,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        color = SegmentedListDefaults.sheetRowColor,
    ) {
        RadioButton(
            selected = isSelected,
            onClick = null,
        )
        Text(
            text = name,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
        )
        LanguageCodeChip(code = language.toCode())
    }
}

@Composable
private fun LanguageCodeChip(code: String) {
    Text(
        text = code,
        modifier = Modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = RoundedCornerShape(6.dp),
            ).padding(
                horizontal = 6.dp,
                vertical = 2.dp,
            ),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun Language.toCode(): String = when (this) {
    Language.ENGLISH -> "EN"
    Language.PORTUGUESE_BRAZIL -> "PT"
    Language.SPANISH -> "ES"
}
