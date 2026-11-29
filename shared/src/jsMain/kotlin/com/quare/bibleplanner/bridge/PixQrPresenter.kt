@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.donation.pixqr.presentation.PixQrCode
import com.quare.bibleplanner.feature.donation.pixqr.presentation.PixQrUiAction
import com.quare.bibleplanner.feature.donation.pixqr.presentation.PixQrUiEvent
import com.quare.bibleplanner.feature.donation.pixqr.presentation.PixQrViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: the PIX QR code, a dialog route the donation sheet opens. React reaches its ViewModel through this presenter,
 * which clears its ViewModelHolder on dispose(). The code is the same image the other UIs draw and share, from the
 * shared Compose resources, and the web shares it itself with the message the ViewModel hands over.
 */
class PixQrPresenter {
    private val holder = ViewModelHolder(PixQrViewModel::class) { KoinPlatform.getKoin().get() }

    // Why: the PNG's bytes, or null when the read failed, so the dialog stops waiting for it.
    fun loadImage(onLoaded: (ByteArray?) -> Unit): JsWatch = loadOnce(
        what = "PIX QR code",
        read = { PixQrCode.loadImageBytes() },
        fallback = { null },
        onLoaded = onLoaded,
    )

    fun observeShare(onShare: (String) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                is PixQrUiAction.ShareQrCode -> onShare(action.message)
            }
        }
        return JsWatch(watch::cancel)
    }

    fun handleShare() {
        holder.viewModel.onEvent(PixQrUiEvent.Share)
    }

    fun handleDismiss() {
        holder.viewModel.onEvent(PixQrUiEvent.Dismiss)
    }

    fun dispose() {
        holder.clear()
    }
}
