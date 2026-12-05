package com.quare.bibleplanner.android.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.avatar.ProfileAvatarImage
import com.quare.bibleplanner.core.profile.domain.model.photoBytes
import com.quare.bibleplanner.core.profile.domain.model.photoUrl
import com.quare.bibleplanner.feature.profile.domain.model.AccountStatusModel
import com.quare.bibleplanner.feature.profile.presentation.model.ProfileUiEvent

private val avatarSize = 56.dp
private val statusIconSize = 28.dp
private val cardShape = RoundedCornerShape(28.dp)

@Composable
internal fun ProfileAccountCard(
    accountStatusModel: AccountStatusModel,
    onEvent: (ProfileUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AccountLeadingIcon(
                    accountStatusModel = accountStatusModel,
                    onAvatarClick = { onEvent(ProfileUiEvent.OnAvatarClick) },
                )
                Column(modifier = Modifier.weight(1f)) {
                    AccountHeadlineText(accountStatusModel = accountStatusModel)
                    AccountSupportingText(accountStatusModel = accountStatusModel)
                }
                if (accountStatusModel is AccountStatusModel.LoggedIn) {
                    ProfileEditButton(onClick = { onEvent(ProfileUiEvent.OnEditProfileClick) })
                }
            }
            if (accountStatusModel == AccountStatusModel.LoggedOut) {
                Button(
                    onClick = { onEvent(ProfileUiEvent.OnLoginClick) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                ) {
                    LoginButtonText()
                }
            }
            // Why: a session that failed to load left the card with no way forward; signing in again is the way out.
            if (accountStatusModel == AccountStatusModel.Error) {
                FilledTonalButton(
                    onClick = { onEvent(ProfileUiEvent.OnLoginClick) },
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                ) {
                    LoginButtonText()
                }
            }
        }
    }
    if (accountStatusModel is AccountStatusModel.LoggedIn) {
        Surface(
            onClick = { onEvent(ProfileUiEvent.OnAccountCardClick) },
            modifier = modifier.fillMaxWidth(),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) { content() }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) { content() }
    }
}

@Composable
private fun LoginButtonText() {
    Text(
        text = stringResource(R.string.profile_login_card_button),
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun AccountLeadingIcon(
    accountStatusModel: AccountStatusModel,
    onAvatarClick: () -> Unit,
) {
    when (accountStatusModel) {
        AccountStatusModel.Error -> AccountStatusIconTile(
            icon = Icons.Default.ErrorOutline,
            tint = MaterialTheme.colorScheme.error,
        )

        AccountStatusModel.Loading -> ProfileSkeletonBox(
            modifier = Modifier.size(avatarSize),
            shape = CircleShape,
        )

        is AccountStatusModel.LoggedIn -> {
            val profile = accountStatusModel.profile
            ProfileAvatarImage(
                photoUrl = profile.avatar.photoUrl,
                photoBytes = profile.avatar.photoBytes,
                displayName = profile.displayName,
                size = avatarSize,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onAvatarClick),
            )
        }

        AccountStatusModel.LoggedOut -> AccountStatusIconTile(
            icon = Icons.Default.Person,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AccountStatusIconTile(
    icon: ImageVector,
    tint: Color,
) {
    Box(
        modifier = Modifier
            .size(avatarSize)
            .background(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(statusIconSize),
            tint = tint,
        )
    }
}

@Composable
private fun AccountHeadlineText(accountStatusModel: AccountStatusModel) {
    val text = when (accountStatusModel) {
        AccountStatusModel.Error -> stringResource(R.string.profile_login_card_error_title)

        AccountStatusModel.Loading -> {
            ProfileSkeletonBox(modifier = Modifier.fillMaxWidth(0.5f).height(18.dp))
            return
        }

        is AccountStatusModel.LoggedIn ->
            accountStatusModel.profile.displayName ?: stringResource(R.string.profile_login_card_no_name)

        AccountStatusModel.LoggedOut -> stringResource(R.string.profile_login_card_title)
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun AccountSupportingText(accountStatusModel: AccountStatusModel) {
    val text = when (accountStatusModel) {
        AccountStatusModel.Error -> stringResource(R.string.profile_login_card_error_subtitle)

        AccountStatusModel.Loading -> {
            ProfileSkeletonBox(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .fillMaxWidth(0.7f)
                    .height(14.dp),
            )
            return
        }

        is AccountStatusModel.LoggedIn -> accountStatusModel.profile.email

        AccountStatusModel.LoggedOut -> stringResource(R.string.profile_login_card_subtitle)
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}
