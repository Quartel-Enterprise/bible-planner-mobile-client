@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.image.getCircleCoverScale
import com.quare.bibleplanner.core.model.route.CropPhotoNavRoute
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.feature.editprofile.presentation.model.CropPhotoUiAction
import com.quare.bibleplanner.feature.editprofile.presentation.model.CropPhotoUiEvent
import com.quare.bibleplanner.feature.editprofile.presentation.viewmodel.CropPhotoViewModel
import com.quare.bibleplanner.image.BrowserDecodedPhotos
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

// Why: the crop route carries the picked file, which TypeScript can't read, so the presenter takes this object back.
class JsCropPhotoRoute internal constructor(
    internal val route: CropPhotoNavRoute,
)

/*
 * Why: TypeScript can't use the sealed ImageResult, the PhotoOrientation or a ClosedFloatingPointRange, so the crop
 * crosses as plain values: status is "loading", "loaded" or "failed"; imageBytes (the encoded photo, while loaded),
 * imageWidth and imageHeight (its upright size) let the web draw it; zoom between minZoom and maxZoom, the pan offsets
 * in CSS pixels, and the orientation as the quarter turns' degrees and each axis's scale (-1 when flipped) place it.
 */
class JsCropPhotoState internal constructor(
    val status: String,
    val imageBytes: ByteArray?,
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
    private val koin = KoinPlatform.getKoin()
    private val holder = ViewModelHolder(CropPhotoViewModel::class) { koin.get { parametersOf(route.route) } }

    fun observeState(onChange: (JsCropPhotoState) -> Unit): JsWatch =
        holder.viewModel.stateWatcher.observeJs { state -> onChange(state.toJs()) }

    // Why: key is "photo_updated" or "photo_unreadable" (an EditProfileMessage's lowercase name), shown as it closes.
    fun observeMessage(onMessage: (String) -> Unit): JsWatch = holder.viewModel.actionWatcher.observeJs { action ->
        when (action) {
            is CropPhotoUiAction.ShowSnackbar -> onMessage(action.message.name.lowercase())
        }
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

    // Why: the decoded photo the browser cropper keeps is only needed while this screen is open.
    fun dispose() {
        holder.clear()
        koin.get<BrowserDecodedPhotos>().clear()
    }

    private fun send(event: CropPhotoUiEvent) {
        holder.viewModel.onEvent(event)
    }
}
