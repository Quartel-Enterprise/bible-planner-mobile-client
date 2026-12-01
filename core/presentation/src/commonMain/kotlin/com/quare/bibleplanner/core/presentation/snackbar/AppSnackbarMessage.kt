package com.quare.bibleplanner.core.presentation.snackbar

sealed interface AppSnackbarMessage {
    val isDismissible: Boolean

    /*
     * Why: the shared Compose screens read their copy from their own Compose resources, which only they can see,
     * and the root resolves it when the message shows, since the screen asking may have left composition by then
     * (the login sheet closing on success). A lambda rather than a StringResource keeps this module free of Compose;
     * key is the resource's own key, which names the message in logs (the agent CLI) without loading it.
     */
    class Resource(
        val key: String,
        val loadText: suspend () -> String,
        override val isDismissible: Boolean,
    ) : AppSnackbarMessage

    /*
     * Why: native Android screens read their copy from Android res, and SwiftUI from its string tables, so they
     * hand the root snackbar host the text they already resolved.
     */
    data class Text(
        val text: String,
        override val isDismissible: Boolean,
    ) : AppSnackbarMessage
}

// Why: the text the snackbar host draws, reading a Resource's copy only now, as it shows.
suspend fun AppSnackbarMessage.resolveText(): String = when (this) {
    is AppSnackbarMessage.Resource -> loadText()
    is AppSnackbarMessage.Text -> text
}
