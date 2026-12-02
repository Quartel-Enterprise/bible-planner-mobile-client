package com.quare.bibleplanner.feature.read.screenshots

import androidx.compose.ui.graphics.Color
import com.quare.bibleplanner.feature.read.fixture.READ_SCREENSHOT
import com.quare.bibleplanner.ui.testing.screenshots.AppleScreenshotImage
import com.quare.bibleplanner.ui.testing.screenshots.AppleScreenshotSlot
import dev.lucianosantos.storescreenshots.FormFactor
import dev.lucianosantos.storescreenshots.ScreenshotCanvas
import dev.lucianosantos.storescreenshots.ScreenshotStyle
import dev.lucianosantos.storescreenshots.StoreScreenshotsTest
import org.junit.Test

/**
 * The App Store's reader shot, one subclass per form factor: each frames the PNG
 * ReadAppleScreenshotCaptures rendered on the iOS simulator, so the App Store shows the screen as
 * iOS draws it. The Play shots come from the native Android screen, in :android:feature:read.
 */
internal abstract class ReadScreenshots(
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
    // Keep in sync with the Play copy in :android:feature:read (test ReadScreenshots): the two listings show the same slot.
    private val bannerCopy = mapOf(
        "en-US" to (
            "Read the chapter right where you are" to
                "The passage of the day, without leaving the plan behind"
        ),
        "pt-BR" to (
            "Leia o capítulo ali mesmo" to
                "A passagem do dia, sem sair de perto do plano"
        ),
        "es" to (
            "Lee el capítulo allí mismo" to
                "El pasaje del día, sin alejarte del plan"
        ),
    )

    @Test
    fun read() = bannerCopy.forEach { (locale, copy) ->
        val (title, description) = copy
        screenshot(
            locales = listOf(locale),
            title = title,
            description = description,
            backgroundColor = Color(BACKGROUND),
            subdir = outputSubdir,
            fileName = READ_SCREENSHOT,
        ) {
            AppleScreenshotImage(
                slot = appleSlot,
                locale = locale,
                fileName = READ_SCREENSHOT,
            )
        }
    }

    private companion object {
        const val BACKGROUND = 0xFF141C3D
    }
}

internal class IPhone65ReadScreenshots :
    ReadScreenshots(
        appleSlot = AppleScreenshotSlot.IPHONE_6_5,
        formFactor = FormFactor.AppleIPhone65,
    )

internal class IPhone67ReadScreenshots :
    ReadScreenshots(
        appleSlot = AppleScreenshotSlot.IPHONE_6_7,
        formFactor = FormFactor.AppleIPhone67,
    )

internal class IPad13ReadScreenshots :
    ReadScreenshots(
        appleSlot = AppleScreenshotSlot.IPAD_13,
        formFactor = FormFactor.AppleIPad13,
    )

// The 11" slot: same bezel, a taller canvas, so Apple does not have to letterbox the 13" one. The
// screen inside is the same size, so it frames the 13" capture.
internal class IPad11ReadScreenshots :
    ReadScreenshots(
        appleSlot = AppleScreenshotSlot.IPAD_13,
        formFactor = FormFactor.AppleIPad13,
        outputSubdir = "ipad11",
        canvas = ScreenshotCanvas.px(1668, 2388),
    )
