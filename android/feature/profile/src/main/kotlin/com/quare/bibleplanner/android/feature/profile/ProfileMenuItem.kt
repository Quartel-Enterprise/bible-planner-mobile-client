package com.quare.bibleplanner.android.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.SegmentedListTitle
import com.quare.bibleplanner.android.designsystem.list.segmentedListGap
import com.quare.bibleplanner.android.designsystem.list.segmentedListInnerCorner
import com.quare.bibleplanner.android.designsystem.list.segmentedListOuterCorner

private val rowShape = RoundedCornerShape(segmentedListInnerCorner)
private val groupShape = RoundedCornerShape(segmentedListOuterCorner)
private val leadingTileSize = 40.dp
private val leadingIconSize = 22.dp
private val rowWithSubtitleMinHeight = 64.dp
private val rowMinHeight = 56.dp

@Composable
internal fun ProfileMenuItem(
    title: String,
    icon: Painter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    isSubtitleLoading: Boolean = false,
    headlineModifier: Modifier = Modifier,
    trailingContent: @Composable (() -> Unit)? = { ProfileChevronIcon() },
) {
    val hasSecondLine = subtitle != null || isSubtitleLoading
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = rowShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = if (hasSecondLine) rowWithSubtitleMinHeight else rowMinHeight)
                .padding(
                    horizontal = 16.dp,
                    vertical = 8.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfileLeadingIconTile(icon = icon)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    modifier = headlineModifier,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                when {
                    isSubtitleLoading -> ProfileSkeletonBox(
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .width(120.dp)
                            .height(14.dp),
                    )

                    subtitle != null -> Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            trailingContent?.invoke()
        }
    }
}

// Why: every row's glyph sits in the same neutral circle, so no row claims an accent (or a red) of its own.
@Composable
internal fun ProfileLeadingIconTile(
    icon: Painter,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(leadingTileSize)
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = icon,
            contentDescription = null,
            modifier = Modifier.size(leadingIconSize),
            tint = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
internal fun ProfileChevronIcon() {
    Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/*
 * Why: a Material 3 Expressive segmented list. The rows are their own surfaces a hair apart, and clipping the
 * group rounds only its outer corners, so a section doesn't have to tell each row where it sits.
 */
@Composable
internal fun ProfileMenuSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SegmentedListTitle(text = title)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(groupShape),
            verticalArrangement = Arrangement.spacedBy(segmentedListGap),
            content = content,
        )
    }
}
