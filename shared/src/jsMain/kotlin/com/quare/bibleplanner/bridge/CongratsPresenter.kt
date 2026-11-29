@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.congrats.presentation.model.CongratsUiEvent
import com.quare.bibleplanner.feature.congrats.presentation.viewmodel.CongratsViewModel
import org.koin.mp.KoinPlatform

// Why: the sheet that celebrates a purchase or a restore, a dialog route; its ViewModel only closes it.
class CongratsPresenter {
    private val holder = ViewModelHolder(CongratsViewModel::class) { KoinPlatform.getKoin().get() }

    fun handleStartExploring() {
        holder.viewModel.onEvent(CongratsUiEvent.OnStartExploring)
    }

    fun handleDismiss() {
        holder.viewModel.onEvent(CongratsUiEvent.OnDismiss)
    }

    fun dispose() {
        holder.clear()
    }
}
