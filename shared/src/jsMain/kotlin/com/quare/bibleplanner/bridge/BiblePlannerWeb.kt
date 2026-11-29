@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.di.initializeKoinForWeb
import com.quare.bibleplanner.domain.usecase.InitializeAppContent
import com.quare.bibleplanner.image.di.browserImageModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import org.koin.core.context.loadKoinModules
import org.koin.mp.KoinPlatform

// Why: the app's content lives as long as the page, like the Compose root's AppViewModel.
private var appScope: CoroutineScope? = null

/*
 * Why: the React app calls this once before it creates any presenter, the JS analogue of the iOS App init that
 * starts Koin. It also initializes the app's content, as the Compose root's AppViewModel does on the other platforms:
 * without it the books table stays empty and the Books tab finds nothing. A second call is ignored. The browser's photo
 * reader and cropper replace the Skia ones the web graph binds, since this library never loads Skia.
 */
fun startBiblePlanner() {
    if (appScope != null) return
    initializeKoinForWeb()
    loadKoinModules(browserImageModule)
    val initializeAppContent = KoinPlatform.getKoin().get<InitializeAppContent>()
    val scope = MainScope()
    appScope = scope
    initializeAppContent(scope)
}
