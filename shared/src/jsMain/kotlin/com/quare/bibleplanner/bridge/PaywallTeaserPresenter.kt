@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.paywallteaser.presentation.model.PaywallTeaserUiEvent
import com.quare.bibleplanner.feature.paywallteaser.presentation.viewmodel.PaywallTeaserViewModel
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/*
 * Why: the sheet that tells what Pro adds where a free limit stops the user, a dialog route. reason is the
 * PaywallTeaserReason key ("highlight_custom_color", "chapter_study_limit"...), which picks the copy; the ViewModel
 * replaces the sheet with the paywall or pops it.
 */
class PaywallTeaserPresenter(
    route: JsPaywallTeaserRoute,
) {
    private val holder = ViewModelHolder(PaywallTeaserViewModel::class) {
        KoinPlatform.getKoin().get { parametersOf(route.route) }
    }

    val reason: String
        get() = holder.viewModel.reason.key

    fun handleSubscribe() {
        holder.viewModel.onEvent(PaywallTeaserUiEvent.OnSubscribeClick)
    }

    fun handleDismiss() {
        holder.viewModel.onEvent(PaywallTeaserUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }
}
