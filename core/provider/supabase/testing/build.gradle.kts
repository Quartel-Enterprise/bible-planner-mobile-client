plugins {
    alias(libs.plugins.bibleplanner.kotlin.multiplatform)
}

// Test-only: the supabase fakes every module's tests share, and the store captures' seed (source sets of :shared
// compiled only with -Pbibleplanner.storeScreenshots=true). Depend on it from a test source set.
kotlin {
    android {
        namespace = "com.quare.bibleplanner.core.provider.supabase.testing"
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            // Supabase
            api(project.dependencies.platform(libs.supabase.bom))
            api(libs.supabase.realtime)
            // Why: createFakeSupabaseClient installs every plugin the app's client does.
            api(libs.supabase.auth)
            implementation(libs.supabase.functions)
            implementation(libs.supabase.postgrest)
            implementation(libs.supabase.storage)

            // Ktor
            api(libs.ktor.client.core)
            api(libs.ktor.client.mock)

            // Serialization
            implementation(libs.kotlinx.serialization.json)

            // Coroutines
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}
