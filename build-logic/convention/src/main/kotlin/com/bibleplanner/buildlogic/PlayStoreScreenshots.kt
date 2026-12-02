package com.bibleplanner.buildlogic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Project
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType
import java.time.Duration

// The Google Play screenshots of a native Android screen: the module's unit tests render its
// android/* screen under Robolectric, inside the store-screenshots frame, like the shared modules'
// androidHostTest generators did for the Compose Multiplatform screens. The App Store shots stay
// with the shared modules (see AppleStoreScreenshots.kt). See docs/store-listing-screenshots.md.
private const val STORE_SCREENSHOTS_ROOT = "outputs/store-screenshots"
private const val OUTPUT_ROOT_PROPERTY = "storeScreenshots.outputRoot"
private const val ROBORAZZI_RECORD_PROPERTY = "roborazzi.test.record"

// Why: one module's shots fit in 2 GB, and CI's build job shares its 16 GB runner with the Gradle (8 GB)
// and Kotlin (4 GB) daemons.
private const val TEST_HEAP = "2g"

// Why: a render that never goes idle fails the build here instead of running until the runner dies.
private val RENDER_TIMEOUT = Duration.ofMinutes(15)
private const val SCREENSHOT_TESTING_MODULE = ":ui:screenshots:testing"
private const val RENDER_SLOT_SERVICE = "playStoreScreenshotRenderSlot"

// Why: each generator forks a Robolectric JVM. Several at once, next to the Gradle and Kotlin daemons
// and R8 in CI's build job, ran the 16 GB runner out of memory, so they take turns.
internal abstract class PlayStoreScreenshotRenderSlot : BuildService<BuildServiceParameters.None>

fun Project.configurePlayStoreScreenshots(screenshotsName: String) {
    extensions.configure<LibraryExtension> {
        // Why: without the module's resources on the Robolectric classpath its strings render empty.
        testOptions.unitTests.isIncludeAndroidResources = true
    }

    dependencies {
        listOf(
            "storeScreenshots-library",
            "androidx-compose-ui-testManifest",
        ).forEach { alias -> add("testImplementation", libs.findLibrary(alias).get()) }
        // Why: the same Robolectric, Roborazzi and Compose test versions the shared modules' generators
        // resolve, newer than the library's own.
        add("testImplementation", project(SCREENSHOT_TESTING_MODULE))
    }

    // Each module owns its own directory, so the generators never overlap. Declared as an output so
    // deleting the collected screenshots makes the task out of date.
    val screenshotsDir = rootProject.layout.buildDirectory
        .dir("$STORE_SCREENSHOTS_ROOT/$screenshotsName")
        .get()
        .asFile
    val renderSlot = gradle.sharedServices.registerIfAbsent(
        RENDER_SLOT_SERVICE,
        PlayStoreScreenshotRenderSlot::class.java,
    ) {
        maxParallelUsages.set(1)
    }
    tasks.withType<Test>().configureEach {
        usesService(renderSlot)
        maxHeapSize = TEST_HEAP
        timeout.set(RENDER_TIMEOUT)
        systemProperty(OUTPUT_ROOT_PROPERTY, screenshotsDir.absolutePath)
        systemProperty(ROBORAZZI_RECORD_PROPERTY, "true")
        outputs.dir(screenshotsDir)
    }
}
