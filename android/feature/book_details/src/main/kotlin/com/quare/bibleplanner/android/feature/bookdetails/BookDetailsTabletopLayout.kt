package com.quare.bibleplanner.android.feature.bookdetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.WindowFold
import kotlin.math.roundToInt

private val paneSpacing = 24.dp
private val panePadding = 16.dp

/*
 * Why: on a foldable standing like a laptop the upright half is for reading (the progress and the synopsis) and the
 * half lying flat for touching (the chapters), each scrolling on its own, with nothing across the hinge.
 */
@Composable
internal fun BookDetailsTabletopLayout(
    fold: WindowFold,
    progressCard: @Composable () -> Unit,
    synopsisSection: @Composable () -> Unit,
    chaptersGrid: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    // Why: until the layout knows where it sits in the window it can't tell where the hinge crosses it.
    var topInWindow by remember { mutableStateOf<Int?>(null) }
    val foldTop = with(density) { (fold.bounds.top - (topInWindow ?: 0)).coerceAtLeast(0).toDp() }
    val foldHeight = with(density) { fold.bounds.height.toDp() }
    Column(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates -> topInWindow = coordinates.positionInWindow().y.roundToInt() }
            .alpha(if (topInWindow == null) 0f else 1f)
            .wrapContentWidth()
            .widthIn(max = contentMaxWidth)
            .padding(horizontal = panePadding),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(foldTop)
                .verticalScroll(rememberScrollState())
                .padding(vertical = panePadding),
            horizontalArrangement = Arrangement.spacedBy(paneSpacing),
        ) {
            Box(modifier = Modifier.weight(1f)) {
                progressCard()
            }
            Box(modifier = Modifier.weight(1f)) {
                synopsisSection()
            }
        }
        Spacer(modifier = Modifier.height(foldHeight))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(vertical = panePadding),
        ) {
            chaptersGrid()
        }
    }
}
