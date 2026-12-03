package com.quare.bibleplanner.ui.screenshots.testing

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.ComposeContentTestRule

/**
 * A screen of the art: the file name compose.mjs reads it under (its STORY), what to do before the capture, as a tap on
 * a tab, and the screen itself for a case's language and device.
 */
class PlayArtScreen(
    val fileName: String,
    val beforeCapture: (rule: ComposeContentTestRule, tag: String) -> Unit = { _, _ -> },
    val content: @Composable (PlayArtCase) -> Unit,
)

/** One capture: a device, a listing language of locales.tsv and a screen. */
class PlayArtCase(
    val device: PlayArtDevice,
    val tag: String,
    val screen: PlayArtScreen,
) {
    /** The language as a BCP 47 qualifier, which takes any tag: "pt-BR" is "b+pt+BR", "es-419" "b+es+419". */
    val localeQualifier: String
        get() = "b+" + tag.replace('-', '+')

    override fun toString(): String = "${device.directory} $tag ${screen.fileName}"
}
