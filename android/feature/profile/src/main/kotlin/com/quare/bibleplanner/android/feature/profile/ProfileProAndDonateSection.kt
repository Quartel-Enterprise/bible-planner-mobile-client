package com.quare.bibleplanner.android.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.SegmentedListTitle
import com.quare.bibleplanner.android.designsystem.list.segmentedListOuterCorner
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.android.designsystem.transition.sharedElementWithRelayoutOf
import com.quare.bibleplanner.core.provider.billing.domain.model.SubscriptionStatus
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileOptionItemType
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiEvent
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiState
import software.quare.loadable.Loadable
import software.quare.loadable.valueOrNull

private val cardShape = RoundedCornerShape(segmentedListOuterCorner)
private val cardMinHeight = 72.dp

@Composable
internal fun ProfileProAndDonateSection(
    state: ProfileUiState,
    transitionScopes: TransitionScopes?,
    onEvent: (ProfileUiEvent) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        state.shouldShowDonateOption.valueOrNull()?.let { shouldShowDonate ->
            SegmentedListTitle(
                text = stringResource(
                    if (shouldShowDonate) R.string.profile_pro_and_support else R.string.profile_pro_section,
                ),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val cardModifier = Modifier
                .weight(1f)
                .fillMaxHeight()
            if (state.isProCardVisible.valueOrNull() == true) {
                when (val subscriptionStatus = state.subscriptionStatus) {
                    Loadable.Loading -> ProCardSkeleton(modifier = cardModifier)

                    is Loadable.Loaded -> when (subscriptionStatus.value) {
                        // Why: the invitation to subscribe is the one tonal card of the tab; a subscriber's is neutral.
                        SubscriptionStatus.Free -> ProfileActionCard(
                            modifier = cardModifier,
                            titleContent = { BecomeProTitle(transitionScopes = transitionScopes) },
                            subtitle = stringResource(R.string.profile_become_pro_subtitle),
                            icon = Icons.Rounded.WorkspacePremium,
                            isTonal = true,
                            onClick = { onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.BECOME_PRO)) },
                        )

                        is SubscriptionStatus.Pro -> ProfileActionCard(
                            modifier = cardModifier,
                            titleContent = { ActionCardTitle(text = stringResource(R.string.profile_you_re_pro)) },
                            subtitle = stringResource(R.string.profile_pro_description_simple),
                            icon = Icons.Rounded.WorkspacePremium,
                            isTonal = false,
                            onClick = { onEvent(ProfileUiEvent.OnProCardClick) },
                        )

                        null -> Unit
                    }
                }
            }
            if (state.shouldShowDonateOption.valueOrNull() == true) {
                ProfileActionCard(
                    modifier = cardModifier,
                    titleContent = { ActionCardTitle(text = stringResource(R.string.profile_donate_option)) },
                    subtitle = stringResource(R.string.profile_donate_subtitle),
                    icon = Icons.Rounded.VolunteerActivism,
                    isTonal = false,
                    onClick = { onEvent(ProfileUiEvent.OnItemClick(ProfileOptionItemType.DONATE)) },
                )
            }
        }
    }
}

@Composable
private fun BecomeProTitle(transitionScopes: TransitionScopes?) {
    // Why: in a narrow card the second word drops to the next line whole, instead of breaking letter by letter.
    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        ActionCardTitle(
            text = stringResource(R.string.profile_become_pro_part_1),
            modifier = Modifier.sharedElementWithRelayoutOf(
                transitionScopes = transitionScopes,
                key = BECOME_PRO_PART_1_KEY,
            ),
        )
        ActionCardTitle(
            text = stringResource(R.string.profile_become_pro_part_2),
            modifier = Modifier.sharedElementWithRelayoutOf(
                transitionScopes = transitionScopes,
                key = BECOME_PRO_PART_2_KEY,
            ),
        )
    }
}

@Composable
private fun ActionCardTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun ProfileActionCard(
    titleContent: @Composable () -> Unit,
    subtitle: String,
    icon: ImageVector,
    isTonal: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Why: on the secondary container only its own "on" role keeps contrast in every scheme.
    val contentColor = if (isTonal) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = cardShape,
        color = if (isTonal) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = cardMinHeight)
                .padding(
                    horizontal = 16.dp,
                    vertical = 12.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isTonal) contentColor else MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
                titleContent()
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isTonal) contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ProCardSkeleton(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        // Why: the same row as the loaded card, so the section keeps its height when the status arrives.
        Row(
            modifier = Modifier
                .heightIn(min = cardMinHeight)
                .padding(
                    horizontal = 16.dp,
                    vertical = 12.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfileSkeletonBox(
                modifier = Modifier.size(24.dp),
                shape = CircleShape,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ProfileSkeletonBox(modifier = Modifier.fillMaxWidth(0.6f).height(18.dp))
                ProfileSkeletonBox(modifier = Modifier.fillMaxWidth().height(14.dp))
            }
        }
    }
}
