package com.quare.bibleplanner.ui.utils

import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

// Why: the root reads the copy only as the message shows, since the screen asking may have left composition by then.
fun StringResource.toSnackbarMessage(isDismissible: Boolean): AppSnackbarMessage = AppSnackbarMessage.Resource(
    key = key,
    loadText = { getString(this) },
    isDismissible = isDismissible,
)
