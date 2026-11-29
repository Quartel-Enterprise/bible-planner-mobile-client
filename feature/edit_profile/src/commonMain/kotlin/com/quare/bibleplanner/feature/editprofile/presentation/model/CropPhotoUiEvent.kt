package com.quare.bibleplanner.feature.editprofile.presentation.model

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.ui.utils.presentation.UiEvent

sealed interface CropPhotoUiEvent : UiEvent {
    data class OnViewportMeasured(
        val areaWidth: Float,
        val areaHeight: Float,
        val circleDiameter: Float,
    ) : CropPhotoUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data class OnTransform(
        val panX: Float,
        val panY: Float,
        val zoomChange: Float,
    ) : CropPhotoUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data class OnZoomChanged(
        val zoom: Float,
    ) : CropPhotoUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    // Why: the UI reporting that the photo's pixels didn't decode, not a user action.
    data object OnPhotoDecodeFailed : CropPhotoUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data object OnFlipHorizontalClick : CropPhotoUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.PROFILE_PHOTO_CROP_TRANSFORMED,
            params = mapOf(AnalyticsParams.TRANSFORM to "flip_horizontal"),
        )
    }

    data object OnFlipVerticalClick : CropPhotoUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.PROFILE_PHOTO_CROP_TRANSFORMED,
            params = mapOf(AnalyticsParams.TRANSFORM to "flip_vertical"),
        )
    }

    data object OnRotateClick : CropPhotoUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.PROFILE_PHOTO_CROP_TRANSFORMED,
            params = mapOf(AnalyticsParams.TRANSFORM to "rotate"),
        )
    }

    data object OnCancelClick : CropPhotoUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.PROFILE_PHOTO_CROP_CANCELLED,
            params = emptyMap(),
        )
    }

    data object OnConfirmClick : CropPhotoUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.PROFILE_PHOTO_UPDATED,
            params = emptyMap(),
        )
    }
}
