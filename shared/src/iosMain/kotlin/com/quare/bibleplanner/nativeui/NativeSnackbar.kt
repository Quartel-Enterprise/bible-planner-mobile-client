package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.ui.utils.AppSnackbarController
import com.quare.bibleplanner.ui.utils.model.AppSnackbarMessage
import org.koin.mp.KoinPlatform

/*
 * Why: a SwiftUI sheet whose message outlives it (the login closes as it signs in) shows it in the Compose root's
 * snackbar host, under the screens the sheet leaves, as its Compose version does.
 */
object NativeSnackbar {
    fun show(text: String) {
        KoinPlatform.getKoin().get<AppSnackbarController>().show(
            AppSnackbarMessage.Text(
                text = text,
                isDismissible = false,
            ),
        )
    }
}
