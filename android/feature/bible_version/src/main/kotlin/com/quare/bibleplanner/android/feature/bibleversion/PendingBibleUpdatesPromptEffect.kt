package com.quare.bibleplanner.android.feature.bibleversion

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.PendingBibleUpdatesNavRoute
import com.quare.bibleplanner.feature.bibleversion.presentation.PendingBibleUpdatesPromptViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

/*
 * Why: the native root's pending Bible updates prompt. The shared ViewModel checks once per activity whether there
 * are new revisions to offer, and the effect opens the prompt then. It copies the shared Compose root's
 * PendingBibleUpdatesPromptOverlay (feature/preferences/bible_version), which leaves with that root, so Android
 * keeps no dependency on it: apply a timing or ordering fix to both.
 */
@Composable
fun PendingBibleUpdatesPromptEffect() {
    val viewModel = koinViewModel<PendingBibleUpdatesPromptViewModel>()
    val navigator = koinInject<Navigator>()
    val shouldPrompt by viewModel.shouldPrompt.collectAsState()
    LaunchedEffect(shouldPrompt) {
        if (shouldPrompt) {
            viewModel.onPromptConsumed()
            navigator.navigate(PendingBibleUpdatesNavRoute)
        }
    }
}
