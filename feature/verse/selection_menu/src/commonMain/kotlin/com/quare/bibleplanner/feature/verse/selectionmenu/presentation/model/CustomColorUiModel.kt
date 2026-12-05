package com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model

data class CustomColorUiModel(
    val hue: Int,
    val lightness: Int,
    // Why: a typed code is kept as typed, never rewritten to the stored colour's hex, so typing is not undone.
    val code: String,
    val codeError: CustomColorCodeError?,
    val isApplyEnabled: Boolean,
    val input: CustomColorInput,
)
