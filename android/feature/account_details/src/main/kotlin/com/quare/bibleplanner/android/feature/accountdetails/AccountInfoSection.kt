package com.quare.bibleplanner.android.feature.accountdetails

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.SegmentedListColumn
import com.quare.bibleplanner.android.designsystem.list.SegmentedListRow
import com.quare.bibleplanner.feature.accountdetails.presentation.model.AccountInfo
import com.quare.bibleplanner.feature.accountdetails.presentation.model.LoginMethod
import software.quare.loadable.Loadable

private const val SKELETON_ROWS = 3
private val providerLogoSize = 18.dp

@Composable
internal fun AccountInfoSection(accountInfo: Loadable<AccountInfo?>) {
    when (accountInfo) {
        Loadable.Loading -> AccountInfoSkeleton()
        is Loadable.Loaded -> accountInfo.value?.let { info -> LoadedAccountInfoColumn(info) }
    }
}

@Composable
private fun LoadedAccountInfoColumn(accountInfo: AccountInfo) {
    val unknownValue = stringResource(R.string.account_details_value_unknown)
    SegmentedListColumn {
        InfoRow(label = stringResource(R.string.account_details_login_method)) {
            LoginMethodLabel(loginMethod = accountInfo.loginMethod)
        }
        InfoRow(label = stringResource(R.string.account_details_last_login)) {
            InfoValueText(
                text = accountInfo.lastSignInAt?.let { instant -> rememberLastLoginLabel(instant) } ?: unknownValue,
            )
        }
        InfoRow(label = stringResource(R.string.account_details_created_at)) {
            InfoValueText(
                text = accountInfo.createdAt?.let { instant -> rememberCreatedAtLabel(instant) } ?: unknownValue,
            )
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: @Composable () -> Unit,
) {
    SegmentedListRow(color = accountRowColor()) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
        )
        // Why: an unweighted value is measured first and could take the whole row, squeezing the label to nothing.
        Box(
            modifier = Modifier.weight(
                weight = 1f,
                fill = false,
            ),
            contentAlignment = Alignment.CenterEnd,
        ) {
            value()
        }
    }
}

@Composable
private fun InfoValueText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End,
    )
}

@Composable
private fun LoginMethodLabel(loginMethod: LoginMethod) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        ProviderLogoIcon(loginMethod = loginMethod)
        InfoValueText(text = stringResource(loginMethod.toLabel()))
    }
}

@Composable
private fun ProviderLogoIcon(loginMethod: LoginMethod) {
    when (loginMethod) {
        LoginMethod.GOOGLE -> Image(
            painter = painterResource(R.drawable.account_details_google_logo),
            contentDescription = null,
            modifier = Modifier.size(providerLogoSize),
        )

        LoginMethod.APPLE -> Icon(
            painter = painterResource(R.drawable.account_details_apple_logo),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(providerLogoSize),
        )

        LoginMethod.OTHER -> return
    }
    Spacer(modifier = Modifier.width(6.dp))
}

@Composable
private fun AccountInfoSkeleton() {
    SegmentedListColumn {
        repeat(SKELETON_ROWS) {
            SegmentedListRow(color = accountRowColor()) {
                PlaceholderBox(
                    modifier = Modifier
                        .fillMaxWidth(0.4f)
                        .height(16.dp),
                )
                Spacer(modifier = Modifier.weight(1f))
                PlaceholderBox(
                    modifier = Modifier
                        .width(96.dp)
                        .height(14.dp),
                )
            }
        }
    }
}

@StringRes
private fun LoginMethod.toLabel(): Int = when (this) {
    LoginMethod.GOOGLE -> R.string.account_details_login_google
    LoginMethod.APPLE -> R.string.account_details_login_apple
    LoginMethod.OTHER -> R.string.account_details_login_other
}
