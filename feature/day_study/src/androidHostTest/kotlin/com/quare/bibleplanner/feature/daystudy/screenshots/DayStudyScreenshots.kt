package com.quare.bibleplanner.feature.daystudy.screenshots

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.feature.daystudy.fixture.DAY_STUDY_CONTEXT_SCREENSHOT
import com.quare.bibleplanner.feature.daystudy.fixture.DAY_STUDY_QUESTIONS_SCREENSHOT
import com.quare.bibleplanner.feature.daystudy.fixture.DAY_STUDY_SCREENSHOT
import com.quare.bibleplanner.feature.daystudy.fixture.DayStudyScreenshotContent
import com.quare.bibleplanner.ui.testing.screenshots.AppleScreenshotImage
import com.quare.bibleplanner.ui.testing.screenshots.AppleScreenshotSlot
import dev.lucianosantos.storescreenshots.FormFactor
import dev.lucianosantos.storescreenshots.ScreenshotCanvas
import dev.lucianosantos.storescreenshots.ScreenshotStyle
import dev.lucianosantos.storescreenshots.StoreScreenshotsTest
import org.junit.Test

private const val BACKGROUND = 0xFF141C3D

/**
 * The App Store's study shots, one subclass per form factor: each frames the PNG
 * DayStudyAppleScreenshotCaptures rendered on the iOS simulator, so the App Store shows the screen
 * as iOS draws it. The Play shots come from the native Android screen, in :android:feature:day_study.
 */
internal abstract class DayStudyScreenshots(
    private val outputSubdir: String? = null,
    private val appleSlot: AppleScreenshotSlot,
    formFactor: FormFactor,
    canvas: ScreenshotCanvas? = null,
) : StoreScreenshotsTest(
        formFactor = formFactor,
        canvas = canvas,
        // An iOS capture already leaves the status bar's room itself and fills the whole screen.
        style = ScreenshotStyle(edgeToEdge = true),
    ) {
    // Keep the summary and questions banner maps in sync with the Play ones in
    // :android:feature:day_study (test DayStudyScreenshots): the two listings show the same slots.
    private val bannerCopy = mapOf(
        "en-US" to (
            "Understand what you just read" to
                "An overview, the historical context, and the questions the passage raises"
        ),
        "pt-BR" to (
            "Entenda o que você acabou de ler" to
                "Uma visão geral, o contexto histórico e as perguntas que a passagem levanta"
        ),
        "es" to (
            "Entiende lo que acabas de leer" to
                "Una visión general, el contexto histórico y las preguntas que plantea el pasaje"
        ),
    )
    private val contextBannerCopy = mapOf(
        "en-US" to (
            "The world the passage happened in" to
                "Who was writing, when, and what the first readers already knew"
        ),
        "pt-BR" to (
            "O mundo em que a passagem aconteceu" to
                "Quem escreveu, quando, e o que os primeiros leitores já sabiam"
        ),
        "es" to (
            "El mundo en que ocurrió el pasaje" to
                "Quién escribía, cuándo, y qué sabían ya los primeros lectores"
        ),
    )
    private val questionsBannerCopy = mapOf(
        "en-US" to (
            "The questions the passage raises" to
                "Straight answers to what readers most often ask about this reading"
        ),
        "pt-BR" to (
            "As perguntas que a passagem levanta" to
                "Respostas diretas ao que os leitores mais perguntam sobre esta leitura"
        ),
        "es" to (
            "Las preguntas que plantea el pasaje" to
                "Respuestas directas a lo que más preguntan los lectores sobre esta lectura"
        ),
    )

    @Test
    fun dayStudy() = bannerCopy.forEach { (locale, copy) ->
        val (title, description) = copy
        screenshot(
            locales = listOf(locale),
            title = title,
            description = description,
            backgroundColor = Color(BACKGROUND),
            subdir = outputSubdir,
            fileName = DAY_STUDY_SCREENSHOT,
        ) {
            ScreenshotContent(
                locale = locale,
                fileName = DAY_STUDY_SCREENSHOT,
            )
        }
    }

    /**
     * Play caps a store listing at eight screenshots per device and the App Store at ten. The chat
     * screen takes the eighth Play slot, so the context tab — the thinnest of the study's three,
     * half a screen of white under three short facts — is the one that fills an Apple slot only,
     * which is why the Play generator in :android:feature:day_study has no context shot.
     */
    @Test
    fun dayStudyContext() {
        contextBannerCopy.forEach { (locale, copy) ->
            val (title, description) = copy
            screenshot(
                locales = listOf(locale),
                title = title,
                description = description,
                backgroundColor = Color(BACKGROUND),
                subdir = outputSubdir,
                fileName = DAY_STUDY_CONTEXT_SCREENSHOT,
            ) {
                ScreenshotContent(
                    locale = locale,
                    fileName = DAY_STUDY_CONTEXT_SCREENSHOT,
                )
            }
        }
    }

    @Test
    fun dayStudyQuestions() = questionsBannerCopy.forEach { (locale, copy) ->
        val (title, description) = copy
        screenshot(
            locales = listOf(locale),
            title = title,
            description = description,
            backgroundColor = Color(BACKGROUND),
            subdir = outputSubdir,
            fileName = DAY_STUDY_QUESTIONS_SCREENSHOT,
            // The iOS capture opened the first question on the simulator already.
        ) {
            ScreenshotContent(
                locale = locale,
                fileName = DAY_STUDY_QUESTIONS_SCREENSHOT,
            )
        }
    }

    @Composable
    private fun ScreenshotContent(
        locale: String,
        fileName: String,
    ) {
        AppleScreenshotImage(
            slot = appleSlot,
            locale = locale,
            fileName = fileName,
        )
    }
}

internal class IPhone65DayStudyScreenshots :
    DayStudyScreenshots(
        appleSlot = AppleScreenshotSlot.IPHONE_6_5,
        formFactor = FormFactor.AppleIPhone65,
    )

internal class IPhone67DayStudyScreenshots :
    DayStudyScreenshots(
        appleSlot = AppleScreenshotSlot.IPHONE_6_7,
        formFactor = FormFactor.AppleIPhone67,
    )

internal class IPad13DayStudyScreenshots :
    DayStudyScreenshots(
        appleSlot = AppleScreenshotSlot.IPAD_13,
        formFactor = FormFactor.AppleIPad13,
    )

// The 11" slot: same bezel, a taller canvas, so Apple does not have to letterbox the 13" one. The
// screen inside is the same size, so it frames the 13" capture.
internal class IPad11DayStudyScreenshots :
    DayStudyScreenshots(
        outputSubdir = "ipad11",
        appleSlot = AppleScreenshotSlot.IPAD_13,
        formFactor = FormFactor.AppleIPad13,
        canvas = ScreenshotCanvas.px(1668, 2388),
    )

/** The README grid's study shot. See docs/store-listing-screenshots.md for the variant. */
internal class ReadmeDayStudyScreenshots :
    StoreScreenshotsTest(
        formFactor = FormFactor.Phone,
        style = ScreenshotStyle(edgeToEdge = false),
    ) {
    @Test
    fun study() = screenshot(
        backgroundColor = Color(BACKGROUND),
        subdir = README_SUBDIR,
        fileName = "study",
    ) {
        DayStudyScreenshotContent(
            locale = README_LOCALE,
            platform = Platform.Android,
            isWide = false,
            statusBarHeight = 0.dp,
        )
    }

    private companion object {
        const val README_SUBDIR = "readme"
        const val README_LOCALE = "en-US"
    }
}
