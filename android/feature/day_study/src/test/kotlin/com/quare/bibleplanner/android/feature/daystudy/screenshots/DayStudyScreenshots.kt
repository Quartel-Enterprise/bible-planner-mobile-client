package com.quare.bibleplanner.android.feature.daystudy.screenshots

import android.content.res.Configuration
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.quare.bibleplanner.android.feature.daystudy.R
import com.quare.bibleplanner.ui.screenshots.testing.README_SCREENSHOTS_LOCALE
import com.quare.bibleplanner.ui.screenshots.testing.README_SCREENSHOTS_SUBDIR
import com.quare.bibleplanner.ui.screenshots.testing.StoreScreenshotBackground
import dev.lucianosantos.storescreenshots.FormFactor
import dev.lucianosantos.storescreenshots.ScreenshotStyle
import dev.lucianosantos.storescreenshots.StoreScreenshotsTest
import org.junit.Test
import org.robolectric.RuntimeEnvironment
import java.util.Locale

/**
 * The Play listing's study shots, one subclass per form factor. The context tab is App Store only, since
 * Play holds eight shots per device. See docs/store-listing-screenshots.md.
 */
internal abstract class DayStudyScreenshots(
    private val isWide: Boolean,
    formFactor: FormFactor,
) : StoreScreenshotsTest(
        formFactor = formFactor,
        // Why: the screen renders without the app's window insets, so the frame reserves the status bar's height.
        style = ScreenshotStyle(edgeToEdge = false),
    ) {
    // Keep both banner maps in sync with the App Store ones in :feature:day_study (androidHostTest
    // DayStudyScreenshots): the two listings show the same slots.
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
            backgroundColor = StoreScreenshotBackground,
            fileName = DAY_STUDY_SCREENSHOT,
        ) {
            DayStudyStoreScreenshotContent(
                locale = locale,
                isWide = isWide,
            )
        }
    }

    @Test
    fun dayStudyQuestions() = questionsBannerCopy.forEach { (locale, copy) ->
        val (title, description) = copy
        screenshot(
            locales = listOf(locale),
            title = title,
            description = description,
            backgroundColor = StoreScreenshotBackground,
            fileName = DAY_STUDY_QUESTIONS_SCREENSHOT,
            // Opening the first question shows that the tab answers them, not just lists them.
            beforeCapture = { rule ->
                rule.onNodeWithText(questionsTabLabel(locale)).performClick()
                rule.onNodeWithText(firstQuestion(locale)).performClick()
            },
        ) {
            DayStudyStoreScreenshotContent(
                locale = locale,
                isWide = isWide,
            )
        }
    }

    // Why: read in the shot's own locale, so the click finds the tab whatever locale the test process runs in.
    private fun questionsTabLabel(locale: String): String {
        val configuration = Configuration().apply { setLocale(Locale.forLanguageTag(locale)) }
        return RuntimeEnvironment
            .getApplication()
            .createConfigurationContext(configuration)
            .getString(R.string.day_study_tab_questions)
    }
}

internal class PhoneDayStudyScreenshots :
    DayStudyScreenshots(
        isWide = false,
        formFactor = FormFactor.Phone,
    )

internal class Tablet7DayStudyScreenshots :
    DayStudyScreenshots(
        isWide = false,
        formFactor = FormFactor.Tablet7,
    )

internal class Tablet10DayStudyScreenshots :
    DayStudyScreenshots(
        isWide = true,
        formFactor = FormFactor.Tablet10,
    )

/** The README grid's study shot. See docs/store-listing-screenshots.md for the variant. */
internal class ReadmeDayStudyScreenshots :
    StoreScreenshotsTest(
        formFactor = FormFactor.Phone,
        style = ScreenshotStyle(edgeToEdge = false),
    ) {
    @Test
    fun study() = screenshot(
        backgroundColor = StoreScreenshotBackground,
        locales = listOf(README_SCREENSHOTS_LOCALE),
        subdir = README_SCREENSHOTS_SUBDIR,
        fileName = "study",
    ) {
        DayStudyStoreScreenshotContent(
            locale = README_SCREENSHOTS_LOCALE,
            isWide = false,
        )
    }
}
