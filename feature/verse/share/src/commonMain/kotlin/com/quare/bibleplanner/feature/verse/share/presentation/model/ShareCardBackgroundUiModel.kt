package com.quare.bibleplanner.feature.verse.share.presentation.model

import com.quare.bibleplanner.core.image.EncodedImage

sealed interface ShareCardBackgroundUiModel {
    val analyticsKey: String

    data class Preset(
        val background: ShareCardBackground,
    ) : ShareCardBackgroundUiModel {
        override val analyticsKey: String = background.name.lowercase()
    }

    data class Custom(
        val color: ShareCardCustomColor,
    ) : ShareCardBackgroundUiModel {
        override val analyticsKey: String = "custom"
    }

    // Why: the photo's encoded bytes, so each UI decodes it into its own image type.
    data class Photo(
        val image: EncodedImage,
    ) : ShareCardBackgroundUiModel {
        override val analyticsKey: String = "photo"
    }
}
