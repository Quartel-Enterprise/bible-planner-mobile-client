package com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model

data class CustomColorUiModel(
    val hue: Int,
    val lightness: Int,
    // Why: what the code field shows: the colour's hex while the sliders move it, the typed text while it is typed.
    val code: String,
    val codeError: CustomColorCodeError?,
    val isApplyEnabled: Boolean,
    val input: CustomColorInput,
)
