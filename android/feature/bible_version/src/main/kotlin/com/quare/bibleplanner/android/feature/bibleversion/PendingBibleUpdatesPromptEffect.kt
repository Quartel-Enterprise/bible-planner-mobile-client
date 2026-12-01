package com.quare.bibleplanner.android.feature.bibleversion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.PendingBibleUpdatesNavRoute
import com.quare.bibleplanner.feature.bibleversion.domain.usecase.ShouldShowBibleUpdatePromptUseCase
import org.koin.compose.koinInject

/*
 * Why: the native root's take on the Compose root's PendingBibleUpdatesPromptOverlay: once per activity, it opens the
 * pending Bible updates prompt when there are new revisions to offer. Saved, so a rotation doesn't ask again.
 */
@Composable
fun PendingBibleUpdatesPromptEffect() {
    val shouldShowBibleUpdatePrompt = koinInject<ShouldShowBibleUpdatePromptUseCase>()
    val navigator = koinInject<Navigator>()
    var hasChecked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(hasChecked) {
        if (hasChecked) return@LaunchedEffect
        val shouldPrompt = shouldShowBibleUpdatePrompt()
        hasChecked = true
        if (shouldPrompt) navigator.navigate(PendingBibleUpdatesNavRoute)
    }
}
