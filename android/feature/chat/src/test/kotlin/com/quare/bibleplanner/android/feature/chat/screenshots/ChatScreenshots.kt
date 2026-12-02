package com.quare.bibleplanner.android.feature.chat.screenshots

import androidx.compose.ui.graphics.Color
import dev.lucianosantos.storescreenshots.FormFactor
import dev.lucianosantos.storescreenshots.ScreenshotStyle
import dev.lucianosantos.storescreenshots.StoreScreenshotsTest
import org.junit.Test

/** The Play listing's chat shot, one subclass per form factor. See docs/store-listing-screenshots.md. */
internal abstract class ChatScreenshots(
    formFactor: FormFactor,
) : StoreScreenshotsTest(
        formFactor = formFactor,
        // Why: the screen renders without the app's window insets, so the frame reserves the status bar's height.
        style = ScreenshotStyle(edgeToEdge = false),
    ) {
    // Keep in sync with the App Store copy in :feature:chat (androidHostTest ChatScreenshots): the two listings show the same slot.
    private val bannerCopy = mapOf(
        "en-US" to (
            "Ask anything about today's reading" to
                "The chat already knows the passage, so you can go straight to the question"
        ),
        "pt-BR" to (
            "Pergunte o que quiser sobre a leitura de hoje" to
                "O chat já conhece a passagem, então você vai direto à pergunta"
        ),
        "es" to (
            "Pregunta lo que quieras sobre la lectura de hoy" to
                "El chat ya conoce el pasaje, así que vas directo a la pregunta"
        ),
    )

    @Test
    fun chat() = bannerCopy.forEach { (locale, copy) ->
        val (title, description) = copy
        screenshot(
            locales = listOf(locale),
            title = title,
            description = description,
            backgroundColor = Color(BACKGROUND),
            fileName = CHAT_SCREENSHOT,
        ) {
            ChatStoreScreenshotContent(locale = locale)
        }
    }

    private companion object {
        const val BACKGROUND = 0xFF141C3D
    }
}

internal class PhoneChatScreenshots : ChatScreenshots(formFactor = FormFactor.Phone)

internal class Tablet7ChatScreenshots : ChatScreenshots(formFactor = FormFactor.Tablet7)

internal class Tablet10ChatScreenshots : ChatScreenshots(formFactor = FormFactor.Tablet10)
