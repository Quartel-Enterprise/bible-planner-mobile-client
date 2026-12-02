package com.quare.bibleplanner.android.feature.read.screenshots

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.quare.bibleplanner.android.designsystem.theme.AppTheme
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.feature.read.ReadNarrowScreen
import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme

// Why: the prefix is the listing's order, the same slot the shared screen's shot held (see docs/store-listing-screenshots.md).
internal const val READ_SCREENSHOT = "02_read"

/**
 * The native reader as the Play listing shows it: dark, in the app's colors like the app root draws it,
 * and in its narrow layout on every form factor, as the shared shot was.
 */
@Composable
internal fun ReadStoreScreenshotContent(
    locale: String,
    areVersesHighlighted: Boolean = false,
) {
    AppTheme(
        theme = Theme.DARK,
        contrastType = ContrastType.Standard,
    ) {
        ExpressiveTheme {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                ReadNarrowScreen(
                    state = sampleReadUiState(
                        locale = locale,
                        areVersesHighlighted = areVersesHighlighted,
                    ),
                    listening = sampleListeningUiState(locale),
                    onEvent = {},
                    onListeningEvent = {},
                )
            }
        }
    }
}
