package com.quare.bibleplanner.feature.editprofile.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.image.AvatarImageCropper
import com.quare.bibleplanner.core.image.CropParams
import com.quare.bibleplanner.core.image.EncodedImage
import com.quare.bibleplanner.core.image.MAX_AVATAR_SOURCE_BYTES
import com.quare.bibleplanner.core.image.PhotoOrientation
import com.quare.bibleplanner.core.image.ReadEncodedImage
import com.quare.bibleplanner.core.image.getMaxPanOffset
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.CropPhotoNavRoute
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.feature.editprofile.domain.usecase.SetProfilePhoto
import com.quare.bibleplanner.feature.editprofile.presentation.model.CropPhotoUiAction
import com.quare.bibleplanner.feature.editprofile.presentation.model.CropPhotoUiEvent
import com.quare.bibleplanner.feature.editprofile.presentation.model.CropPhotoUiState
import com.quare.bibleplanner.feature.editprofile.presentation.model.EditProfileMessage
import com.quare.bibleplanner.feature.editprofile.presentation.model.ImageResult
import com.quare.bibleplanner.ui.utils.presentation.TrackedViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CropPhotoViewModel internal constructor(
    private val cropImage: AvatarImageCropper,
    private val setProfilePhoto: SetProfilePhoto,
    private val navigator: Navigator,
    private val encodeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    route: CropPhotoNavRoute,
    readEncodedImage: ReadEncodedImage,
    trackEvent: TrackEvent,
) : TrackedViewModel<CropPhotoUiEvent>(trackEvent) {
    val uiAction: SharedFlow<CropPhotoUiAction>
        field = MutableSharedFlow<CropPhotoUiAction>()

    val uiState: StateFlow<CropPhotoUiState>
        field = MutableStateFlow(
            CropPhotoUiState(
                image = ImageResult.Loading,
                zoom = MIN_ZOOM,
                zoomRange = MIN_ZOOM..MAX_ZOOM,
                offsetX = 0f,
                offsetY = 0f,
                orientation = PhotoOrientation(
                    rotationDegrees = PhotoOrientation.NO_ROTATION,
                    isFlippedHorizontally = false,
                    isFlippedVertically = false,
                ),
            ),
        )

    // Why: SwiftUI and React can't collect a Flow; the crop screen observes it through these, built only when it asks for
    // them.
    val stateWatcher: FlowWatcher<CropPhotoUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<CropPhotoUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    private val loadedImage: EncodedImage?
        get() = (uiState.value.image as? ImageResult.Loaded)?.image

    private var circleDiameter = 1f

    // Why: cancel, confirm and an unreadable image all pop this screen, and popping twice closes the screen below.
    private var isFinishing = false

    init {
        viewModelScope.launch {
            readEncodedImage(
                file = route.file,
                maxSizeBytes = MAX_AVATAR_SOURCE_BYTES.toLong(),
            ).onSuccess { image ->
                uiState.update { it.copy(image = ImageResult.Loaded(image)).clamp() }
            }.onFailure { failUnreadable() }
        }
    }

    override fun handleEvent(event: CropPhotoUiEvent) {
        when (event) {
            is CropPhotoUiEvent.OnViewportMeasured -> onViewportMeasured(event)
            is CropPhotoUiEvent.OnTransform -> onTransform(event)
            is CropPhotoUiEvent.OnZoomChanged -> setZoom(event.zoom)
            CropPhotoUiEvent.OnFlipHorizontalClick -> updateOrientation(PhotoOrientation::flipHorizontally)
            CropPhotoUiEvent.OnFlipVerticalClick -> updateOrientation(PhotoOrientation::flipVertically)
            CropPhotoUiEvent.OnRotateClick -> updateOrientation(PhotoOrientation::rotateQuarterTurn)
            CropPhotoUiEvent.OnCancelClick -> cancel()
            CropPhotoUiEvent.OnConfirmClick -> confirmCrop()
            CropPhotoUiEvent.OnPhotoDecodeFailed -> onPhotoDecodeFailed()
        }
    }

    private fun updateOrientation(transform: (PhotoOrientation) -> PhotoOrientation) {
        uiState.update { state -> state.copy(orientation = transform(state.orientation)).clamp() }
    }

    private fun onViewportMeasured(event: CropPhotoUiEvent.OnViewportMeasured) {
        circleDiameter = event.circleDiameter
        uiState.update { it.clamp() }
    }

    private fun onTransform(event: CropPhotoUiEvent.OnTransform) {
        uiState.update { state ->
            state
                .copy(
                    zoom = (state.zoom * event.zoomChange).coerceIn(MIN_ZOOM, MAX_ZOOM),
                    offsetX = state.offsetX + event.panX,
                    offsetY = state.offsetY + event.panY,
                ).clamp()
        }
    }

    private fun setZoom(zoom: Float) {
        uiState.update { it.copy(zoom = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)).clamp() }
    }

    // Why: the ViewModel only read the header, so pixels that don't decode close the screen as an unreadable file does.
    private fun onPhotoDecodeFailed() {
        if (isFinishing) return
        isFinishing = true
        viewModelScope.launch { failUnreadable() }
    }

    private suspend fun failUnreadable() {
        uiState.update { it.copy(image = ImageResult.Failed) }
        finishWith(EditProfileMessage.PHOTO_UNREADABLE)
    }

    private fun cancel() {
        if (isFinishing) return
        isFinishing = true
        navigator.navigateBack()
    }

    private fun confirmCrop() {
        val image = loadedImage ?: return
        if (isFinishing) return
        isFinishing = true
        viewModelScope.launch {
            val encoded = suspendRunCatching {
                withContext(encodeDispatcher) {
                    cropImage(
                        source = image.bytes,
                        params = CropParams(
                            imageWidth = image.width,
                            imageHeight = image.height,
                            circleDiameter = circleDiameter,
                            zoom = uiState.value.zoom,
                            offsetX = uiState.value.offsetX,
                            offsetY = uiState.value.offsetY,
                            orientation = uiState.value.orientation,
                        ),
                    )
                }
            }.getOrNull()
            if (encoded == null) {
                finishWith(EditProfileMessage.PHOTO_UNREADABLE)
                return@launch
            }
            setProfilePhoto(encoded)
            finishWith(EditProfileMessage.PHOTO_UPDATED)
        }
    }

    private suspend fun finishWith(message: EditProfileMessage) {
        isFinishing = true
        navigator.navigateBack()
        uiAction.emit(CropPhotoUiAction.ShowSnackbar(message))
    }

    private fun CropPhotoUiState.clamp(): CropPhotoUiState {
        val image = (image as? ImageResult.Loaded)?.image ?: return this
        val (maxX, maxY) = getMaxPanOffset(
            imageWidth = image.width,
            imageHeight = image.height,
            circleDiameter = circleDiameter,
            zoom = zoom,
            orientation = orientation,
        )
        return copy(
            offsetX = offsetX.coerceIn(-maxX, maxX),
            offsetY = offsetY.coerceIn(-maxY, maxY),
        )
    }

    private companion object {
        const val MIN_ZOOM = 1f
        const val MAX_ZOOM = 3f
    }
}
