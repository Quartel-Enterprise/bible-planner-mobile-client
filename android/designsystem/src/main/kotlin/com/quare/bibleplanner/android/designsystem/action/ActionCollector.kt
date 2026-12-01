package com.quare.bibleplanner.android.designsystem.action

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest

@Composable
fun <T> ActionCollector(
    flow: Flow<T>,
    emit: suspend (T) -> Unit,
) {
    // Why: the effect outlives recompositions, so it calls the latest emit rather than the first one's captures.
    val currentEmit by rememberUpdatedState(emit)
    LaunchedEffect(key1 = Unit) {
        flow.collectLatest {
            currentEmit(it)
        }
    }
}
