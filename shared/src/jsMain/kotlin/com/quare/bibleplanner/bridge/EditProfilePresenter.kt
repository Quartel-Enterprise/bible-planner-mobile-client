@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditProfileUiEvent
import com.quare.bibleplanner.feature.editprofile.presentation.viewmodel.EditProfileViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: the edit profile sheet, a dialog route. Its ViewModel emits the route a row opens (the name dialog, the photo
 * sheet), which the shared sheet's UI swaps itself for; a route can't cross into TypeScript, so this presenter does the
 * swap through the Navigator itself, as SwiftUI does through NativeNavigator. Closing goes through the ViewModel, which
 * tracks it and pops the route.
 */
class EditProfilePresenter {
    private val koin = KoinPlatform.getKoin()
    private val holder = ViewModelHolder(EditProfileViewModel::class) { koin.get() }
    private val navigator = koin.get<Navigator>()
    private val routeWatch = holder.viewModel.actionWatcher.observe { action ->
        navigator.navigateReplacingTop(action.route)
    }

    fun handleChangeNameClick() {
        holder.viewModel.onEvent(EditProfileUiEvent.OnChangeNameClick)
    }

    fun handleChangeImageClick() {
        holder.viewModel.onEvent(EditProfileUiEvent.OnChangeImageClick)
    }

    fun handleDismiss() {
        holder.viewModel.onEvent(EditProfileUiEvent.OnClose)
    }

    fun dispose() {
        routeWatch.cancel()
        holder.clear()
    }
}
