package com.quare.bibleplanner.nativeui.root

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.AppViewModel
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import org.koin.mp.KoinPlatform

/*
 * Why: what AppRoot does for the whole app besides drawing, for the SwiftUI root: AppViewModel starts the app's
 * content, follows the foreground and background, and gives the theme the window follows. Swift keeps one for the
 * root's lifetime and clears it when the root goes away.
 */
class NativeAppSession {
    private val holder = ViewModelHolder(AppViewModel::class) { KoinPlatform.getKoin().get() }

    val themeWatcher: FlowWatcher<Theme> by lazy {
        FlowWatcher(
            flow = holder.viewModel.themeState,
            scope = holder.viewModel.viewModelScope,
        )
    }

    fun onForegrounded() {
        holder.viewModel.onAppForegrounded()
    }

    fun onBackgrounded() {
        holder.viewModel.onAppBackgrounded()
    }

    fun clear() {
        holder.clear()
    }
}
