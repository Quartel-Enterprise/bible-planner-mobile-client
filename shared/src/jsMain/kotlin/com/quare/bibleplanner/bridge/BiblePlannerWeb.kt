@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.di.initializeKoinForWeb
import com.quare.bibleplanner.domain.usecase.InitializeAppContent
import kotlinx.browser.document
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import org.koin.mp.KoinPlatform

// Why: the app's content lives as long as the page, like the Compose root's AppViewModel.
private var appScope: CoroutineScope? = null

/*
 * Why: the React app calls this once before it creates any presenter, the JS analogue of the iOS App init that
 * starts Koin. It also initializes the app's content, as the Compose root's AppViewModel does on the other platforms:
 * without it the books table stays empty and the Books tab finds nothing. A second call is ignored.
 */
fun startBiblePlanner() {
    if (appScope != null) return
    initializeKoinForWeb()
    val koin = KoinPlatform.getKoin()
    val initializeAppContent = koin.get<InitializeAppContent>()
    val scope = MainScope()
    appScope = scope
    followPageVisibility(koin.get())
    initializeAppContent(scope)
}

/*
 * Why: sync subscribes to Realtime only while the app is in the foreground, and pulls the account's data when
 * Realtime connects, so without this the web never pulls what other devices synced. The page's visibility is the
 * web's foreground, as the lifecycle is for AppViewModel on the other platforms.
 */
private fun followPageVisibility(appForegroundStateHolder: AppForegroundStateHolder) {
    val update = {
        if (document.asDynamic().hidden == true) {
            appForegroundStateHolder.onBackgrounded()
        } else {
            appForegroundStateHolder.onForegrounded()
        }
    }
    update()
    document.addEventListener("visibilitychange", { update() })
}
