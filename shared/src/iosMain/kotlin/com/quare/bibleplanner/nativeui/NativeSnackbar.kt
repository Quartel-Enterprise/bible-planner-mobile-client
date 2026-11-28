package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.ui.utils.AppSnackbarController
import com.quare.bibleplanner.ui.utils.model.AppSnackbarMessage
import org.koin.mp.KoinPlatform

/*
 * Why: a SwiftUI sheet that closes as it confirms something (the day reading complete's "don't show again") can't
 * show the confirmation itself, so it hands its translated text to the shared root's snackbar, as the Compose sheet
 * does through AppSnackbarController.
 */
object NativeSnackbar {
    // Why: Koin throws when it isn't started; without @Throws that terminates the app.
    @Throws(Exception::class)
    fun show(text: String) {
        KoinPlatform.getKoin().get<AppSnackbarController>().show(
            AppSnackbarMessage.Text(
                text = text,
                isDismissible = true,
            ),
        )
    }
}
