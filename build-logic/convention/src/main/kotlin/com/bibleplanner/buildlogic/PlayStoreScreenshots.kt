package com.bibleplanner.buildlogic

import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType

// The Google Play screenshots of a native Android screen: the module's unit tests render its
// android/* screen under Robolectric, inside the store-screenshots frame, like the shared modules'
// androidHostTest generators did for the Compose Multiplatform screens. The App Store shots stay
// with the shared modules (see AppleStoreScreenshots.kt). See docs/store-listing-screenshots.md.
private const val STORE_SCREENSHOTS_ROOT = "outputs/store-screenshots"
private const val OUTPUT_ROOT_PROPERTY = "storeScreenshots.outputRoot"
private const val ROBORAZZI_RECORD_PROPERTY = "roborazzi.test.record"
private const val TEST_HEAP = "4g"

fun Project.configurePlayStoreScreenshots(screenshotsName: String) {
    extensions.configure<LibraryExtension> {
        // Why: without the module's resources on the Robolectric classpath its strings render empty.
        testOptions.unitTests.isIncludeAndroidResources = true
    }

    dependencies {
        add("testImplementation", libs.findLibrary("storeScreenshots-library").get())
        // Why: the same Robolectric, Roborazzi and Compose test versions the shared modules' generators
        // resolve through :ui:screenshots:testing, newer than the library's own.
        listOf(
            "robolectric",
            "roborazzi",
            "roborazzi-compose",
            "androidx-compose-ui-testJunit4Android",
        ).forEach { alias -> add("testImplementation", libs.findLibrary(alias).get()) }
        add("testImplementation", libs.findLibrary("androidx-compose-ui-testManifest").get())
    }

    // Each module owns its own directory, so the generators never overlap. Declared as an output so
    // deleting the collected screenshots makes the task out of date.
    val screenshotsDir = rootProject.layout.buildDirectory
        .dir("$STORE_SCREENSHOTS_ROOT/$screenshotsName")
        .get()
        .asFile
    tasks.withType<Test>().configureEach {
        maxHeapSize = TEST_HEAP
        systemProperty(OUTPUT_ROOT_PROPERTY, screenshotsDir.absolutePath)
        systemProperty(ROBORAZZI_RECORD_PROPERTY, "true")
        outputs.dir(screenshotsDir)
    }
}
