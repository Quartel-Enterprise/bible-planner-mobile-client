@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiAction
import com.quare.bibleplanner.feature.contactsupport.presentation.model.ContactSupportUiEvent
import com.quare.bibleplanner.feature.contactsupport.presentation.viewmodel.ContactSupportViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: what the support email includes, as plain values: platform is "android", "ios", "desktop" or "web", language
 * the locale tag (null while it loads), accountEmail the signed in user's address (null when nobody is), and
 * subscription "loading", "free", "pro" or "none", as on the profile.
 */
class JsContactSupportState internal constructor(
    val supportEmail: String,
    val appVersion: String,
    val platform: String,
    val language: String?,
    val accountEmail: String?,
    val subscription: String,
)

/*
 * Why: the JS analogue of NativeViewModels.createContactSupport(), a sheet route over the profile. The ViewModel builds
 * the mailto link and the text to copy; the web opens and copies them, and closes the sheet through the back stack.
 */
class ContactSupportPresenter {
    private val holder = ViewModelHolder(ContactSupportViewModel::class) { KoinPlatform.getKoin().get() }

    fun observeState(onChange: (JsContactSupportState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    fun observeOpenLink(onOpenLink: (String) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            if (action is ContactSupportUiAction.OpenLink) onOpenLink(action.url)
        }
        return JsWatch(watch::cancel)
    }

    fun observeCopy(onCopy: (String) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            if (action is ContactSupportUiAction.Copy) onCopy(action.text)
        }
        return JsWatch(watch::cancel)
    }

    fun observeEmailCopied(onEmailCopied: () -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            if (action == ContactSupportUiAction.NotifyEmailCopied) onEmailCopied()
        }
        return JsWatch(watch::cancel)
    }

    fun handleSendEmailClick() {
        send(ContactSupportUiEvent.OnSendEmailClick)
    }

    fun handleCopyEmailClick() {
        send(ContactSupportUiEvent.OnCopyEmailClick)
    }

    fun handleDismiss() {
        send(ContactSupportUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }

    private fun send(event: ContactSupportUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
