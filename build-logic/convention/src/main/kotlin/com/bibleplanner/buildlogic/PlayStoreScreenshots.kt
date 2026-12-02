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
// One module's shots fit in a 2 GB heap, since CI's build job shares its 16 GB runner with the Gradle
// (8 GB) and Kotlin (4 GB) daemons, and a render that never goes idle fails after the timeout instead
// of running until the runner dies.
private const val STORE_SCREENSHOTS_ROOT = "outputs/store-screenshots"
private const val OUTPUT_ROOT_PROPERTY = "storeScreenshots.outputRoot"
private const val ROBORAZZI_RECORD_PROPERTY = "roborazzi.test.record"
private const val TEST_HEAP = "2g"
private const val RENDER_TIMEOUT_MINUTES = 15L
private const val SCREENSHOT_TESTING_MODULE = ":ui:screenshots:testing"
private const val RENDER_SLOT_SERVICE = "playStoreScreenshotRenderSlot"
private const val README_CLASS_PATTERN = "*.Readme*"
private const val README_TASK = "updateReadmeScreenshots"
private const val PLAY_STORE_TASK_SUFFIX = "PlayStoreScreenshots"
private const val ALL_STORE_SCREENSHOTS_TASK = "collectStoreScreenshots"

// Why: each generator forks a Robolectric JVM. Several at once, next to the Gradle and Kotlin daemons
// and R8 in CI's build job, ran the 16 GB runner out of memory, so they take turns.
internal abstract class PlayStoreScreenshotRenderSlot : BuildService<BuildServiceParameters.None>

// Like the App Store's iPhone and iPad classes (see AppleStoreScreenshots.kt), decided from the tasks
// the build was asked for: the README classes run only for updateReadmeScreenshots, and a build that
// asks for that task alone runs nothing else, so neither the README nor the listings render the
// other's shots.
private val Project.requestedTaskNames: List<String>
    get() = gradle.startParameter.taskNames.map { requested -> requested.substringAfterLast(':') }

private val Project.isGeneratingReadmeScreenshots: Boolean
    get() = README_TASK in requestedTaskNames

private val Project.isGeneratingPlayStoreScreenshots: Boolean
    get() = requestedTaskNames.any { taskName ->
        taskName.endsWith(PLAY_STORE_TASK_SUFFIX) || taskName == ALL_STORE_SCREENSHOTS_TASK
    }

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
    val generatesReadmeScreenshots = isGeneratingReadmeScreenshots
    val generatesPlayStoreScreenshots = isGeneratingPlayStoreScreenshots
    tasks.withType<Test>().configureEach {
        if (!generatesReadmeScreenshots) {
            filter.excludeTestsMatching(README_CLASS_PATTERN)
            // Why: a README-only module such as :android:feature:book_details is left with no test to
            // match, which the filter otherwise fails as "No tests found for given includes".
            filter.isFailOnNoMatchingTests = false
        } else if (!generatesPlayStoreScreenshots) {
            filter.includeTestsMatching(README_CLASS_PATTERN)
        }
        usesService(renderSlot)
        maxHeapSize = TEST_HEAP
        timeout.set(Duration.ofMinutes(RENDER_TIMEOUT_MINUTES))
        systemProperty(OUTPUT_ROOT_PROPERTY, screenshotsDir.absolutePath)
        systemProperty(ROBORAZZI_RECORD_PROPERTY, "true")
        outputs.dir(screenshotsDir)
    }
}
