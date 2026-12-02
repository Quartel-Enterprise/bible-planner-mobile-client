plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

// Debug-only: the fixed states the SwiftUI store screenshots render. :shared exports this module into the Apple
// framework only when the Xcode Debug build passes -Pbibleplanner.screenshotFixtures=true, so a release build never
// ships it. See docs/store-listing-screenshots.md.
kotlin {
    iosArm64()
    iosSimulatorArm64()
    macosArm64()

    sourceSets {
        commonMain.dependencies {
            api(projects.feature.readingPlan)
            implementation(projects.core.model)
            implementation(projects.core.plan)
            implementation(libs.kotlinx.datetime)
        }
    }
}
