package com.quare.bibleplanner.android.feature.contactsupport

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.android.designsystem.clipboard.toClipEntry
import com.quare.bibleplanner.android.designsystem.theme.ExpressiveTheme
import com.quare.bibleplanner.core.model.route.ContactSupportNavRoute
import com.quare.bibleplanner.core.model.route.getSheetPane
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiAction
import com.quare.bibleplanner.feature.contactsupport.presentation.viewmodel.ContactSupportViewModel
import org.koin.compose.viewmodel.koinViewModel

internal fun ContactSupportNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    metadata = getSheetPane(),
) {
    val viewModel = koinViewModel<ContactSupportViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val snackbarHostState = remember { SnackbarHostState() }
    /*
     * Why: a second tap before the email app shows up would open it twice. The guard lifts when the user comes back to
     * the app, or at once when the launch fails, so it never depends on how fast the app starts.
     */
    var isOpeningEmail by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { isOpeningEmail = false }
    ActionCollector(viewModel.uiAction) { uiAction ->
        when (uiAction) {
            is ContactSupportUiAction.OpenLink -> if (!isOpeningEmail) {
                isOpeningEmail = context.openEmailApp(uiAction.url)
                /*
                 * Why: with no email app, or a launch the system refused, the tap did nothing at all; the message
                 * points to the address and its copy button.
                 */
                if (!isOpeningEmail) {
                    snackbarHostState.showSnackbar(context.getString(R.string.contact_support_no_email_app))
                }
            }

            is ContactSupportUiAction.Copy -> clipboard.setClipEntry(uiAction.text.toClipEntry())

            /*
             * Why: from Android 13 the system confirms every copy itself, and Android asks apps not to show a second
             * confirmation on top of it.
             */
            ContactSupportUiAction.NotifyEmailCopied -> if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                snackbarHostState.showSnackbar(context.getString(R.string.contact_support_email_copied))
            }
        }
    }
    ExpressiveTheme {
        ContactSupportContent(
            uiState = uiState,
            snackbarHostState = snackbarHostState,
            onEvent = viewModel::onEvent,
        )
    }
}

private fun Context.openEmailApp(mailto: String): Boolean = try {
    startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse(mailto)))
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: SecurityException) {
    // Why: a work profile policy or a non-exported mail activity can refuse the launch, like no email app.
    false
}
