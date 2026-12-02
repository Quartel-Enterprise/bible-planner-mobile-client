package com.quare.bibleplanner.android.feature.chat.screenshots

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.android.feature.chat.ChatContent
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.ui.theme.AppTheme
import com.quare.bibleplanner.ui.theme.model.LocalTheme
import kotlinx.coroutines.flow.emptyFlow

// Why: the prefix is the listing's order, the same slot the shared screen's shot held (see docs/store-listing-screenshots.md).
internal const val CHAT_SCREENSHOT = "09_chat"

/** The native chat as the Play listing shows it: dark, in the shared theme's colors like the app root draws it. */
@Composable
internal fun ChatStoreScreenshotContent(locale: String) {
    CompositionLocalProvider(LocalTheme provides Theme.DARK) {
        AppTheme {
            ExpressiveTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    ChatContent(
                        uiState = sampleChatUiState(locale),
                        scrollToBottomRequests = emptyFlow(),
                        onEvent = {},
                        onNavigateBack = {},
                    )
                }
            }
        }
    }
}
