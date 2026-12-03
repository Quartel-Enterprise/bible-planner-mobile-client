import com.bibleplanner.buildlogic.configureComposeAppleCaptures
import com.bibleplanner.buildlogic.configureScreenshotTests

plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.composeMultiplatform)
}

kotlin {
    android {
        namespace = "com.quare.bibleplanner.feature.readingplan"
        withHostTest {
            isIncludeAndroidResources = true
            isReturnDefaultValues = true
        }
    }
    jvm()

    sourceSets {
        commonMain.dependencies {
            // Core
            implementation(projects.core.books)
            implementation(projects.core.date)
            implementation(projects.core.plan)
            implementation(projects.core.model)
            api(projects.core.presentation)
            implementation(projects.core.provider.analytics)
            implementation(projects.core.provider.dataStore)
            implementation(projects.core.utils)
            implementation(projects.core.loginNudge)
            implementation(projects.core.review)

            // Features

            // UI
            implementation(projects.ui.component)
            implementation(projects.ui.icons)
            implementation(projects.ui.utils)

            // Compose
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)

            // Navigation 3
            implementation(libs.navigation3.ui)

            // Koin
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)

            // Data Store
            implementation(libs.datastore)
            implementation(libs.datastore.preferences)

            // Dates
            implementation(libs.kotlinx.datetime)

            // Logging
            implementation(libs.kermit)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(projects.ui.theme)

            // Shared fakes
            implementation(projects.core.books.testing)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.androidx.compose.ui.testManifest)
        }
    }
}

configureComposeAppleCaptures(screenshotsName = "reading_plan")

configureScreenshotTests()
