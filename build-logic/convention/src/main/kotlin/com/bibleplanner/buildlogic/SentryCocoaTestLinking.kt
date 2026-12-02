package com.bibleplanner.buildlogic

import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.TestExecutable
import java.io.File

private val sentryCocoaFrameworks = listOf(
    "Sentry-Dynamic/Sentry-Dynamic.xcframework",
    "Sentry/Sentry.xcframework",
)
private val sentryCocoaMacosSlices = listOf(
    "macos-arm64_x86_64",
    "macos-arm64_arm64e_x86_64",
)

/*
 * Why: sentry-kotlin-multiplatform's cinterop asks the linker for -framework Sentry, which only the macosApp target
 * gets, from Swift Package Manager in Xcode. A macOS test executable of a module that reaches :core:provider:crashlytics
 * would fail to link without it, so test executables link the copy Xcode resolved into DerivedData, the dynamic one
 * first, as Sentry's own Gradle plugin does. Building the macosApp scheme once resolves it.
 */
fun KotlinNativeTarget.linkSentryCocoaIntoTests() {
    val frameworkDirectory = findSentryCocoaMacosSlice() ?: return
    binaries.all {
        if (this is TestExecutable) {
            linkerOpts("-F$frameworkDirectory", "-rpath", frameworkDirectory)
        }
    }
}

private fun findSentryCocoaMacosSlice(): String? {
    if (!System.getProperty("os.name").startsWith("Mac")) return null
    val derivedData = File(System.getProperty("user.home"), "Library/Developer/Xcode/DerivedData")
    val projects = derivedData.listFiles().orEmpty()
    return sentryCocoaFrameworks.firstNotNullOfOrNull { framework ->
        projects
            .flatMap { project ->
                sentryCocoaMacosSlices.map { slice ->
                    File(project, "SourcePackages/artifacts/sentry-cocoa/$framework/$slice")
                }
            }.filter(File::isDirectory)
            .maxByOrNull(File::lastModified)
            ?.path
    }
}
