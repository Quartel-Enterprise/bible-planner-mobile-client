package com.quare.bibleplanner.ui.theme.font

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import bibleplanner.ui.theme.generated.resources.Res
import bibleplanner.ui.theme.generated.resources.atkinson_hyperlegible
import bibleplanner.ui.theme.generated.resources.bitter
import bibleplanner.ui.theme.generated.resources.caveat
import bibleplanner.ui.theme.generated.resources.crimson_pro
import bibleplanner.ui.theme.generated.resources.dm_serif_display
import bibleplanner.ui.theme.generated.resources.eb_garamond
import bibleplanner.ui.theme.generated.resources.literata
import bibleplanner.ui.theme.generated.resources.lora
import bibleplanner.ui.theme.generated.resources.montserrat
import bibleplanner.ui.theme.generated.resources.nunito_sans
import bibleplanner.ui.theme.generated.resources.open_dyslexic
import bibleplanner.ui.theme.generated.resources.playfair_display
import com.quare.bibleplanner.core.model.font.ReaderFont
import com.quare.bibleplanner.core.model.font.ShareCardFont
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.FontResource

/*
 * Why: each family ships a single Regular file; bold and italic are synthesised, which is
 * all the reader and the share card need.
 */
@Composable
fun ReaderFont.toFontFamily(): FontFamily = fontResource?.let { resource -> FontFamily(Font(resource)) }
    ?: FontFamily.SansSerif

// Why: the SwiftUI reader registers the same files with Core Text; the system font has no file.
val ReaderFont.fontResource: FontResource?
    get() = when (this) {
        ReaderFont.LORA -> Res.font.lora
        ReaderFont.LITERATA -> Res.font.literata
        ReaderFont.GARAMOND -> Res.font.eb_garamond
        ReaderFont.CRIMSON -> Res.font.crimson_pro
        ReaderFont.BITTER -> Res.font.bitter
        ReaderFont.SYSTEM -> null
        ReaderFont.NUNITO -> Res.font.nunito_sans
        ReaderFont.ATKINSON -> Res.font.atkinson_hyperlegible
        ReaderFont.DYSLEXIC -> Res.font.open_dyslexic
    }

@Composable
fun ShareCardFont.toFontFamily(): FontFamily = FontFamily(Font(fontResource))

// Why: the SwiftUI share card registers the same files with Core Text.
val ShareCardFont.fontResource: FontResource
    get() = when (this) {
        ShareCardFont.LORA -> Res.font.lora
        ShareCardFont.PLAYFAIR -> Res.font.playfair_display
        ShareCardFont.DM_SERIF -> Res.font.dm_serif_display
        ShareCardFont.GARAMOND -> Res.font.eb_garamond
        ShareCardFont.CAVEAT -> Res.font.caveat
        ShareCardFont.MONTSERRAT -> Res.font.montserrat
    }

@Composable
fun displaySerifFontFamily(): FontFamily = FontFamily(Font(Res.font.lora))
