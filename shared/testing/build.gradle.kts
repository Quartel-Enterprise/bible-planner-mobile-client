plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
    alias(libs.plugins.bibleplanner.kotlin.composeMultiplatform)
}

// Test-only: the end-to-end harness, the whole app with only the outside world faked through Koin. :shared's
// flows drive the shared AppRoot with it on the JVM, and :androidApp's device tests the native Android root. Depend
// on it from a test source set. See docs/testing/end-to-end-tests.md.
kotlin {
    android {
        namespace = "com.quare.bibleplanner.shared.testing"
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            api(projects.shared)
            api(projects.ui.testing)
            implementation(projects.core.date)
            implementation(projects.core.provider.dataStore)

            implementation(libs.ktor.client.mock)
            implementation(projects.core.provider.supabase.testing)
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.auth)
            implementation(libs.supabase.functions)
            implementation(libs.supabase.postgrest)
            implementation(libs.supabase.realtime)
            implementation(libs.supabase.storage)
            implementation(libs.kotlinx.serialization.json)

            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)

            // Connectivity
            implementation(libs.quare.connectivity)
        }
        androidMain.dependencies {
            implementation(libs.koin.android)
            implementation(libs.androidx.room.runtime)
            implementation(libs.androidx.sqlite.framework)
            implementation(libs.androidx.core.ktx)
            // The device platform launches MainActivity and turns the device through the instrumentation.
            implementation(libs.androidx.compose.ui.testJunit4Android)
            // Why: Compose's ui-test pulls an Espresso that calls InputManager.getInstance, which Android 16 removed;
            // 3.7 no longer does. The device-test convention adds it only to modules with an androidDeviceTest.
            implementation(libs.androidx.test.espresso.core)
        }
    }
}
