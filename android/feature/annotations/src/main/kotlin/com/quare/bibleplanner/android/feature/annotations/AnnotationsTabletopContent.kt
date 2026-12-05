package com.quare.bibleplanner.android.feature.annotations

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.WindowFold

/*
 * Why: standing half open, the half that stands is for reading and the half lying flat is for touching. The list
 * takes the upright half; the bar with the search and the filters move to the flat one, and nothing lies across the
 * hinge.
 */
@Composable
internal fun AnnotationsTabletopContent(
    fold: WindowFold,
    reading: @Composable () -> Unit,
    controls: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    // Why: the keyboard takes most of the half lying flat, so the list gives up its room and the controls stay whole.
    val isKeyboardShown = WindowInsets.ime.getBottom(density) > 0
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isKeyboardShown) {
                            Modifier.weight(1f)
                        } else {
                            Modifier.height(with(density) { fold.bounds.top.toDp() })
                        },
                    ).windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    ),
                contentAlignment = Alignment.TopCenter,
            ) {
                reading()
            }
            Spacer(
                modifier = Modifier.height(
                    if (isKeyboardShown) 0.dp else with(density) { fold.bounds.height.toDp() },
                ),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isKeyboardShown) Modifier else Modifier.weight(1f))
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                    ),
                content = controls,
            )
        }
    }
}
