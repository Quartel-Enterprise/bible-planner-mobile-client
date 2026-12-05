package com.quare.bibleplanner.android.feature.day

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.segmentedListOuterCorner
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyCardMode
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyCardUiModel
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyGenerationPhase
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyGenerationUiModel
import software.quare.loadable.isLoading
import software.quare.loadable.valueOrNull

private val cardMinHeight = 64.dp
private val cardButtonHeight = 40.dp
private val cardIconSize = 40.dp
internal val dayStudyCardSkeletonHeight = 72.dp

/*
 * Why: generating the study is the day's one filled action, so the card itself stays a neutral surface: no
 * primaryContainer, and a neutral badge, as every other row of the screen.
 */
@Composable
internal fun DayStudyCard(
    card: DayStudyCardUiModel,
    generation: DayStudyGenerationUiModel?,
    isOpening: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLocked = card.mode == DayStudyCardMode.LOCKED && generation == null
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(segmentedListOuterCorner),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = cardMinHeight)
                .padding(
                    horizontal = 16.dp,
                    vertical = 8.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DayStudyCardIcon(isLocked = isLocked)
            if (generation == null) {
                DayStudyIdleColumn(
                    card = card,
                    modifier = Modifier.weight(1f),
                )
            } else {
                DayStudyGeneratingColumn(
                    generation = generation,
                    modifier = Modifier.weight(1f),
                )
            }
            DayStudyCardButton(
                label = stringResource(if (generation == null) card.toButtonLabel() else R.string.day_study_card_view),
                isLoading = isOpening && generation == null,
                onClick = onClick,
            )
        }
    }
}

@Composable
private fun DayStudyCardIcon(isLocked: Boolean) {
    Box(
        modifier = Modifier
            .size(cardIconSize)
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (isLocked) Icons.Rounded.Lock else Icons.Rounded.AutoAwesome,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun DayStudyIdleColumn(
    card: DayStudyCardUiModel,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        // Why: at a large font or beside a long button label the badge drops below the title instead of squeezing it.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.day_study_card_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            DayStudyCardBadge(card = card)
        }
        Text(
            text = card.toSubtitle(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DayStudyGeneratingColumn(
    generation: DayStudyGenerationUiModel,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.day_study_card_generating_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = stringResource(generation.activePhase.toTitleRes()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            trackColor = MaterialTheme.colorScheme.outlineVariant,
            strokeCap = StrokeCap.Round,
        )
    }
}

@Composable
private fun DayStudyCardBadge(card: DayStudyCardUiModel) {
    if (card.mode == null) return
    val isGenerated = card.mode == DayStudyCardMode.VIEW
    val isProBadge = card.isPro || card.mode == DayStudyCardMode.LOCKED
    val remainingFree = card.quota.valueOrNull()?.remainingFree ?: 0
    val text = when {
        isGenerated -> stringResource(R.string.day_study_card_generated)
        isProBadge -> stringResource(R.string.day_study_card_pro_badge)
        card.quota.isLoading() || remainingFree <= 0 -> return
        else -> stringResource(R.string.day_study_card_quota_free, remainingFree)
    }
    Text(
        text = text,
        modifier = Modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                shape = CircleShape,
            ).padding(
                horizontal = 10.dp,
                vertical = 3.dp,
            ),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
    )
}

@Composable
private fun DayStudyCardButton(
    label: String,
    isLoading: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = !isLoading,
        modifier = Modifier.heightIn(min = cardButtonHeight),
        contentPadding = PaddingValues(
            horizontal = 16.dp,
            vertical = 8.dp,
        ),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = LocalContentColor.current,
                strokeWidth = 2.dp,
            )
        } else {
            Text(text = label)
        }
    }
}

@Composable
private fun DayStudyCardUiModel.toSubtitle(): String = when (mode) {
    null,
    DayStudyCardMode.GENERATE,
    -> stringResource(
        if (isPro) R.string.day_study_card_generate_hint_pro else R.string.day_study_card_generate_hint,
    )

    DayStudyCardMode.VIEW -> stringResource(R.string.day_study_card_view_hint)

    DayStudyCardMode.LOCKED -> stringResource(
        R.string.day_study_card_exhausted_subtitle,
        quota.valueOrNull()?.freeLimit ?: 0,
    )
}

@StringRes
private fun DayStudyCardUiModel.toButtonLabel(): Int = when (mode) {
    null,
    DayStudyCardMode.GENERATE,
    -> R.string.day_study_card_generate

    DayStudyCardMode.VIEW -> R.string.day_study_card_view

    DayStudyCardMode.LOCKED -> if (isRewardedUnlockOffered) {
        R.string.day_study_card_unlock
    } else {
        R.string.day_study_card_subscribe
    }
}

@StringRes
private fun DayStudyGenerationPhase.toTitleRes(): Int = when (this) {
    DayStudyGenerationPhase.READING -> R.string.day_study_card_phase_reading
    DayStudyGenerationPhase.CHAPTERS -> R.string.day_study_card_phase_chapters
    DayStudyGenerationPhase.CONTEXT -> R.string.day_study_card_phase_context
    DayStudyGenerationPhase.QUESTIONS -> R.string.day_study_card_phase_questions
}
