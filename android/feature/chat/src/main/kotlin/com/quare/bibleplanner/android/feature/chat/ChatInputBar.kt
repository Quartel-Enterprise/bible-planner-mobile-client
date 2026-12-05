package com.quare.bibleplanner.android.feature.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.text.rememberSyncedTextFieldState
import com.quare.bibleplanner.feature.chat.presentation.model.ChatInputMode
import com.quare.bibleplanner.feature.chat.presentation.model.ChatQuotaUiModel

private val sendButtonSize = 48.dp
private val lockedBarHeight = 56.dp
private val cooldownBarHeight = 48.dp
private val inputMaxHeight = 120.dp
private val quotaIconSize = 16.dp

@Composable
internal fun ChatInputBar(
    input: String,
    mode: ChatInputMode,
    cooldownSeconds: Int,
    contextLabel: String?,
    quota: ChatQuotaUiModel?,
    onInputChange: (String) -> Unit,
    onSendClick: () -> Unit,
    onSubscribeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when (mode) {
            ChatInputMode.LOCKED -> ChatLockedButton(onSubscribeClick)

            ChatInputMode.COOLDOWN -> ChatCooldownButton(cooldownSeconds)

            ChatInputMode.ENABLED -> ChatComposerRow(
                input = input,
                contextLabel = contextLabel,
                onInputChange = onInputChange,
                onSendClick = onSendClick,
            )
        }
        if (quota != null && mode != ChatInputMode.LOCKED) ChatQuotaRow(quota)
    }
}

@Composable
private fun ChatComposerRow(
    input: String,
    contextLabel: String?,
    onInputChange: (String) -> Unit,
    onSendClick: () -> Unit,
) {
    val synced = rememberSyncedTextFieldState(
        value = input,
        onValueChange = onInputChange,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        OutlinedTextField(
            state = synced.textFieldState,
            modifier = Modifier
                .weight(1f)
                .heightIn(max = inputMaxHeight),
            placeholder = {
                Text(
                    text = contextLabel
                        ?.let { stringResource(R.string.chat_input_placeholder_with_context, it) }
                        ?: stringResource(R.string.chat_input_placeholder_generic),
                )
            },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            shape = CircleShape,
        )
        FilledIconButton(
            onClick = {
                synced.sendLatest()
                onSendClick()
            },
            modifier = Modifier.size(sendButtonSize),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
            ),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = stringResource(R.string.chat_send),
            )
        }
    }
}

@Composable
private fun ChatLockedButton(onSubscribeClick: () -> Unit) {
    Button(
        onClick = onSubscribeClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = lockedBarHeight),
    ) {
        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            modifier = Modifier.size(quotaIconSize),
        )
        Text(
            text = stringResource(R.string.chat_locked_input),
            modifier = Modifier.padding(start = 8.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun ChatCooldownButton(cooldownSeconds: Int) {
    // Why: nothing can be tapped while the wait runs, so it reads as a status line and not as a disabled button.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = cooldownBarHeight)
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = CircleShape,
            ).padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(
            space = 8.dp,
            alignment = Alignment.CenterHorizontally,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.HourglassTop,
            contentDescription = null,
            modifier = Modifier.size(quotaIconSize),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(R.string.chat_cooldown_input, cooldownSeconds),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ChatQuotaRow(quota: ChatQuotaUiModel) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(
            space = 6.dp,
            alignment = Alignment.CenterHorizontally,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Bolt,
            contentDescription = null,
            modifier = Modifier.size(quotaIconSize),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = pluralStringResource(
                R.plurals.chat_free_questions_left,
                quota.remainingFree,
                quota.remainingFree,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
