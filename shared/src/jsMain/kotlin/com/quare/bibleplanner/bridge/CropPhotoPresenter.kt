@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.image.getCircleCoverScale
import com.quare.bibleplanner.core.model.route.CropPhotoNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.editprofile.presentation.model.CropPhotoUiAction
import com.quare.bibleplanner.feature.editprofile.presentation.model.CropPhotoUiEvent
import com.quare.bibleplanner.feature.editprofile.presentation.viewmodel.CropPhotoViewModel
import com.quare.bibleplanner.image.BrowserAvatarImageCropper
import com.quare.bibleplanner.image.BrowserDecodedPhotos
import com.quare.bibleplanner.image.BrowserReadEncodedImage
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

// Why: the crop route carries the picked file, which TypeScript can't read, so the presenter takes this object back.
class JsCropPhotoRoute internal constructor(
    internal val route: CropPhotoNavRoute,
)

/*
 * Why: TypeScript can't use the sealed ImageResult, the PhotoOrientation or a ClosedFloatingPointRange, so the crop
 * crosses as plain values: status is "loading", "loaded" or "failed"; imageUrl (the object URL the browser reader
 * decoded the photo from, while loaded), imageWidth and imageHeight (its upright size) let the web draw it; zoom between minZoom and maxZoom, the pan offsets
 * in CSS pixels, and the orientation as the quarter turns' degrees and each axis's scale (-1 when flipped) place it.
 */
class JsCropPhotoState internal constructor(
    val status: String,
    val imageUrl: String?,
    val imageWidth: Int,
    val imageHeight: Int,
    val zoom: Double,
    val minZoom: Double,
    val maxZoom: Double,
    val offsetX: Double,
    val offsetY: Double,
    val rotationDegrees: Int,
    val horizontalScale: Double,
    val verticalScale: Double,
)

/*
 * Why: the crop screen over CropPhotoViewModel, which reads the picked file and crops it into the avatar (on JS with
 * the browser's reader and cropper, see image/BrowserPhotos.kt). Each method sends the UiEvent the Compose screen
 * sends, so the analytics stay the same; cancel, confirm and an unreadable photo pop the route through the ViewModel.
 */
class CropPhotoPresenter(
    route: JsCropPhotoRoute,
) {
    private val photos = BrowserDecodedPhotos()
    private val holder = ViewModelHolder(CropPhotoViewModel::class) {
        KoinPlatform.getKoin().get {
            parametersOf(
                route.route,
                BrowserReadEncodedImage(photos),
                BrowserAvatarImageCropper(photos),
            )
        }
    }

    // Why: watched from the start and kept until React listens, since the read may fail before its effect runs.
    private val pendingMessages = mutableListOf<String>()
    private var onMessage: ((String) -> Unit)? = null
    private val messageWatch = holder.viewModel.actionWatcher.observe { action ->
        val key = when (action) {
            is CropPhotoUiAction.ShowSnackbar -> action.message.name.lowercase()
        }
        val listener = onMessage
        if (listener != null) listener(key) else pendingMessages.add(key)
    }

    fun observeState(onChange: (JsCropPhotoState) -> Unit): JsWatch =
        holder.viewModel.stateWatcher.observeJs { state -> onChange(state.toJs(photos)) }

    // Why: key is "photo_updated" or "photo_unreadable" (an EditProfileMessage's lowercase name), shown as it closes.
    fun observeMessage(onMessage: (String) -> Unit): JsWatch {
        this.onMessage = onMessage
        pendingMessages.toList().forEach(onMessage)
        pendingMessages.clear()
        return JsWatch { if (this.onMessage === onMessage) this.onMessage = null }
    }

    // Why: the scale that makes the photo's shorter side fill the circle at the lowest zoom, as the other UIs draw it.
    fun getCoverScale(
        imageWidth: Int,
        imageHeight: Int,
        circleDiameter: Double,
    ): Double = getCircleCoverScale(
        imageWidth = imageWidth,
        imageHeight = imageHeight,
        circleDiameter = circleDiameter.toFloat(),
    ).toDouble()

    fun handleViewportMeasured(
        areaWidth: Double,
        areaHeight: Double,
        circleDiameter: Double,
    ) {
        send(
            CropPhotoUiEvent.OnViewportMeasured(
                areaWidth = areaWidth.toFloat(),
                areaHeight = areaHeight.toFloat(),
                circleDiameter = circleDiameter.toFloat(),
            ),
        )
    }

    fun handleTransform(
        panX: Double,
        panY: Double,
        zoomChange: Double,
    ) {
        send(
            CropPhotoUiEvent.OnTransform(
                panX = panX.toFloat(),
                panY = panY.toFloat(),
                zoomChange = zoomChange.toFloat(),
            ),
        )
    }

    fun handleZoomChange(zoom: Double) {
        send(CropPhotoUiEvent.OnZoomChanged(zoom.toFloat()))
    }

    fun handleFlipHorizontalClick() {
        send(CropPhotoUiEvent.OnFlipHorizontalClick)
    }

    fun handleFlipVerticalClick() {
        send(CropPhotoUiEvent.OnFlipVerticalClick)
    }

    fun handleRotateClick() {
        send(CropPhotoUiEvent.OnRotateClick)
    }

    fun handleCancelClick() {
        send(CropPhotoUiEvent.OnCancelClick)
    }

    fun handleConfirmClick() {
        send(CropPhotoUiEvent.OnConfirmClick)
    }

    // Why: the browser couldn't draw the bytes the ViewModel read, so it closes the screen as for an unreadable file.
    fun handlePhotoDecodeFailed() {
        send(CropPhotoUiEvent.OnPhotoDecodeFailed)
    }

    // Why: the decoded photo and its object URL are only needed while this screen is open.
    fun dispose() {
        messageWatch.cancel()
        holder.clear()
        photos.clear()
    }

    private fun send(event: CropPhotoUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
