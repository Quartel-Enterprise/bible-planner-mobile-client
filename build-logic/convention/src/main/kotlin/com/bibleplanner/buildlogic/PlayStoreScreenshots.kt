package com.bibleplanner.buildlogic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Project
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType
import java.io.File
import java.time.Duration

// The Google Play art of a native Android screen: the module's unit tests draw its android/* screen under
// Robolectric as a bare PNG per device and language (*PlayArtCaptures, from :ui:screenshots:testing), which
// scripts/store-screenshots/listing-art/compose.mjs lays out, and the README's opening image (scripts/readme-hero)
// takes the English phone's plan from (-PreadmeHero, the phone in English alone). Nothing is framed here. See docs/store-listing-screenshots.md.
// One module's captures fit in a 2 GB heap, since CI's build job shares its 16 GB runner with the Gradle (8 GB) and
// Kotlin (4 GB) daemons, and a render that never goes idle fails after the timeout instead of running until the runner
// dies.
private const val PLAY_ART_ROOT = "outputs/play-art-captures"
private const val PLAY_ART_OUTPUT_PROPERTY = "playArt.outputDir"
private const val PLAY_ART_LOCALES_PROPERTY = "playArt.locales"
private const val PLAY_ART_DEVICES_PROPERTY = "playArt.devices"
private const val PLAY_ART_GRADLE_PROPERTY = "playArt"
private const val README_HERO_GRADLE_PROPERTY = "readmeHero"
private const val README_HERO_LOCALE = "en-US"
private const val README_HERO_DEVICE = "playphone"
private const val PLAY_ART_CLASS_PATTERN = "*PlayArtCaptures"
private const val ART_LOCALES_VARIABLE = "ART_LOCALES"
private const val LOCALES_TABLE = "scripts/store-screenshots/locales.tsv"
private const val TEST_HEAP = "2g"
private const val RENDER_TIMEOUT_MINUTES = 15L
private const val SCREENSHOT_TESTING_MODULE = ":ui:screenshots:testing"
private const val RENDER_SLOT_SERVICE = "playStoreScreenshotRenderSlot"

// Why: each generator forks a Robolectric JVM. Several at once, next to the Gradle and Kotlin daemons
// and R8 in CI's build job, ran the 16 GB runner out of memory, so they take turns.
internal abstract class PlayStoreScreenshotRenderSlot : BuildService<BuildServiceParameters.None>

/**
 * Wires the module's Play art captures. An ordinary unit test run draws them too, so a screen that stops rendering
 * fails CI's build job; `-PplayArt` runs them alone. ART_LOCALES narrows them to some listing languages, and
 * `-PreadmeHero` to the English phone that scripts/readme-hero takes.
 */
fun Project.configurePlayStoreScreenshots() {
    extensions.configure<LibraryExtension> {
        // Why: without the module's resources on the Robolectric classpath its strings render empty.
        testOptions.unitTests.isIncludeAndroidResources = true
    }

    dependencies {
        add("testImplementation", libs.findLibrary("androidx-compose-ui-testManifest").get())
        // Why: the same Robolectric and Compose test versions the shared modules' tests resolve, and the
        // PlayArtCaptures base.
        add("testImplementation", project(SCREENSHOT_TESTING_MODULE))
    }

    val playArtDir = rootProject.layout.buildDirectory
        .dir(PLAY_ART_ROOT)
        .get()
        .asFile
    val localesTable = rootProject.file(LOCALES_TABLE)
    val drawsReadmeHero = providers.gradleProperty(README_HERO_GRADLE_PROPERTY).isPresent
    val locales = readPlayArtLocales(
        table = localesTable,
        wanted = if (drawsReadmeHero) {
            README_HERO_LOCALE
        } else {
            providers.environmentVariable(ART_LOCALES_VARIABLE).orNull
        },
    )
    val renderSlot = gradle.sharedServices.registerIfAbsent(
        RENDER_SLOT_SERVICE,
        PlayStoreScreenshotRenderSlot::class.java,
    ) {
        maxParallelUsages.set(1)
    }
    val generatesPlayArtAlone = providers.gradleProperty(PLAY_ART_GRADLE_PROPERTY).isPresent || drawsReadmeHero
    tasks.withType<Test>().configureEach {
        if (generatesPlayArtAlone) filter.includeTestsMatching(PLAY_ART_CLASS_PATTERN)
        usesService(renderSlot)
        maxHeapSize = TEST_HEAP
        timeout.set(Duration.ofMinutes(RENDER_TIMEOUT_MINUTES))
        systemProperty(PLAY_ART_OUTPUT_PROPERTY, playArtDir.absolutePath)
        systemProperty(PLAY_ART_LOCALES_PROPERTY, locales.joinToString(","))
        systemProperty(PLAY_ART_DEVICES_PROPERTY, if (drawsReadmeHero) README_HERO_DEVICE else "")
        inputs.file(localesTable)
        // Why: the captures are no declared output, since every module writes into the one folder compose.mjs reads,
        // so a run asked for them always draws them. A build cache hit would restore the test results without them,
        // so it is no more allowed than an up-to-date skip.
        if (generatesPlayArtAlone) {
            outputs.upToDateWhen { false }
            outputs.cacheIf { false }
        }
    }
}

// The listing tags of locales.tsv, or those of them ART_LOCALES names. A tag the table hasn't fails the build, which
// would otherwise draw nothing for it and pass.
private fun readPlayArtLocales(
    table: File,
    wanted: String?,
): List<String> {
    val tags = readListingLocales(table).map { locale -> locale.tag }
    val asked = wanted
        ?.split(',')
        ?.map { tag -> tag.trim() }
        ?.filter { tag -> tag.isNotEmpty() }
        .orEmpty()
    val unknown = asked.filterNot { tag -> tag in tags }
    check(unknown.isEmpty()) { "$ART_LOCALES_VARIABLE names ${unknown.joinToString()}, which locales.tsv hasn't" }
    return if (asked.isEmpty()) tags else tags.filter { tag -> tag in asked }
}
