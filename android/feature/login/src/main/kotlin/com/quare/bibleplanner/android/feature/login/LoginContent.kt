package com.quare.bibleplanner.android.feature.login

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quare.bibleplanner.android.designsystem.dialog.AppAlertDialog
import com.quare.bibleplanner.android.designsystem.fold.rememberFoldHalfSheetModifier
import com.quare.bibleplanner.android.designsystem.sheet.SheetExitAnimationEffect
import com.quare.bibleplanner.android.designsystem.sheet.blockPointerInput
import com.quare.bibleplanner.android.designsystem.sheet.rememberSheetCloseGuard
import com.quare.bibleplanner.android.designsystem.theme.isDark
import com.quare.bibleplanner.core.model.legal.LegalUrl
import com.quare.bibleplanner.feature.login.domain.model.LoginProvider
import com.quare.bibleplanner.feature.login.presentation.model.LoginError
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiEvent
import com.quare.bibleplanner.feature.login.presentation.model.LoginUiState

private val progressSize = 20.dp
private val providerIconSize = 18.dp
private val buttonMinHeight = 48.dp
private val progressStrokeWidth = 2.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LoginContent(
    uiState: LoginUiState,
    onEvent: (LoginUiEvent) -> Unit,
    onProviderClick: (LoginProvider) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState()
    val sheetCloseGuard = rememberSheetCloseGuard()
    SheetExitAnimationEffect(
        animateOut = sheetState::hide,
        animateBackIn = sheetState::show,
    )
    ModalBottomSheet(
        modifier = rememberFoldHalfSheetModifier(),
        onDismissRequest = { sheetCloseGuard.close { onEvent(LoginUiEvent.DismissClick) } },
        sheetState = sheetState,
        sheetGesturesEnabled = !sheetCloseGuard.isClosing,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .blockPointerInput(isBlocked = sheetCloseGuard.isClosing)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    bottom = 16.dp,
                ),
        ) {
            Text(
                text = stringResource(R.string.login_title),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(16.dp))
            LoginProvidersColumn(
                providers = uiState.enabledProviders,
                loadingProvider = uiState.loadingProvider,
                onProviderClick = onProviderClick,
            )
            uiState.error?.let { error ->
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(error.toMessage()),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = termsText(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(16.dp))
            TextButton(
                modifier = Modifier.heightIn(min = buttonMinHeight),
                onClick = { sheetCloseGuard.close { onEvent(LoginUiEvent.NotNowClick) } },
            ) {
                Text(
                    text = stringResource(R.string.login_not_now),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
    if (uiState.showGoogleSignInUnavailableDialog) {
        AppAlertDialog(
            title = stringResource(R.string.login_google_sign_in_unavailable_title),
            text = stringResource(R.string.login_google_sign_in_unavailable_message),
            confirmText = stringResource(R.string.login_google_sign_in_unavailable_confirm),
            onConfirm = { onEvent(LoginUiEvent.AddGoogleAccountConfirmClick) },
            dismissText = stringResource(R.string.login_google_sign_in_unavailable_dismiss),
            onDismiss = { onEvent(LoginUiEvent.DismissAddGoogleAccountDialog) },
        )
    }
}

@Composable
private fun LoginProvidersColumn(
    providers: List<LoginProvider>,
    loadingProvider: LoginProvider?,
    onProviderClick: (LoginProvider) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        providers.forEach { provider ->
            SocialLoginButton(
                provider = provider,
                isLoading = loadingProvider == provider,
                onClick = { onProviderClick(provider) },
            )
        }
    }
}

/*
 * Why: each provider asks for its own button. Google's is a neutral surface with the colored G; Apple's rules allow
 * only solid black or white, so it is black on a light theme and white on a dark one, never a tinted theme role.
 */
@Composable
private fun SocialLoginButton(
    provider: LoginProvider,
    isLoading: Boolean,
    onClick: () -> Unit,
) {
    val isApple = provider == LoginProvider.APPLE
    val isDark = MaterialTheme.colorScheme.isDark()
    val containerColor = when {
        !isApple -> MaterialTheme.colorScheme.surfaceContainerLowest
        isDark -> Color.White
        else -> Color.Black
    }
    val contentColor = when {
        !isApple -> MaterialTheme.colorScheme.onSurface
        isDark -> Color.Black
        else -> Color.White
    }
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = buttonMinHeight),
        enabled = !isLoading,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = if (isApple) {
            null
        } else {
            BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        },
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = 20.dp,
                vertical = 12.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(
                space = 12.dp,
                alignment = Alignment.CenterHorizontally,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(progressSize),
                    color = contentColor,
                    strokeWidth = progressStrokeWidth,
                )
            } else {
                Image(
                    modifier = Modifier.size(providerIconSize),
                    painter = painterResource(provider.toIcon(isDark = isDark)),
                    contentDescription = null,
                )
                Text(
                    text = stringResource(provider.toText()),
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun termsText(): AnnotatedString {
    val part1 = stringResource(R.string.login_terms_agreement_part_1)
    val termsOfService = stringResource(R.string.login_terms_of_service)
    val part2 = stringResource(R.string.login_terms_agreement_part_2)
    val privacyPolicy = stringResource(R.string.login_privacy_policy)
    val part3 = stringResource(R.string.login_terms_agreement_part_3)
    val linkStyles = TextLinkStyles(style = SpanStyle(textDecoration = TextDecoration.Underline))
    return buildAnnotatedString {
        append(part1)
        withLink(
            LinkAnnotation.Url(
                url = LegalUrl.TERMS_OF_SERVICE,
                styles = linkStyles,
            ),
        ) {
            append(termsOfService)
        }
        append(part2)
        withLink(
            LinkAnnotation.Url(
                url = LegalUrl.PRIVACY_POLICY,
                styles = linkStyles,
            ),
        ) {
            append(privacyPolicy)
        }
        append(part3)
    }
}

@StringRes
private fun LoginProvider.toText(): Int = when (this) {
    LoginProvider.GOOGLE -> R.string.login_continue_with_google
    LoginProvider.APPLE -> R.string.login_continue_with_apple
}

@DrawableRes
private fun LoginProvider.toIcon(isDark: Boolean): Int = when (this) {
    LoginProvider.GOOGLE -> R.drawable.login_google_icon_color

    // Why: the Apple button is the inverse of the theme, so its mark is too: white on the light theme's black button.
    LoginProvider.APPLE -> if (isDark) R.drawable.login_apple_icon_dark else R.drawable.login_apple_icon_white
}

@StringRes
private fun LoginError.toMessage(): Int = when (this) {
    LoginError.CONNECTION -> R.string.login_error_connection
    LoginError.EMAIL_REQUIRED -> R.string.login_error_email_required
    LoginError.GENERIC -> R.string.login_error_try_again_later
}
