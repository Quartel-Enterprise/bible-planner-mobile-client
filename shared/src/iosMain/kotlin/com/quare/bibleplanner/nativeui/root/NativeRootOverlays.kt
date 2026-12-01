package com.quare.bibleplanner.nativeui.root

import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.nativeui.NativeOverlayCardHost
import com.quare.bibleplanner.nativeui.NativeScreen
import com.quare.bibleplanner.nativeui.NativeScreenFactory
import com.quare.bibleplanner.ui.utils.AppSnackbarController
import com.quare.bibleplanner.ui.utils.model.AppSnackbarMessage
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.getString
import org.koin.mp.KoinPlatform

// Why: a message of the root's snackbar, its text already in the in-app language.
class NativeSnackbarMessage internal constructor(
    val text: String,
    val isDismissible: Boolean,
)

/*
 * Why: what RootAppNavDisplay draws over the screens besides the back stack, for the SwiftUI root: the snackbar every
 * screen shows its messages on (AppSnackbarController, which outlives the screen that sends to it), and the card that
 * follows the day studies generating in the background. Swift keeps one for the root's lifetime and disposes it with
 * the root. The in-app update download the Compose root also shows never starts on iOS, which updates through the
 * App Store.
 */
class NativeRootOverlays(
    screenFactory: NativeScreenFactory,
    onCardLayoutChange: () -> Unit,
) {
    private val scope = MainScope()

    // Why: tells Swift whether the card shows and how tall it is, so the root hosts its view at that height only.
    val cardHost = NativeOverlayCardHost(onChange = onCardLayoutChange)

    val card: NativeScreen = screenFactory.createDayStudyBackgroundGenerationScreen(cardHost)

    /*
     * Why: a shared Compose screen (the login sheet) still sends a string resource, which is read here as it shows,
     * as RootAppNavDisplay reads it; SwiftUI screens send the text they resolved.
     */
    val snackbarWatcher: FlowWatcher<NativeSnackbarMessage> = FlowWatcher(
        flow = KoinPlatform.getKoin().get<AppSnackbarController>().messages.map { message ->
            NativeSnackbarMessage(
                text = when (message) {
                    is AppSnackbarMessage.Resource -> getString(message.stringResource)
                    is AppSnackbarMessage.Text -> message.text
                },
                isDismissible = message.isDismissible,
            )
        },
        scope = scope,
    )

    fun dispose() {
        scope.cancel()
        card.dispose()
    }
}
