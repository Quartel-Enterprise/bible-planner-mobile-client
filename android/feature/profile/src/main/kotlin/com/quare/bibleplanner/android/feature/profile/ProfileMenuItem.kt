package com.quare.bibleplanner.android.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.SegmentedListColumn
import com.quare.bibleplanner.android.designsystem.list.SegmentedListIconTile
import com.quare.bibleplanner.android.designsystem.list.SegmentedListRow
import com.quare.bibleplanner.android.designsystem.list.SegmentedListTitle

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
    SegmentedListRow(
        modifier = modifier,
        onClick = onClick,
        minHeight = if (hasSecondLine) rowWithSubtitleMinHeight else rowMinHeight,
    ) {
        SegmentedListIconTile(icon = icon)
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

@Composable
internal fun ProfileChevronIcon() {
    Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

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
        SegmentedListColumn(content = content)
    }
}
