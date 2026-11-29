package com.quare.bibleplanner.feature.verse.share.presentation.model

// Why: the card's colors as ARGB values, so Compose and SwiftUI draw the same palette from one mapping.
data class ShareCardColors(
    val startArgb: Long,
    val endArgb: Long,
    val textArgb: Long,
    val subtitleArgb: Long,
)
