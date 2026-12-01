package com.quare.bibleplanner.nativeui

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.NavRoute
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarController
import com.quare.bibleplanner.core.presentation.snackbar.AppSnackbarMessage
import org.koin.mp.KoinPlatform

/*
 * Why: a few shared screens navigate from their UI rather than their ViewModel (the edit profile sheets close
 * themselves and open the route their ViewModel emits), so their SwiftUI versions do the same through this.
 */
object NativeNavigator {
    fun navigateBack() {
        KoinPlatform.getKoinOrNull()?.getOrNull<Navigator>()?.navigateBack()
    }

    /*
     * Why: a sheet that closes itself pops its route only while it is on top, so a late or second close never pops
     * the screen below it.
     */
    fun navigateBackFrom(route: NavRoute) {
        KoinPlatform.getKoinOrNull()?.getOrNull<Navigator>()?.navigateBackFrom(route)
    }

    fun navigate(route: NavKey) {
        KoinPlatform.getKoinOrNull()?.getOrNull<Navigator>()?.navigate(route)
    }

    fun navigateReplacingTop(route: NavKey) {
        KoinPlatform.getKoinOrNull()?.getOrNull<Navigator>()?.navigateReplacingTop(route)
    }
}

/*
 * Why: a message emitted as a screen goes away (signed out, account deleted) shows on the root's snackbar, which
 * outlives the screen; Swift hands it the text it already resolved in the in-app language.
 */
object NativeSnackbar {
    fun show(
        text: String,
        isDismissible: Boolean,
    ) {
        KoinPlatform.getKoinOrNull()?.getOrNull<AppSnackbarController>()?.show(
            AppSnackbarMessage.Text(
                text = text,
                isDismissible = isDismissible,
            ),
        )
    }
}
