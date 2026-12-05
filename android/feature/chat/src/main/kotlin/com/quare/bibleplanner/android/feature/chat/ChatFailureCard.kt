package com.quare.bibleplanner.android.feature.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.feature.chat.domain.model.ChatSendFailureModel

private val cardShape = RoundedCornerShape(16.dp)
private val failureIconSize = 24.dp
private val retryIconSize = 18.dp

@Composable
internal fun ChatFailureCard(
    failure: ChatSendFailureModel,
    cooldownSeconds: Int,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (failure is ChatSendFailureModel.LimitReached) return
    val isRateLimited = failure is ChatSendFailureModel.RateLimited
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (isRateLimited) Icons.Rounded.Schedule else Icons.Rounded.CloudOff,
                contentDescription = null,
                modifier = Modifier.size(failureIconSize),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(
                        if (isRateLimited) R.string.chat_rate_limit_title else R.string.chat_offline_title,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(
                        if (isRateLimited) R.string.chat_rate_limit_message else R.string.chat_offline_message,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (isRateLimited && cooldownSeconds > 0) {
                    Text(
                        text = stringResource(R.string.chat_rate_limit_countdown, cooldownSeconds),
                        modifier = Modifier
                            .background(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = CircleShape,
                            ).padding(
                                horizontal = 12.dp,
                                vertical = 6.dp,
                            ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    // Why: the send button stays the screen's one filled action, so retrying is outlined.
                    OutlinedButton(onClick = onRetryClick) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(retryIconSize),
                        )
                        Text(
                            text = stringResource(R.string.chat_retry),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }
        }
    }
}
