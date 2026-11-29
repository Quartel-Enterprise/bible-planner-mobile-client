@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.donation.presentation.DonationUiAction
import com.quare.bibleplanner.feature.donation.presentation.DonationUiEvent
import com.quare.bibleplanner.feature.donation.presentation.DonationViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use an enum or a Kotlin List, so the sheet crosses as plain values: sections are DonationSection
 * keys ("bitcoin", "usdt", "pix", "github") in the order to show them, copiedType the DonationType key ("btc_onchain",
 * "btc_lightning", "usdt_erc20", "usdt_trc20", "pix") just copied, and addresses what each type copies.
 */
class JsDonationState internal constructor(
    val isBitcoinExpanded: Boolean,
    val isUsdtExpanded: Boolean,
    val isPixExpanded: Boolean,
    val copiedType: String?,
    val sections: Array<String>,
    val addresses: Array<JsDonationAddress>,
)

class JsDonationAddress internal constructor(
    val type: String,
    val address: String,
)

/*
 * Why: the ways to support the project, a dialog route the Profile tab opens. React reaches its ViewModel through this
 * presenter, which maps its state to exported types and clears its ViewModelHolder on dispose(). The ViewModel hands
 * over what to copy and the link to open, and opens the PIX QR code through the shared back stack.
 */
class DonationPresenter {
    private val holder = ViewModelHolder(DonationViewModel::class) { KoinPlatform.getKoin().get() }

    fun observeState(onChange: (JsDonationState) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state -> onChange(state.toJs()) }
        return JsWatch(watch::cancel)
    }

    fun observeCopy(onCopy: (String) -> Unit): JsWatch = observeAction { action ->
        if (action is DonationUiAction.Copy) onCopy(action.text)
    }

    fun observeOpenUrl(onOpenUrl: (String) -> Unit): JsWatch = observeAction { action ->
        if (action is DonationUiAction.OpenUrl) onOpenUrl(action.url)
    }

    // Why: a key that names no DonationType (a stale render) is ignored.
    fun handleCopy(type: String) {
        val donationType = type.toDonationTypeOrNull() ?: return
        send(DonationUiEvent.Copy(donationType))
    }

    fun handleToggleBitcoin() {
        send(DonationUiEvent.ToggleBitcoin)
    }

    fun handleToggleUsdt() {
        send(DonationUiEvent.ToggleUsdt)
    }

    fun handleTogglePix() {
        send(DonationUiEvent.TogglePix)
    }

    fun handleOpenPixQr() {
        send(DonationUiEvent.OpenPixQr)
    }

    fun handleOpenGitHubSponsors() {
        send(DonationUiEvent.OpenGitHubSponsors)
    }

    fun handleDismiss() {
        send(DonationUiEvent.Dismiss)
    }

    fun dispose() {
        holder.clear()
    }

    private fun observeAction(onAction: (DonationUiAction) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe(onAction)
        return JsWatch(watch::cancel)
    }

    private fun send(event: DonationUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
