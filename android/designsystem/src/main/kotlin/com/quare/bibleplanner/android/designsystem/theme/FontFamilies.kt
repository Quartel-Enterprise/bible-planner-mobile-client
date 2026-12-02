package com.quare.bibleplanner.android.designsystem.theme

import androidx.annotation.FontRes
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.quare.bibleplanner.android.designsystem.R
import com.quare.bibleplanner.core.model.font.ReaderFont
import com.quare.bibleplanner.core.model.font.ShareCardFont

/*
 * Why: the same files as :ui:theme's Compose resources, in Android res so the native screens need no Compose
 * Multiplatform resources. Each family ships a single Regular file; bold and italic are synthesised, which is all the
 * reader and the share card need.
 */
val displaySerifFontFamily: FontFamily = FontFamily(Font(R.font.lora))

// Why: one FontFamily per font, built once, since the reader asks for one on every verse it draws.
private val readerFontFamilies: Map<ReaderFont, FontFamily> = ReaderFont.entries.associateWith { font ->
    font.toFontRes()?.let { fontRes -> FontFamily(Font(fontRes)) } ?: FontFamily.SansSerif
}
private val shareCardFontFamilies: Map<ShareCardFont, FontFamily> = ShareCardFont.entries.associateWith { font ->
    FontFamily(Font(font.toFontRes()))
}

fun ReaderFont.toFontFamily(): FontFamily = readerFontFamilies.getValue(this)

fun ShareCardFont.toFontFamily(): FontFamily = shareCardFontFamilies.getValue(this)

@FontRes
private fun ReaderFont.toFontRes(): Int? = when (this) {
    ReaderFont.LORA -> R.font.lora
    ReaderFont.LITERATA -> R.font.literata
    ReaderFont.GARAMOND -> R.font.eb_garamond
    ReaderFont.CRIMSON -> R.font.crimson_pro
    ReaderFont.BITTER -> R.font.bitter
    ReaderFont.SYSTEM -> null
    ReaderFont.NUNITO -> R.font.nunito_sans
    ReaderFont.ATKINSON -> R.font.atkinson_hyperlegible
    ReaderFont.DYSLEXIC -> R.font.open_dyslexic
}

@FontRes
private fun ShareCardFont.toFontRes(): Int = when (this) {
    ShareCardFont.LORA -> R.font.lora
    ShareCardFont.PLAYFAIR -> R.font.playfair_display
    ShareCardFont.DM_SERIF -> R.font.dm_serif_display
    ShareCardFont.GARAMOND -> R.font.eb_garamond
    ShareCardFont.CAVEAT -> R.font.caveat
    ShareCardFont.MONTSERRAT -> R.font.montserrat
}
