package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyBadgeModel

/*
 * Why: the study is what the end of a chapter offers next, so its entry stands out as a tonal surface with the
 * badge of what the tap costs. It holds no filled button: the accents are the bar's study and read pills. On
 * secondaryContainer only onSecondaryContainer is legible in every contrast scheme, so the icon and the badge sit
 * on their own neutral surfaces.
 */
@Composable
internal fun ChapterStudyEntryCard(
    chapterLabel: String?,
    badge: ChapterStudyBadgeModel?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.read_chapter_study_card_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    badge?.let { ChapterStudyBadge(badge = it) }
                }
                Text(
                    text = if (chapterLabel == null) {
                        stringResource(R.string.read_chapter_study_card_subtitle)
                    } else {
                        stringResource(R.string.read_chapter_study_card_subtitle_with_chapter, chapterLabel)
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun ChapterStudyBadge(badge: ChapterStudyBadgeModel) {
    Text(
        text = when (badge) {
            is ChapterStudyBadgeModel.Free -> stringResource(R.string.read_study_badge_free, badge.remaining)
            ChapterStudyBadgeModel.Generated -> stringResource(R.string.read_study_badge_generated)
            ChapterStudyBadgeModel.Pro -> stringResource(R.string.read_study_badge_pro)
        },
        modifier = Modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = CircleShape,
            ).padding(
                horizontal = 9.dp,
                vertical = 2.dp,
            ),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
    )
}
