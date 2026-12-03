package com.bibleplanner.buildlogic

import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTargetWithSimulatorTests
import org.jetbrains.kotlin.gradle.plugin.mpp.NativeBuildType
import org.jetbrains.kotlin.gradle.targets.native.tasks.KotlinNativeSimulatorTest
import java.io.File

// The shared Compose screens rendered on the iOS simulator, for the App Store screens the SwiftUI app isn't captured
// for yet: each module's *AppleScreenshotCaptures write a bare PNG per slot and language, which
// scripts/store-screenshots/listing-art/compose.mjs lays out. Nothing is framed here. See
// docs/store-listing-screenshots.md.
private const val IOS_SIMULATOR_TARGET = "iosSimulatorArm64"
private const val CAPTURE_TEST_RUN = "appleScreenshots"
private const val CAPTURE_TASK = "iosSimulatorArm64AppleScreenshotsTest"
private const val CAPTURE_CLASS_PATTERN = "*AppleScreenshotCaptures"
private const val CAPTURE_OUTPUT_VARIABLE = "SIMCTL_CHILD_APPLE_SCREENSHOTS_OUTPUT"
private const val CAPTURE_LOCALES_VARIABLE = "SIMCTL_CHILD_APPLE_SCREENSHOTS_LOCALES"
private const val LOCALES_TABLE = "scripts/store-screenshots/locales.tsv"

/**
 * Adds the module's iosSimulatorArm64AppleScreenshotsTest, which runs its *AppleScreenshotCaptures alone in every
 * language of scripts/store-screenshots/locales.tsv and writes build/outputs/apple-screenshot-captures/<screenshotsName>/.
 * Every other simulator test task leaves those classes out.
 */
fun Project.configureComposeAppleCaptures(screenshotsName: String) {
    val capturesDir = rootProject.layout.buildDirectory
        .dir("outputs/apple-screenshot-captures/$screenshotsName")
        .get()
        .asFile
    val localesTable = rootProject.file(LOCALES_TABLE)
    extensions.configure<KotlinMultiplatformExtension> {
        targets.withType<KotlinNativeTargetWithSimulatorTests>().named(IOS_SIMULATOR_TARGET).configure {
            testRuns.create(CAPTURE_TEST_RUN) {
                setExecutionSourceFrom(binaries.getTest(NativeBuildType.DEBUG))
            }
        }
    }

    tasks.withType<KotlinNativeSimulatorTest>().configureEach {
        if (name == CAPTURE_TASK) {
            filter.includeTestsMatching(CAPTURE_CLASS_PATTERN)
            environment(CAPTURE_OUTPUT_VARIABLE, capturesDir.absolutePath)
            environment(CAPTURE_LOCALES_VARIABLE, readListingTags(localesTable).joinToString(","))
            inputs.file(localesTable)
            outputs.dir(capturesDir)
            // Wiped first so a renamed screen cannot leave a stale capture for the art to draw.
            doFirst { capturesDir.deleteRecursively() }
        } else {
            filter.excludeTestsMatching(CAPTURE_CLASS_PATTERN)
        }
    }
}

// The first column of locales.tsv's rows, without its # comment lines.
private fun readListingTags(table: File): List<String> = table
    .readLines()
    .filter { line -> line.isNotBlank() && !line.startsWith("#") }
    .map { line -> line.substringBefore('\t') }
